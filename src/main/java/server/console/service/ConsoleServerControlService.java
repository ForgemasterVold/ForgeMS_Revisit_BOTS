package server.console.service;

import net.server.Server;
import net.server.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.console.ConsoleActivityService;
import server.console.ConsoleAuditService;
import server.console.ConsolePermissions;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;
import tools.PacketCreator;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/** Single authoritative scheduler for Admin Console shutdown and restart requests. */
public final class ConsoleServerControlService implements AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(ConsoleServerControlService.class);
    private static final ConsoleServerControlService INSTANCE = new ConsoleServerControlService();

    private final ScheduledExecutorService scheduler;
    private final ServerRuntime runtime;
    private final ConsoleActivityService activity;
    private final ConsoleAuditService audit;
    private final Clock clock;
    private final Object scheduleLock = new Object();

    private long nextActionId;
    private ActiveAction activeAction;

    private ConsoleServerControlService() {
        this(
                Executors.newSingleThreadScheduledExecutor(runnable -> {
                    Thread thread = new Thread(runnable, "forgems-server-control");
                    thread.setDaemon(true);
                    return thread;
                }),
                new CosmicServerRuntime(),
                ConsoleActivityService.getInstance(),
                ConsoleAuditService.getInstance(),
                Clock.systemDefaultZone());
    }

    ConsoleServerControlService(
            ScheduledExecutorService scheduler,
            ServerRuntime runtime,
            ConsoleActivityService activity,
            ConsoleAuditService audit,
            Clock clock
    ) {
        this.scheduler = scheduler;
        this.runtime = runtime;
        this.activity = activity;
        this.audit = audit;
        this.clock = clock;
    }

    public static ConsoleServerControlService getInstance() {
        return INSTANCE;
    }

    public ConsoleActionResult shutdownNow(ConsoleActor actor) {
        return schedule(actor, ActionType.SHUTDOWN, Duration.ZERO);
    }

    public ConsoleActionResult scheduleShutdown(ConsoleActor actor, Duration delay) {
        return schedule(actor, ActionType.SHUTDOWN, delay);
    }

    public ConsoleActionResult scheduleRestart(ConsoleActor actor, Duration delay) {
        return schedule(actor, ActionType.RESTART, delay);
    }

    public ConsoleActionResult cancelScheduledAction(ConsoleActor actor) {
        if (!ConsolePermissions.canManageServer(actor)) {
            return ConsoleActionResult.failure("GM level 6 is required to control the server.");
        }

        ActiveAction cancelled;
        synchronized (scheduleLock) {
            if (activeAction == null) {
                return ConsoleActionResult.failure("No server shutdown or restart is scheduled.");
            }
            if (activeAction.finalizing) {
                return ConsoleActionResult.failure("The controlled shutdown has already begun and cannot be cancelled.");
            }
            cancelled = activeAction;
            activeAction = null;
            cancelled.futures.forEach(future -> future.cancel(false));
        }

        safeBroadcast("[ForgeMS] Scheduled server shutdown/restart has been cancelled.");
        activity.action(actor, "cancelled scheduled server " + cancelled.type.displayName + ".");
        audit.record(actor, "CONSOLE_SERVER_ACTION_CANCELLED", null,
                "action=" + cancelled.type.name()
                        + " delaySeconds=" + cancelled.delaySeconds
                        + " remainingSeconds=" + Math.max(0,
                        Duration.between(clock.instant(), cancelled.executeAt).toSeconds())
                        + " result=cancelled");
        return ConsoleActionResult.success("Scheduled server " + cancelled.type.displayName + " cancelled.");
    }

    public ScheduledActionSnapshot snapshot() {
        synchronized (scheduleLock) {
            if (activeAction == null) {
                return ScheduledActionSnapshot.none();
            }
            long remainingMillis = Math.max(0,
                    Duration.between(clock.instant(), activeAction.executeAt).toMillis());
            long remainingSeconds = (remainingMillis + 999) / 1_000;
            return new ScheduledActionSnapshot(
                    true,
                    activeAction.type,
                    activeAction.actor.name(),
                    activeAction.executeAt,
                    remainingSeconds,
                    activeAction.finalizing);
        }
    }

    /** Dedicated hosts must relaunch the stopped Java process through their service/launcher. */
    public boolean automaticProcessRestartSupported() {
        return false;
    }

    private ConsoleActionResult schedule(ConsoleActor actor, ActionType type, Duration delay) {
        if (!ConsolePermissions.canManageServer(actor)) {
            return ConsoleActionResult.failure("GM level 6 is required to control the server.");
        }
        if (delay == null || delay.isNegative() || delay.compareTo(Duration.ofHours(24)) > 0) {
            return ConsoleActionResult.failure("The server-control delay is invalid.");
        }

        long delaySeconds = delay.toSeconds();
        ActiveAction action;
        synchronized (scheduleLock) {
            if (activeAction != null) {
                audit.record(actor, "CONSOLE_SERVER_ACTION_REJECTED", null,
                        "requested=" + type.name() + " result=already_scheduled");
                activity.warn("A server shutdown/restart is already scheduled.");
                return ConsoleActionResult.failure("A server shutdown/restart is already scheduled.");
            }

            action = new ActiveAction(
                    ++nextActionId,
                    type,
                    actor,
                    delaySeconds,
                    clock.instant().plusSeconds(delaySeconds));
            activeAction = action;
            if (delaySeconds > 0) {
                try {
                    scheduleTasks(action);
                } catch (RuntimeException exception) {
                    activeAction = null;
                    action.futures.forEach(future -> future.cancel(false));
                    activity.error("Failed to schedule the server " + type.displayName + ".", exception);
                    audit.record(actor, "CONSOLE_SERVER_ACTION_FAILED", null,
                            "action=" + type.name() + " result=scheduler_error");
                    return ConsoleActionResult.failure("The server action could not be scheduled.");
                }
            }
        }

        String delayText = delaySeconds == 0 ? "now" : "in " + formatDelay(delaySeconds);
        if (delaySeconds > 0) {
            safeBroadcast(notice(type, delaySeconds));
            activity.action(actor, "scheduled server " + type.displayName + " " + delayText + ".");
        } else {
            activity.action(actor, "initiated immediate server shutdown.");
        }
        audit.record(actor, type == ActionType.SHUTDOWN
                        ? "CONSOLE_SERVER_SHUTDOWN_SCHEDULED"
                        : "CONSOLE_SERVER_RESTART_SCHEDULED",
                null,
                "delaySeconds=" + delaySeconds + " result=scheduled"
                        + (type == ActionType.RESTART ? " externalRestartRequired=true" : ""));
        if (delaySeconds == 0) {
            try {
                action.futures.add(scheduler.schedule(
                        () -> executeFinalAction(action.id), 0, TimeUnit.SECONDS));
            } catch (RuntimeException exception) {
                synchronized (scheduleLock) {
                    if (activeAction != null && activeAction.id == action.id) {
                        activeAction = null;
                    }
                }
                activity.error("Failed to start the immediate server " + type.displayName + ".", exception);
                audit.record(actor, "CONSOLE_SERVER_ACTION_FAILED", null,
                        "action=" + type.name() + " delaySeconds=0 result=scheduler_error");
                return ConsoleActionResult.failure("The server action could not be started.");
            }
        }
        return ConsoleActionResult.success("Server " + type.displayName + " scheduled " + delayText + ".");
    }

    private void scheduleTasks(ActiveAction action) {
        for (long remainingSeconds : warningIntervals(action.type, action.delaySeconds)) {
            long taskDelay = action.delaySeconds - remainingSeconds;
            action.futures.add(scheduler.schedule(
                    () -> sendCountdownWarning(action.id, remainingSeconds),
                    taskDelay,
                    TimeUnit.SECONDS));
        }
        action.futures.add(scheduler.schedule(
                () -> executeFinalAction(action.id),
                action.delaySeconds,
                TimeUnit.SECONDS));
    }

    private void sendCountdownWarning(long actionId, long remainingSeconds) {
        ActionType type;
        synchronized (scheduleLock) {
            if (activeAction == null || activeAction.id != actionId || activeAction.finalizing) {
                return;
            }
            type = activeAction.type;
        }

        safeBroadcast(notice(type, remainingSeconds));
        if (remainingSeconds == 60 || remainingSeconds == 30 || remainingSeconds == 10) {
            activity.warn("Server " + type.displayName + " in " + formatDelay(remainingSeconds) + ".");
        }
    }

    private void executeFinalAction(long actionId) {
        ActiveAction action;
        synchronized (scheduleLock) {
            if (activeAction == null || activeAction.id != actionId || activeAction.finalizing) {
                return;
            }
            activeAction.finalizing = true;
            action = activeAction;
        }

        String finalNotice = action.type == ActionType.RESTART
                ? "[ForgeMS] Server is restarting now."
                : "[ForgeMS] Server shutdown is starting now.";
        safeBroadcast(finalNotice);
        activity.action(action.actor, "started controlled server shutdown"
                + (action.type == ActionType.RESTART ? " for external restart." : "."));
        audit.record(action.actor, "CONSOLE_SERVER_CONTROLLED_SHUTDOWN", null,
                "requestedAction=" + action.type.name() + " result=starting"
                        + (action.type == ActionType.RESTART ? " externalRestartRequired=true" : ""));

        try {
            runtime.controlledShutdown();
            synchronized (scheduleLock) {
                if (activeAction != null && activeAction.id == actionId) {
                    activeAction = null;
                }
            }
        } catch (RuntimeException exception) {
            log.error("ForgeMS controlled server shutdown failed", exception);
            activity.error("Controlled server shutdown failed. See the server log.");
            audit.record(action.actor, "CONSOLE_SERVER_CONTROLLED_SHUTDOWN", null,
                    "requestedAction=" + action.type.name() + " result=failed");
            synchronized (scheduleLock) {
                if (activeAction != null && activeAction.id == actionId) {
                    activeAction = null;
                }
            }
        }
    }

    private void safeBroadcast(String message) {
        try {
            runtime.broadcast(message);
        } catch (RuntimeException exception) {
            log.error("ForgeMS server-control broadcast failed", exception);
            activity.error("A server-control warning could not be broadcast.");
        }
    }

    static List<Long> warningIntervals(ActionType type, long delaySeconds) {
        List<Long> warnings = new ArrayList<>();
        long[] preferred = type == ActionType.SHUTDOWN && delaySeconds == 600
                ? new long[]{300, 180, 60, 30, 10, 5, 4, 3, 2, 1}
                : type == ActionType.SHUTDOWN && delaySeconds == 300
                ? new long[]{180, 60, 30, 10, 5, 4, 3, 2, 1}
                : type == ActionType.RESTART && delaySeconds == 300
                ? new long[]{180, 60, 30, 10, 5, 4, 3, 2, 1}
                : type == ActionType.RESTART && delaySeconds == 120
                ? new long[]{60, 30, 10, 5, 4, 3, 2, 1}
                : new long[]{300, 180, 120, 60, 30, 10, 5, 4, 3, 2, 1};
        for (long remaining : preferred) {
            if (remaining < delaySeconds) {
                warnings.add(remaining);
            }
        }
        return List.copyOf(warnings);
    }

    private static String notice(ActionType type, long remainingSeconds) {
        return "[ForgeMS] Server " + type.displayName + " in " + formatDelay(remainingSeconds) + ".";
    }

    private static String formatDelay(long totalSeconds) {
        if (totalSeconds >= 60 && totalSeconds % 60 == 0) {
            long minutes = totalSeconds / 60;
            return minutes + (minutes == 1 ? " minute" : " minutes");
        }
        return totalSeconds + (totalSeconds == 1 ? " second" : " seconds");
    }

    @Override
    public void close() {
        synchronized (scheduleLock) {
            if (activeAction != null) {
                activeAction.futures.forEach(future -> future.cancel(false));
                activeAction = null;
            }
        }
        scheduler.shutdownNow();
    }

    public enum ActionType {
        SHUTDOWN("shutdown"),
        RESTART("restart");

        private final String displayName;

        ActionType(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() {
            return displayName;
        }
    }

    public record ScheduledActionSnapshot(
            boolean scheduled,
            ActionType type,
            String actorName,
            Instant executeAt,
            long remainingSeconds,
            boolean finalizing
    ) {
        public static ScheduledActionSnapshot none() {
            return new ScheduledActionSnapshot(false, null, "", null, 0, false);
        }
    }

    interface ServerRuntime {
        void broadcast(String message);

        void controlledShutdown();
    }

    private static final class CosmicServerRuntime implements ServerRuntime {
        @Override
        public void broadcast(String message) {
            for (World world : Server.getInstance().getWorlds()) {
                world.broadcastPacket(PacketCreator.serverNotice(6, message));
            }
        }

        @Override
        public void controlledShutdown() {
            Server.getInstance().shutdown(false).run();
        }
    }

    private static final class ActiveAction {
        private final long id;
        private final ActionType type;
        private final ConsoleActor actor;
        private final long delaySeconds;
        private final Instant executeAt;
        private final List<ScheduledFuture<?>> futures = new ArrayList<>();
        private boolean finalizing;

        private ActiveAction(
                long id,
                ActionType type,
                ConsoleActor actor,
                long delaySeconds,
                Instant executeAt
        ) {
            this.id = id;
            this.type = type;
            this.actor = actor;
            this.delaySeconds = delaySeconds;
            this.executeAt = executeAt;
        }
    }
}

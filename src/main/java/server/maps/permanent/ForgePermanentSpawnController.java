package server.maps.permanent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.maps.permanent.ForgePermanentSpawnDefinition.Floor;
import server.maps.permanent.ForgePermanentSpawnDefinition.SpawnGroup;
import server.maps.permanent.ForgePermanentSpawnDefinition.SpawnPoint;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;

/**
 * Tracks only the mobs created by one permanent spawn definition. Each floor
 * owns one cancellable respawn task, scheduled only after its whole pack dies.
 */
public final class ForgePermanentSpawnController {
    private static final Logger log = LoggerFactory.getLogger(ForgePermanentSpawnController.class);

    private final ForgePermanentSpawnDefinition definition;
    private final SpawnSink spawnSink;
    private final Scheduler scheduler;
    private final LongSupplier delaySupplier;
    private final Map<Floor, GroupState> states = new EnumMap<>(Floor.class);
    private volatile boolean disposed;
    private boolean started;

    ForgePermanentSpawnController(
            ForgePermanentSpawnDefinition definition,
            SpawnSink spawnSink,
            Scheduler scheduler,
            LongSupplier delaySupplier
    ) {
        this.definition = Objects.requireNonNull(definition, "definition");
        this.spawnSink = Objects.requireNonNull(spawnSink, "spawnSink");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.delaySupplier = Objects.requireNonNull(delaySupplier, "delaySupplier");
        for (SpawnGroup group : definition.groups()) {
            states.put(group.floor(), new GroupState(group));
        }
    }

    public synchronized void start() {
        if (started || disposed) {
            return;
        }
        started = true;
        for (GroupState state : states.values()) {
            spawnGroup(state);
        }
    }

    public boolean isDisposed() { return disposed; }

    public void dispose() {
        disposed = true;
        for (GroupState state : states.values()) {
            synchronized (state) {
                if (state.respawnTask != null) {
                    state.respawnTask.cancel();
                    state.respawnTask = null;
                }
            }
        }
    }

    int livingCount(Floor floor) {
        GroupState state = states.get(floor);
        synchronized (state) {
            return state.living;
        }
    }

    boolean hasPendingRespawn(Floor floor) {
        GroupState state = states.get(floor);
        synchronized (state) {
            return state.respawnTask != null;
        }
    }

    private void spawnGroup(GroupState state) {
        synchronized (state) {
            if (disposed || state.spawning || state.living > 0) {
                return;
            }
            state.spawning = true;
            state.respawnTask = null;
        }

        try {
            for (SpawnPoint point : state.group.spawnPoints()) {
                for (int i = 0; i < point.count(); i++) {
                    synchronized (state) {
                        if (disposed) {
                            return;
                        }
                        state.living++;
                    }

                    AtomicBoolean deathDelivered = new AtomicBoolean();
                    Runnable onKilled = () -> {
                        if (deathDelivered.compareAndSet(false, true)) {
                            onMonsterKilled(state);
                        }
                    };
                    try {
                        spawnSink.spawn(point, onKilled);
                    } catch (RuntimeException e) {
                        onKilled.run();
                        log.error("Failed to create permanent mob {} in map {} on {} floor",
                                point.mobId(), definition.mapId(), state.group.floor(), e);
                    }
                }
            }
        } finally {
            synchronized (state) {
                state.spawning = false;
                if (!disposed && state.living == 0) {
                    scheduleRespawn(state);
                }
            }
        }
    }

    private void onMonsterKilled(GroupState state) {
        synchronized (state) {
            if (disposed || state.living == 0) {
                return;
            }
            state.living--;
            if (state.living == 0 && !state.spawning) {
                scheduleRespawn(state);
            }
        }
    }

    private void scheduleRespawn(GroupState state) {
        if (disposed || state.respawnTask != null) {
            return;
        }

        long delay = Math.max(0, delaySupplier.getAsLong());
        state.respawnTask = scheduler.schedule(() -> {
            synchronized (state) {
                state.respawnTask = null;
                if (disposed || state.living > 0) {
                    return;
                }
            }
            spawnGroup(state);
        }, delay);
    }

    @FunctionalInterface
    interface SpawnSink {
        void spawn(SpawnPoint point, Runnable onKilled);
    }

    @FunctionalInterface
    interface Scheduler {
        ScheduledTask schedule(Runnable action, long delayMillis);
    }

    @FunctionalInterface
    interface ScheduledTask {
        void cancel();
    }

    private static final class GroupState {
        private final SpawnGroup group;
        private int living;
        private boolean spawning;
        private ScheduledTask respawnTask;

        private GroupState(SpawnGroup group) {
            this.group = group;
        }
    }
}

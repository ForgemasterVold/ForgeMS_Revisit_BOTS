package server.maps.boss;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.function.LongSupplier;

import static server.maps.boss.ForgeBossStatus.State.ALIVE;
import static server.maps.boss.ForgeBossStatus.State.COOLDOWN;
import static server.maps.boss.ForgeBossStatus.State.DISPOSED;
import static server.maps.boss.ForgeBossStatus.State.INITIALIZING;

/**
 * Authoritative state machine for one permanent boss encounter in one channel.
 * Entry/warp commands never call this controller's spawn path.
 */
public final class ForgeBossController {
    private static final Logger log = LoggerFactory.getLogger(ForgeBossController.class);

    private final ForgeBossEncounter encounter;
    private final EncounterRuntime runtime;
    private final Scheduler scheduler;
    private final LongSupplier clock;

    private ForgeBossStatus.State state = INITIALIZING;
    private ScheduledTask respawnTask;
    private long respawnAtMillis;
    private int defeatedBalrogParts;
    private boolean started;

    ForgeBossController(
            ForgeBossEncounter encounter,
            EncounterRuntime runtime,
            Scheduler scheduler,
            LongSupplier clock
    ) {
        this.encounter = Objects.requireNonNull(encounter, "encounter");
        this.runtime = Objects.requireNonNull(runtime, "runtime");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public synchronized void start() {
        if (started || state == DISPOSED) {
            return;
        }
        started = true;
        activateEncounter();
    }

    public synchronized void onMonsterKilled(int mobId) {
        if (state != ALIVE || !encounter.ownedMobIds().contains(mobId)) {
            return;
        }

        if (encounter.isBalrogMultipartEncounter()) {
            onBalrogPartKilled(mobId);
        } else if (encounter.isTerminalMob(mobId)) {
            completeEncounter();
        }
    }

    public synchronized ForgeBossStatus snapshot() {
        long remaining = state == COOLDOWN
                ? Math.max(0, respawnAtMillis - clock.getAsLong())
                : 0;
        return new ForgeBossStatus(encounter, state, respawnAtMillis, remaining);
    }

    public synchronized void dispose() {
        if (state == DISPOSED) {
            return;
        }
        state = DISPOSED;
        if (respawnTask != null) {
            respawnTask.cancel();
            respawnTask = null;
        }
        runtime.dispose();
    }

    private void onBalrogPartKilled(int mobId) {
        if (mobId < constants.id.MobId.BALROG_BODY || mobId > constants.id.MobId.BALROG_RIGHT_CLAW) {
            return;
        }

        defeatedBalrogParts++;
        if (defeatedBalrogParts == 2) {
            runtime.makeBalrogBodyReal();
        }
        if (defeatedBalrogParts >= 3) {
            completeEncounter();
        }
    }

    private void completeEncounter() {
        if (state != ALIVE) {
            return;
        }

        state = COOLDOWN;
        runtime.cleanupAfterCompletion();
        long delay = encounter.respawnDelay().toMillis();
        respawnAtMillis = clock.getAsLong() + delay;
        respawnTask = scheduler.schedule(this::respawn, delay);
        log.info("{} defeated in map {}; respawn scheduled in {} seconds",
                encounter.displayName(), encounter.mapId(), encounter.respawnDelay().toSeconds());
    }

    private synchronized void respawn() {
        respawnTask = null;
        if (state == DISPOSED) {
            return;
        }
        activateEncounter();
    }

    private void activateEncounter() {
        state = INITIALIZING;
        respawnAtMillis = 0;
        defeatedBalrogParts = 0;

        if (!runtime.hasEncounterMonster()) {
            runtime.spawnEncounter();
        }
        if (!runtime.hasEncounterMonster()) {
            throw new IllegalStateException("Boss runtime created no monsters for " + encounter.displayName());
        }

        runtime.encounterBecameActive();
        state = ALIVE;
    }

    interface EncounterRuntime {
        boolean hasEncounterMonster();

        void spawnEncounter();

        void encounterBecameActive();

        void makeBalrogBodyReal();

        void cleanupAfterCompletion();

        void dispose();
    }

    @FunctionalInterface
    interface Scheduler {
        ScheduledTask schedule(Runnable action, long delayMillis);
    }

    @FunctionalInterface
    interface ScheduledTask {
        void cancel();
    }
}

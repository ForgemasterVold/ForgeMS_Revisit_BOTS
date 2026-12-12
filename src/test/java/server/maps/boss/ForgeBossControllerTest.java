package server.maps.boss;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static server.maps.boss.ForgeBossStatus.State.ALIVE;
import static server.maps.boss.ForgeBossStatus.State.COOLDOWN;

class ForgeBossControllerTest {

    @Test
    void startsExactlyOneEncounterAndAdoptsAnExistingOneWithoutDuplicatingIt() {
        FakeRuntime freshRuntime = new FakeRuntime(false);
        ForgeBossController fresh = controller(ForgeBossEncounter.ZAKUM, freshRuntime, new FakeScheduler(), new FakeClock());
        fresh.start();
        fresh.start();
        assertEquals(1, freshRuntime.spawnCount);
        assertEquals(ALIVE, fresh.snapshot().state());

        FakeRuntime existingRuntime = new FakeRuntime(true);
        ForgeBossController existing = controller(ForgeBossEncounter.ZAKUM, existingRuntime, new FakeScheduler(), new FakeClock());
        existing.start();
        assertEquals(0, existingRuntime.spawnCount);
        assertEquals(ALIVE, existing.snapshot().state());
    }

    @Test
    void papulatusCooldownBeginsOnlyAfterTheFinalRevivePhaseAndCannotStack() {
        FakeRuntime runtime = new FakeRuntime(false);
        FakeScheduler scheduler = new FakeScheduler();
        FakeClock clock = new FakeClock();
        ForgeBossController controller = controller(ForgeBossEncounter.PAPULATUS, runtime, scheduler, clock);
        controller.start();

        controller.onMonsterKilled(8500000);
        controller.onMonsterKilled(8500001);
        assertTrue(scheduler.tasks.isEmpty());

        controller.onMonsterKilled(8500002);
        controller.onMonsterKilled(8500002);
        assertEquals(1, scheduler.tasks.size());
        assertEquals(45_000, scheduler.tasks.getFirst().delayMillis);
        assertEquals(COOLDOWN, controller.snapshot().state());
        assertEquals(45_000, controller.snapshot().remainingMillis());

        clock.now += 45_000;
        scheduler.tasks.getFirst().run();
        assertEquals(2, runtime.spawnCount);
        assertEquals(ALIVE, controller.snapshot().state());
    }

    @Test
    void horntailUsesItsExactSixtySecondFullEncounterCooldown() {
        FakeRuntime runtime = new FakeRuntime(false);
        FakeScheduler scheduler = new FakeScheduler();
        ForgeBossController controller = controller(
                ForgeBossEncounter.HORNTAIL, runtime, scheduler, new FakeClock());
        controller.start();

        controller.onMonsterKilled(8810009);
        assertTrue(scheduler.tasks.isEmpty(), "A single Horntail part is not the full encounter");
        controller.onMonsterKilled(8810018);
        assertEquals(60_000, scheduler.tasks.getFirst().delayMillis);
    }

    @Test
    void balrogUnsealsTheBodyAfterBothClawsAndCompletesOnTheThirdPart() {
        FakeRuntime runtime = new FakeRuntime(false);
        FakeScheduler scheduler = new FakeScheduler();
        ForgeBossController controller = controller(
                ForgeBossEncounter.BALROG, runtime, scheduler, new FakeClock());
        controller.start();

        controller.onMonsterKilled(8830002);
        assertEquals(0, runtime.makeBodyRealCount);
        controller.onMonsterKilled(8830001);
        assertEquals(1, runtime.makeBodyRealCount);
        assertTrue(scheduler.tasks.isEmpty());
        controller.onMonsterKilled(8830000);

        assertEquals(1, scheduler.tasks.size());
        assertEquals(45_000, scheduler.tasks.getFirst().delayMillis);
    }

    @Test
    void crimsonBalrogDeathStartsItsLockedFortyFiveSecondRespawnWithoutStacking() {
        FakeRuntime runtime = new FakeRuntime(false);
        FakeScheduler scheduler = new FakeScheduler();
        FakeClock clock = new FakeClock();
        ForgeBossController controller = controller(
                ForgeBossEncounter.CRIMSON_BALROG, runtime, scheduler, clock);
        controller.start();

        controller.onMonsterKilled(8150000);
        controller.onMonsterKilled(8150000);
        assertEquals(1, scheduler.tasks.size());
        assertEquals(45_000, scheduler.tasks.getFirst().delayMillis);
        assertEquals(COOLDOWN, controller.snapshot().state());

        clock.now += 45_000;
        scheduler.tasks.getFirst().run();
        assertEquals(2, runtime.spawnCount);
        assertEquals(ALIVE, controller.snapshot().state());
    }

    @Test
    void disposeCancelsTheOwnedTimer() {
        FakeRuntime runtime = new FakeRuntime(false);
        FakeScheduler scheduler = new FakeScheduler();
        ForgeBossController controller = controller(
                ForgeBossEncounter.PIANUS, runtime, scheduler, new FakeClock());
        controller.start();
        controller.onMonsterKilled(8510000);

        FakeTask task = scheduler.tasks.getFirst();
        controller.dispose();
        assertTrue(task.cancelled);
        assertTrue(runtime.disposed);
        task.run();
        assertEquals(1, runtime.spawnCount);
    }

    private static ForgeBossController controller(
            ForgeBossEncounter encounter,
            FakeRuntime runtime,
            FakeScheduler scheduler,
            FakeClock clock
    ) {
        return new ForgeBossController(encounter, runtime, scheduler::schedule, clock::now);
    }

    private static final class FakeRuntime implements ForgeBossController.EncounterRuntime {
        private boolean hasMonster;
        private int spawnCount;
        private int makeBodyRealCount;
        private boolean disposed;

        private FakeRuntime(boolean hasMonster) {
            this.hasMonster = hasMonster;
        }

        @Override
        public boolean hasEncounterMonster() {
            return hasMonster;
        }

        @Override
        public void spawnEncounter() {
            spawnCount++;
            hasMonster = true;
        }

        @Override
        public void encounterBecameActive() {
        }

        @Override
        public void makeBalrogBodyReal() {
            makeBodyRealCount++;
        }

        @Override
        public void cleanupAfterCompletion() {
            hasMonster = false;
        }

        @Override
        public void dispose() {
            disposed = true;
        }
    }

    private static final class FakeScheduler {
        private final List<FakeTask> tasks = new ArrayList<>();

        private ForgeBossController.ScheduledTask schedule(Runnable action, long delayMillis) {
            FakeTask task = new FakeTask(action, delayMillis);
            tasks.add(task);
            return task;
        }
    }

    private static final class FakeTask implements ForgeBossController.ScheduledTask {
        private final Runnable action;
        private final long delayMillis;
        private boolean cancelled;

        private FakeTask(Runnable action, long delayMillis) {
            this.action = action;
            this.delayMillis = delayMillis;
        }

        @Override
        public void cancel() {
            cancelled = true;
        }

        private void run() {
            if (!cancelled) {
                action.run();
            }
        }
    }

    private static final class FakeClock {
        private long now = 1_000_000;

        private long now() {
            return now;
        }
    }
}

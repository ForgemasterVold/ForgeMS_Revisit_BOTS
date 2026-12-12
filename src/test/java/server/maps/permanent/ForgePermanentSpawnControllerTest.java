package server.maps.permanent;

import org.junit.jupiter.api.Test;
import server.maps.permanent.ForgePermanentSpawnController.ScheduledTask;
import server.maps.permanent.ForgePermanentSpawnDefinition.Floor;
import server.maps.permanent.ForgePermanentSpawnDefinition.SpawnGroup;
import server.maps.permanent.ForgePermanentSpawnDefinition.SpawnPoint;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgePermanentSpawnControllerTest {

    @Test
    void schedulesOneRespawnOnlyAfterTheWholeFloorIsCleared() {
        SpawnRecorder spawns = new SpawnRecorder();
        SchedulerRecorder scheduler = new SchedulerRecorder();
        ForgePermanentSpawnController controller = controller(singleFloorDefinition(3), spawns, scheduler);

        controller.start();
        assertEquals(3, spawns.deathCallbacks.size());
        assertEquals(3, controller.livingCount(Floor.BOTTOM));

        spawns.kill(0);
        spawns.kill(1);
        assertEquals(0, scheduler.tasks.size(), "A partial clear must not schedule a reset");

        spawns.kill(2);
        assertEquals(1, scheduler.tasks.size());
        assertEquals(20_000, scheduler.tasks.getFirst().delayMillis);
        assertTrue(controller.hasPendingRespawn(Floor.BOTTOM));

        spawns.kill(2);
        assertEquals(1, scheduler.tasks.size(), "A duplicate death callback must not stack timers");

        scheduler.tasks.getFirst().run();
        assertEquals(6, spawns.deathCallbacks.size());
        assertEquals(3, controller.livingCount(Floor.BOTTOM));
        assertFalse(controller.hasPendingRespawn(Floor.BOTTOM));
    }

    @Test
    void floorsClearAndRespawnIndependently() {
        SpawnRecorder spawns = new SpawnRecorder();
        SchedulerRecorder scheduler = new SchedulerRecorder();
        ForgePermanentSpawnDefinition definition = new ForgePermanentSpawnDefinition(910000001, List.of(
                group(Floor.BOTTOM, 2),
                group(Floor.TOP, 1)
        ));
        ForgePermanentSpawnController controller = controller(definition, spawns, scheduler);

        controller.start();
        spawns.kill(0);
        spawns.kill(1);

        assertEquals(1, scheduler.tasks.size());
        assertEquals(0, controller.livingCount(Floor.BOTTOM));
        assertEquals(1, controller.livingCount(Floor.TOP));
        assertFalse(controller.hasPendingRespawn(Floor.TOP));

        spawns.kill(2);
        assertEquals(2, scheduler.tasks.size());
        assertTrue(controller.hasPendingRespawn(Floor.TOP));
    }

    @Test
    void disposeCancelsPendingRespawnAndPreventsAnotherGeneration() {
        SpawnRecorder spawns = new SpawnRecorder();
        SchedulerRecorder scheduler = new SchedulerRecorder();
        ForgePermanentSpawnController controller = controller(singleFloorDefinition(1), spawns, scheduler);

        controller.start();
        spawns.kill(0);
        FakeTask task = scheduler.tasks.getFirst();

        controller.dispose();
        assertTrue(task.cancelled);
        assertFalse(controller.hasPendingRespawn(Floor.BOTTOM));

        task.run();
        assertEquals(1, spawns.deathCallbacks.size());
    }

    @Test
    void validatesConfiguredDelayBoundsAndFallsBackSafely() {
        for (int i = 0; i < 1_000; i++) {
            long delay = ForgePermanentSpawnService.randomDelayMillis(15_000, 35_000);
            assertTrue(delay >= 15_000 && delay <= 35_000);
        }

        ForgePermanentSpawnService.DelayRange fallback =
                ForgePermanentSpawnService.validateDelayRange(35_000, 15_000);
        assertEquals(15_000, fallback.minMillis());
        assertEquals(35_000, fallback.maxMillis());
    }

    private static ForgePermanentSpawnController controller(
            ForgePermanentSpawnDefinition definition,
            SpawnRecorder spawns,
            SchedulerRecorder scheduler
    ) {
        return new ForgePermanentSpawnController(definition, spawns::spawn, scheduler::schedule, () -> 20_000);
    }

    private static ForgePermanentSpawnDefinition singleFloorDefinition(int count) {
        return new ForgePermanentSpawnDefinition(910000001, List.of(group(Floor.BOTTOM, count)));
    }

    private static SpawnGroup group(Floor floor, int count) {
        return new SpawnGroup(floor, List.of(new SpawnPoint(100100, count, 0, 34, 61, -398, 938, 0)));
    }

    private static final class SpawnRecorder {
        private final List<Runnable> deathCallbacks = new ArrayList<>();

        private void spawn(SpawnPoint point, Runnable deathCallback) {
            deathCallbacks.add(deathCallback);
        }

        private void kill(int index) {
            deathCallbacks.get(index).run();
        }
    }

    private static final class SchedulerRecorder {
        private final List<FakeTask> tasks = new ArrayList<>();

        private ScheduledTask schedule(Runnable action, long delayMillis) {
            FakeTask task = new FakeTask(action, delayMillis);
            tasks.add(task);
            return task;
        }
    }

    private static final class FakeTask implements ScheduledTask {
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
}

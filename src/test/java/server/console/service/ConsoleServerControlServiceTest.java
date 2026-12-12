package server.console.service;

import org.junit.jupiter.api.Test;
import server.console.ConsoleActivityService;
import server.console.ConsoleAuditService;
import server.console.model.ConsoleActor;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleServerControlServiceTest {
    @Test
    void schedulesOnlyOneActionAndCancellationLeavesServerRunning() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        FakeRuntime runtime = new FakeRuntime();
        ConsoleServerControlService service = new ConsoleServerControlService(
                scheduler,
                runtime,
                new ConsoleActivityService(50),
                ConsoleAuditService.getInstance(),
                Clock.systemUTC());
        ConsoleActor admin = new ConsoleActor(1, "Casey", 6);

        try {
            assertTrue(service.scheduleShutdown(admin, Duration.ofMinutes(5)).success());
            assertEquals("[ForgeMS] Server shutdown in 5 minutes.", runtime.broadcasts.getFirst());
            assertTrue(service.snapshot().scheduled());
            assertFalse(service.scheduleRestart(admin, Duration.ofMinutes(2)).success());

            assertTrue(service.cancelScheduledAction(admin).success());
            assertFalse(service.snapshot().scheduled());
            assertEquals(0, runtime.shutdownCount);
            assertEquals("[ForgeMS] Scheduled server shutdown/restart has been cancelled.",
                    runtime.broadcasts.getLast());

            assertTrue(service.scheduleRestart(admin, Duration.ofMinutes(2)).success());
            assertEquals(ConsoleServerControlService.ActionType.RESTART, service.snapshot().type());
            assertTrue(service.cancelScheduledAction(admin).success());
        } finally {
            service.close();
        }
    }

    @Test
    void rejectsNonAdminActorsAndUsesSpecifiedCountdowns() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        FakeRuntime runtime = new FakeRuntime();
        ConsoleServerControlService service = new ConsoleServerControlService(
                scheduler,
                runtime,
                new ConsoleActivityService(20),
                ConsoleAuditService.getInstance(),
                Clock.systemUTC());
        try {
            assertFalse(service.scheduleShutdown(new ConsoleActor(2, "Spark", 2),
                    Duration.ofMinutes(5)).success());
            assertTrue(runtime.broadcasts.isEmpty());
            assertEquals(List.of(300L, 180L, 60L, 30L, 10L, 5L, 4L, 3L, 2L, 1L),
                    ConsoleServerControlService.warningIntervals(
                            ConsoleServerControlService.ActionType.SHUTDOWN, 600));
            assertEquals(List.of(60L, 30L, 10L, 5L, 4L, 3L, 2L, 1L),
                    ConsoleServerControlService.warningIntervals(
                            ConsoleServerControlService.ActionType.RESTART, 120));
        } finally {
            service.close();
        }
    }

    @Test
    void immediateActionsReachTheControlledShutdownBoundaryWithExactFinalNotices() throws Exception {
        assertImmediateFinalNotice(ConsoleServerControlService.ActionType.SHUTDOWN,
                "[ForgeMS] Server shutdown is starting now.");
        assertImmediateFinalNotice(ConsoleServerControlService.ActionType.RESTART,
                "[ForgeMS] Server is restarting now.");
    }

    private static void assertImmediateFinalNotice(
            ConsoleServerControlService.ActionType type,
            String expectedNotice
    ) throws Exception {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        FakeRuntime runtime = new FakeRuntime();
        ConsoleServerControlService service = new ConsoleServerControlService(
                scheduler,
                runtime,
                new ConsoleActivityService(20),
                ConsoleAuditService.getInstance(),
                Clock.systemUTC());
        ConsoleActor admin = new ConsoleActor(1, "Casey", 6);
        try {
            boolean scheduled = type == ConsoleServerControlService.ActionType.SHUTDOWN
                    ? service.shutdownNow(admin).success()
                    : service.scheduleRestart(admin, Duration.ZERO).success();
            assertTrue(scheduled);
            assertTrue(runtime.shutdownStarted.await(2, TimeUnit.SECONDS));
            assertEquals(expectedNotice, runtime.broadcasts.getLast());
            assertEquals(1, runtime.shutdownCount);
        } finally {
            service.close();
        }
    }

    private static final class FakeRuntime implements ConsoleServerControlService.ServerRuntime {
        private final List<String> broadcasts = new ArrayList<>();
        private final CountDownLatch shutdownStarted = new CountDownLatch(1);
        private int shutdownCount;

        @Override
        public void broadcast(String message) {
            broadcasts.add(message);
        }

        @Override
        public void controlledShutdown() {
            shutdownCount++;
            shutdownStarted.countDown();
        }
    }
}

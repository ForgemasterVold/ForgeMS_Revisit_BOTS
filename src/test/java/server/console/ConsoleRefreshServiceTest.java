package server.console;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleRefreshServiceTest {
    @Test
    void startsOnlyOneAutomaticRefreshSchedule() throws Exception {
        CountDownLatch firstRefresh = new CountDownLatch(1);
        try (ConsoleRefreshService refreshService = new ConsoleRefreshService()) {
            assertTrue(refreshService.start(firstRefresh::countDown, 60));
            assertFalse(refreshService.start(firstRefresh::countDown, 60));
            assertTrue(firstRefresh.await(2, TimeUnit.SECONDS));
        }
    }

    @Test
    void rejectsInvalidRefreshIntervals() {
        try (ConsoleRefreshService refreshService = new ConsoleRefreshService()) {
            assertThrows(IllegalArgumentException.class, () -> refreshService.start(() -> {}, 0));
        }
    }
}

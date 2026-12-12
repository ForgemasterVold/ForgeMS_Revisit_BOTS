package server.console;

import org.junit.jupiter.api.Test;
import service.ForgeHealthService;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ForgeHealthServiceTest {
    @Test
    void formatsShortAndMultiDayUptime() {
        assertEquals("04:38:21", ForgeHealthService.formatUptime(
                ((4 * 60L + 38) * 60 + 21) * 1_000));
        assertEquals("2d 04:38:21", ForgeHealthService.formatUptime(
                (2 * 24 * 60 * 60L + (4 * 60L + 38) * 60 + 21) * 1_000));
    }

    @Test
    void exposesHonestNotImplementedDisplayValue() {
        ForgeHealthService.ComponentStatus status = ForgeHealthService.ComponentStatus.notImplemented("future service");

        assertEquals(ForgeHealthService.HealthState.NOT_IMPLEMENTED, status.state());
        assertEquals("NOT IMPLEMENTED", status.displayValue());
    }
}

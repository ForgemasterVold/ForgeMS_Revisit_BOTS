package server.progression;

import net.server.Server;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ForgeBotPopulationQueueTest {
    @Test void duplicateRequestsAreRejectedAndAnEndedWaveCanRestart() {
        ScheduledExecutorService scheduler = mock(ScheduledExecutorService.class);
        ScheduledFuture<?> future = mock(ScheduledFuture.class);
        doReturn(future).when(scheduler).scheduleWithFixedDelay(any(Runnable.class), eq(0L), eq(3L), eq(TimeUnit.SECONDS));
        Server server = mock(Server.class);
        when(server.isOnline()).thenReturn(false);
        try (MockedStatic<Server> servers = mockStatic(Server.class)) {
            servers.when(Server::getInstance).thenReturn(server);
            assertTrue(ForgeBotPopulationService.request(false, scheduler));
            assertFalse(ForgeBotPopulationService.request(false, scheduler));
            assertFalse(ForgeBotPopulationService.request(true, scheduler));
            ArgumentCaptor<Runnable> tick = ArgumentCaptor.forClass(Runnable.class);
            verify(scheduler).scheduleWithFixedDelay(tick.capture(), eq(0L), eq(3L), eq(TimeUnit.SECONDS));
            assertTrue(ForgeBotPopulationService.status().contains("queued=74"));
            tick.getValue().run(); // offline completion, without spawning anything
            verify(future).cancel(false);
            assertTrue(ForgeBotPopulationService.request(true, scheduler));
            tick.getValue().run();
        }
    }
    @Test void rejectedSchedulingDoesNotLeavePopulationPermanentlyBusy() {
        ScheduledExecutorService rejecting = mock(ScheduledExecutorService.class);
        when(rejecting.scheduleWithFixedDelay(any(Runnable.class), anyLong(), anyLong(), any()))
                .thenThrow(new RejectedExecutionException("test"));
        assertThrows(RejectedExecutionException.class, () -> ForgeBotPopulationService.request(false, rejecting));
        assertTrue(ForgeBotPopulationService.status().contains("queued=0"));
    }
}

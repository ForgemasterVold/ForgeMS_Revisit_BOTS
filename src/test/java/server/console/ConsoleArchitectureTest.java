package server.console;

import client.Character;
import org.junit.jupiter.api.Test;
import server.console.panels.AdminLogPanel;
import server.console.panels.BossesPanel;
import server.console.panels.ChatObservationPanel;
import server.console.panels.EventsPanel;
import server.console.panels.ExchangeLogPanel;
import server.console.panels.ItemForgePanel;
import server.console.panels.MapsPanel;
import server.console.panels.ModerationPanel;
import server.console.panels.ServerPanel;
import server.console.panels.WinnersLogPanel;
import server.console.service.ChatObservationService;
import server.console.service.EventRateService;
import server.console.service.EventWinnerService;
import server.console.service.ItemForgeService;

import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ConsoleArchitectureTest {
    @Test
    void constructsEveryRequiredPlaceholderPanelClass() {
        assertDoesNotThrow(() -> SwingUtilities.invokeAndWait(() -> {
            new ChatObservationPanel();
            new ItemForgePanel();
            new EventsPanel();
            new BossesPanel();
            new MapsPanel();
            new ModerationPanel();
            new AdminLogPanel();
            new WinnersLogPanel();
            new ExchangeLogPanel();
            new ServerPanel();
        }));
    }

    @Test
    void serviceSkeletonsReportTheirRealPhaseOneAvailability() {
        assertEquals(ChatObservationService.Availability.AVAILABLE,
                ChatObservationService.getInstance().availability());
        assertEquals(EventRateService.Availability.AVAILABLE,
                EventRateService.getInstance().snapshot().availability());
        assertEquals(ItemForgeService.Availability.AVAILABLE,
                ItemForgeService.getInstance().availability());
        assertEquals(EventWinnerService.PersistenceStatus.DATABASE,
                EventWinnerService.getInstance().persistenceStatus());
        assertEquals(ConsoleAuditService.PersistenceStatus.DATABASE_LOGGER_AND_MEMORY,
                ConsoleAuditService.getInstance().persistenceStatus());
    }

    @Test
    void auditServiceRecordsStructuredSanitizedActionsInMemory() {
        Character actor = mock(Character.class);
        Character target = mock(Character.class);
        when(actor.getId()).thenReturn(10);
        when(actor.getName()).thenReturn("Casey");
        when(actor.gmLevel()).thenReturn(6);
        when(target.getId()).thenReturn(20);
        when(target.getName()).thenReturn("PlayerA");

        ConsoleAuditService.AuditEntry entry = ConsoleAuditService.getInstance()
                .record(actor, "WARP\nPLAYER", target, "map=910000016\r\nmanual");

        assertEquals("WARP PLAYER", entry.actionType());
        assertEquals("map=910000016  manual", entry.details());
        assertEquals(entry, ConsoleAuditService.getInstance().recentEntries(1).getFirst());
    }
}

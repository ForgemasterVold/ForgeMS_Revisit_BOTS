package server.console;

import org.junit.jupiter.api.Test;
import server.console.model.ConsolePlayerSummary;
import server.console.panels.DashboardPanel;
import server.console.panels.PlayersPanel;
import service.ForgeHealthService;

import javax.swing.SwingUtilities;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class ConsolePanelsSmokeTest {
    @Test
    void constructsAndRefreshesPhaseOnePanelsOnTheEventDispatchThread() {
        assertDoesNotThrow(() -> SwingUtilities.invokeAndWait(() -> {
            DashboardPanel dashboard = new DashboardPanel();
            ForgeHealthService.ComponentStatus ok = ForgeHealthService.ComponentStatus.ok();
            dashboard.update(new ForgeHealthService.ForgeHealthSnapshot(
                    true, 2, 10_000, 10, 10, 10, 10,
                    ok, ok, ok, ok, ok, ok, ok, ok, ok, ok,
                    ForgeHealthService.ComponentStatus.notImplemented("future")));

            PlayersPanel players = new PlayersPanel(new NoOpPlayerActions());
            players.updatePlayers(List.of(
                    new ConsolePlayerSummary(1, "Admin", 200, 900, "GM", 0, 1, 100000000,
                            "Henesys", 6),
                    new ConsolePlayerSummary(2, "Player", 120, 112, "Hero", 0, 1, 100000000,
                            "Henesys", 0)));
        }));
    }

    private static final class NoOpPlayerActions implements PlayersPanel.Actions {
        @Override public void refresh() {}
        @Override public void loadDetails(int actorId, int targetId) {}
        @Override public void sendMessage(int actorId, int targetId, String message) {}
        @Override public void warpStaffToPlayer(int actorId, int targetId) {}
        @Override public void warpPlayerToStaff(int actorId, int targetId) {}
        @Override public void warpPlayerToMap(int actorId, int targetId, int mapId) {}
        @Override public void healPlayer(int actorId, int targetId) {}
        @Override public void savePlayer(int actorId, int targetId) {}
        @Override public void viewInventory(int actorId, int targetId) {}
        @Override public void disconnectPlayer(int actorId, int targetId) {}
    }
}

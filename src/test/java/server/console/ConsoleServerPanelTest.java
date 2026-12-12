package server.console;

import org.junit.jupiter.api.Test;
import server.console.model.ConsolePlayerSummary;
import server.console.panels.ServerPanel;
import server.console.service.ConsoleServerControlService;
import service.ForgeHealthService;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleServerPanelTest {
    @Test
    void exposesExactControlsAndGuardsThemWithGmSix() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ServerPanel panel = new ServerPanel();
            panel.update(health(), List.of(player("Intern", 1)),
                    ConsoleServerControlService.ScheduledActionSnapshot.none());

            List<JButton> buttons = buttons(panel).stream()
                    .filter(button -> !button.getText().isBlank())
                    .toList();
            assertEquals(List.of(
                            "Shutdown Now",
                            "Shutdown 5 Min",
                            "Shutdown 10 Min",
                            "Restart 2 Min",
                            "Restart 5 Min",
                            "Cancel Scheduled Action"),
                    buttons.stream().map(JButton::getText).toList());
            assertTrue(buttons.stream().noneMatch(JButton::isEnabled));

            panel.update(health(), List.of(player("Admin", 6)),
                    ConsoleServerControlService.ScheduledActionSnapshot.none());
            assertTrue(buttons.stream().limit(5).allMatch(JButton::isEnabled));
            assertFalse(buttons.getLast().isEnabled());
        });
    }

    private static List<JButton> buttons(Container root) {
        List<JButton> buttons = new ArrayList<>();
        collectButtons(root, buttons);
        return buttons;
    }

    private static void collectButtons(Container root, List<JButton> buttons) {
        for (Component component : root.getComponents()) {
            if (component instanceof JButton button) {
                buttons.add(button);
            }
            if (component instanceof Container container) {
                collectButtons(container, buttons);
            }
        }
    }

    private static ConsolePlayerSummary player(String name, int gmLevel) {
        return new ConsolePlayerSummary(1, name, 200, 900, "GM", 0, 1,
                100000000, "Henesys", gmLevel);
    }

    private static ForgeHealthService.ForgeHealthSnapshot health() {
        ForgeHealthService.ComponentStatus ok = ForgeHealthService.ComponentStatus.ok();
        return new ForgeHealthService.ForgeHealthSnapshot(
                true, 1, 30_000, 10, 10, 10, 10,
                ok, ok, ok, ok, ok, ok, ok, ok, ok, ok,
                ForgeHealthService.ComponentStatus.notImplemented("future"));
    }
}

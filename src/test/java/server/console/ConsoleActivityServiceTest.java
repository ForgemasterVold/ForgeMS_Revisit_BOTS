package server.console;

import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleActivityServiceTest {
    @Test
    void boundsAndFiltersTheLiveViewWithoutLosingFilteredEntries() throws Exception {
        ConsoleActivityService activity = new ConsoleActivityService(3);
        activity.info("first");
        activity.success("second");
        activity.warn("third");
        activity.error("fourth");

        assertEquals(3, activity.size());
        assertFalse(activity.entries().stream().anyMatch(entry -> entry.message().equals("first")));

        ConsoleActivityPanel[] panel = new ConsoleActivityPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            panel[0] = new ConsoleActivityPanel(activity);
            assertTrue(panel[0].isAutoScrollEnabled());
            panel[0].setErrorsOnly(true);
        });
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(panel[0].displayedText().contains("third"));
            assertTrue(panel[0].displayedText().contains("fourth"));
            assertFalse(panel[0].displayedText().contains("second"));
            panel[0].setCollapsed(true);
        });

        activity.info("collected while collapsed");
        SwingUtilities.invokeAndWait(() -> {
            panel[0].setErrorsOnly(false);
            panel[0].setCollapsed(false);
        });
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(panel[0].displayedText().contains("collected while collapsed"));
            assertEquals(3, panel[0].viewCount());
            activity.security("PlayerA triggered PACKET_EDIT");
        });
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(panel[0].displayedAntiCheat().contains("PACKET_EDIT"));
            panel[0].close();
        });
    }

    @Test
    void sanitizesSecretsAndKeepsEntriesSingleLine() {
        ConsoleActivityService activity = new ConsoleActivityService(10);
        activity.error("request failed\ntoken=do-not-display");

        String line = activity.entries().getFirst().formattedLine();
        assertFalse(line.contains("do-not-display"));
        assertFalse(line.contains("\n"));
        assertTrue(line.contains("token=[REDACTED]"));
    }
}

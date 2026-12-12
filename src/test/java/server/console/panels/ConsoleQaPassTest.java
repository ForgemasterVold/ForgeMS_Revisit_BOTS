package server.console.panels;

import org.junit.jupiter.api.Test;
import server.console.ConsoleTheme;
import server.console.model.ConsolePlayerSummary;
import server.console.service.ChatObservationService.ChatCategory;
import server.console.service.ChatObservationService.ObservedChat;
import server.console.service.ChatObservationService.ObservationSnapshot;
import server.console.service.ChatObservationService.ObservationTarget;
import server.console.service.ChatObservationService.TargetType;
import server.console.service.ConsoleStaticDataService.MapReference;

import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Focused regression coverage for the 9/7 staff-console QA pass. */
class ConsoleQaPassTest {
    @Test
    void mapCatalogFiltersInMemoryAndUsesEightAuthoritativeChannels() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MapsPanel panel = new MapsPanel();
            panel.updateReferenceData(List.of(
                    new MapReference(100000000, "Map/Map0/100000000.img", "Henesys"),
                    new MapReference(910000000, "Map/Map9/910000000.img", "Free Market Entrance")
            ), IntStream.rangeClosed(1, 8).boxed().toList());

            JTable table = descendants(panel, JTable.class).getFirst();
            assertEquals(List.of("Map ID", "Map Key", "Display Name"), columnNames(table));
            assertTrue(table.getCellSelectionEnabled());
            assertEquals(2, table.getRowCount());

            JTextField search = descendants(panel, JTextField.class).stream()
                    .filter(field -> field.getToolTipText() != null
                            && field.getToolTipText().startsWith("Filter the cached list"))
                    .findFirst().orElseThrow();
            search.setText("henesys");
            assertEquals(1, table.getRowCount());
            assertEquals(100000000, table.getValueAt(0, 0));

            JComboBox<?> channel = descendants(panel, JComboBox.class).stream()
                    .filter(combo -> combo.getItemCount() == 8
                            && combo.getItemAt(0) instanceof Integer)
                    .findFirst().orElseThrow();
            assertEquals(1, channel.getItemAt(0));
            assertEquals(8, channel.getItemAt(7));

            table.setRowSelectionInterval(0, 0);
            JTextField mapId = descendants(panel, JTextField.class).stream()
                    .filter(field -> "Exact map ID used by map actions".equals(field.getToolTipText()))
                    .findFirst().orElseThrow();
            assertEquals("100000000", mapId.getText());
        });
    }

    @Test
    void chatObservationUsesCharacterBrowserExactColumnsAndNeutralThreatPlaceholder() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ChatObservationPanel panel = new ChatObservationPanel();
            panel.updatePlayers(List.of(
                    player(1, "Casey", 6),
                    player(2, "PlayerA", 0),
                    player(3, "9Lives", 0)
            ));

            List<String> letters = descendants(panel, JToggleButton.class).stream()
                    .map(JToggleButton::getText)
                    .filter(text -> text != null && text.matches("[A-Z#]"))
                    .toList();
            assertEquals(27, letters.size());
            assertTrue(letters.containsAll(List.of("A", "M", "Z", "#")));

            JTextField characterSearch = descendants(panel, JTextField.class).stream()
                    .filter(field -> "Search the already-loaded online character list"
                            .equals(field.getToolTipText()))
                    .findFirst().orElseThrow();
            characterSearch.setText("9Li");
            JList<?> characters = descendants(panel, JList.class).getFirst();
            assertEquals(1, characters.getModel().getSize());
            assertEquals("9Lives", ((ConsolePlayerSummary) characters.getModel().getElementAt(0)).name());

            panel.updateObservation(new ObservationSnapshot(
                    true,
                    new ObservationTarget(TargetType.PLAYER, 0, "Casey"),
                    Set.of(ChatCategory.WHISPER),
                    List.of(new ObservedChat(
                            Instant.parse("2026-09-08T05:00:00Z"), ChatCategory.WHISPER,
                            "Casey", "PlayerA", 8, 100000000, "Meet me in Henesys."))
            ));

            JTable table = descendants(panel, JTable.class).getFirst();
            assertEquals(List.of("TIME", "SENDER", "MESSAGE", "RECIPIENT",
                    "CHANNEL", "MAP ID", "THREAT LEVEL"), columnNames(table));
            assertEquals("Meet me in Henesys.", table.getValueAt(0, 2));
            assertEquals("PlayerA", table.getValueAt(0, 3));
            assertEquals(8, table.getValueAt(0, 4));
            assertEquals(100000000, table.getValueAt(0, 5));
            assertEquals("—", table.getValueAt(0, 6));
            assertTrue(table.getColumnModel().getColumn(2).getPreferredWidth()
                    > table.getColumnModel().getColumn(1).getPreferredWidth());

            assertEquals(ConsoleTheme.TEXT, ConsoleTheme.chatCategoryColor("GLOBAL"));
            assertEquals(ConsoleTheme.TEXT, ConsoleTheme.chatCategoryColor("CHANNEL"));
            assertEquals(new java.awt.Color(0xC8A2FF), ConsoleTheme.chatCategoryColor("PARTY"));
            assertEquals(new java.awt.Color(0xF59E42), ConsoleTheme.chatCategoryColor("BUDDY"));
            assertEquals(new java.awt.Color(0x9BE564), ConsoleTheme.chatCategoryColor("WHISPER"));
            assertEquals(new java.awt.Color(0xC9899B), ConsoleTheme.chatCategoryColor("SPOUSE"));
            assertEquals(new java.awt.Color(0xFF5CA8), ConsoleTheme.chatCategoryColor("GUILD"));
            assertEquals(new java.awt.Color(0x52D6E8), ConsoleTheme.chatCategoryColor("PRIVATE"));
        });
    }

    private static ConsolePlayerSummary player(int id, String name, int gmLevel) {
        return new ConsolePlayerSummary(id, name, 200, gmLevel > 0 ? 900 : 112,
                gmLevel > 0 ? "GM" : "Hero", 0, 1, 100000000, "Henesys", gmLevel);
    }

    private static List<String> columnNames(JTable table) {
        return IntStream.range(0, table.getColumnCount())
                .mapToObj(table::getColumnName)
                .toList();
    }

    private static <T extends Component> List<T> descendants(Component root, Class<T> type) {
        List<T> matches = new ArrayList<>();
        collect(root, type, matches);
        return matches;
    }

    private static <T extends Component> void collect(Component current, Class<T> type, List<T> matches) {
        if (type.isInstance(current)) matches.add(type.cast(current));
        if (current instanceof Container container) {
            for (Component child : container.getComponents()) collect(child, type, matches);
        }
    }
}

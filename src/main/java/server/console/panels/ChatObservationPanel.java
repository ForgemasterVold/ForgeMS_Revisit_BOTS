package server.console.panels;

import server.console.ConsoleTheme;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsolePlayerSummary;
import server.console.service.ChatObservationService.ChatCategory;
import server.console.service.ChatObservationService.ObservedChat;
import server.console.service.ChatObservationService.ObservationSnapshot;
import server.console.service.ChatObservationService.ObservationTarget;
import server.console.service.ChatObservationService.TargetType;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Session-only, targeted chat observation UI. Observed messages are never persisted. */
public final class ChatObservationPanel extends JPanel {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    private final Actions actions;
    private final JComboBox<ConsolePlayerSummary> actor = new JComboBox<>();
    private final JComboBox<TargetType> targetType = new JComboBox<>(TargetType.values());
    private final JTextField numericTarget = new JTextField(13);
    private final CharacterSelectorPanel characterSelector =
            new CharacterSelectorPanel(ignored -> updateObservedCharacterLabel());
    private final Map<ChatCategory, JCheckBox> filters = new EnumMap<>(ChatCategory.class);
    private final ChatTableModel model = new ChatTableModel();
    private final JTable table = new JTable(model);
    private final JLabel status = PanelSupport.status();
    private final JLabel observedCharacter = new JLabel("Observe: select a character below");

    public ChatObservationPanel() { this(Actions.NO_OP); }

    public ChatObservationPanel(Actions actions) {
        super(new BorderLayout());
        this.actions = actions;
        JPanel root = PanelSupport.root("Chat Observation",
                "Target one player, map, or channel. Observation remains session-only and is not archived.");
        JPanel workspace = new JPanel(new BorderLayout(0, 9));
        workspace.setOpaque(false);
        JPanel controls = new JPanel(new BorderLayout(0, 5));
        controls.setBackground(ConsoleTheme.PANEL);
        controls.setBorder(ConsoleTheme.titledBorder("Observation Controls"));

        JPanel selection = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        selection.setOpaque(false);
        ConsoleTheme.styleCombo(actor);
        ConsoleTheme.styleCombo(targetType);
        ConsoleTheme.styleInput(numericTarget);
        selection.add(new JLabel("Acting staff"));
        selection.add(actor);
        selection.add(new JLabel("Observe"));
        selection.add(targetType);
        selection.add(numericTarget);
        observedCharacter.setForeground(ConsoleTheme.FORGE_AMBER);
        selection.add(observedCharacter);

        var start = PanelSupport.button("Start Observation", true);
        var stop = PanelSupport.destructiveButton("Stop Observation");
        start.addActionListener(event -> start());
        stop.addActionListener(event -> {
            ConsolePlayerSummary selected = (ConsolePlayerSummary) actor.getSelectedItem();
            if (selected != null) actions.stop(selected.characterId());
        });
        selection.add(start);
        selection.add(stop);
        controls.add(selection, BorderLayout.NORTH);
        controls.add(characterSelector, BorderLayout.CENTER);

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterRow.setOpaque(false);
        filterRow.add(new JLabel("Chat filters"));
        for (ChatCategory category : ChatCategory.values()) {
            JCheckBox box = new JCheckBox(categoryLabel(category), true);
            ConsoleTheme.styleCheckBox(box);
            box.setForeground(ConsoleTheme.chatCategoryColor(category.name()));
            filters.put(category, box);
            filterRow.add(box);
        }
        controls.add(filterRow, BorderLayout.SOUTH);
        workspace.add(controls, BorderLayout.NORTH);

        configureTable();
        JPanel tableArea = new JPanel(new BorderLayout(0, 7));
        tableArea.setOpaque(false);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.getViewport().setBackground(ConsoleTheme.PANEL);
        tableArea.add(tableScroll, BorderLayout.CENTER);
        tableArea.add(status, BorderLayout.SOUTH);
        workspace.add(tableArea, BorderLayout.CENTER);
        root.add(workspace, BorderLayout.CENTER);
        add(root, BorderLayout.CENTER);
        targetType.addActionListener(event -> updateTargetMode());
        updateTargetMode();
    }

    private void start() {
        ConsolePlayerSummary selected = (ConsolePlayerSummary) actor.getSelectedItem();
        if (selected == null) { showResult(ConsoleActionResult.failure("Select an online staff member.")); return; }
        try {
            TargetType type = (TargetType) targetType.getSelectedItem();
            ConsolePlayerSummary observed = characterSelector.selectedCharacter();
            String value = numericTarget.getText().trim();
            ObservationTarget observationTarget = type == TargetType.PLAYER
                    ? new ObservationTarget(type, 0, observed == null ? "" : observed.name())
                    : new ObservationTarget(type, Integer.parseInt(value), "");
            Set<ChatCategory> selectedFilters = EnumSet.noneOf(ChatCategory.class);
            filters.forEach((category, box) -> { if (box.isSelected()) selectedFilters.add(category); });
            actions.start(selected.characterId(), observationTarget, selectedFilters);
        } catch (IllegalArgumentException exception) {
            showResult(ConsoleActionResult.failure("Enter a valid player name or numeric map/channel ID."));
        }
    }

    public void updatePlayers(List<ConsolePlayerSummary> players) {
        Integer selected = actor.getSelectedItem() instanceof ConsolePlayerSummary p ? p.characterId() : null;
        actor.removeAllItems();
        players.stream().filter(ConsolePlayerSummary::isStaff).forEach(actor::addItem);
        if (selected != null) for (int i = 0; i < actor.getItemCount(); i++)
            if (actor.getItemAt(i).characterId() == selected) actor.setSelectedIndex(i);
        characterSelector.setCharacters(players);
        updateObservedCharacterLabel();
    }

    public int selectedActorId() {
        return actor.getSelectedItem() instanceof ConsolePlayerSummary p ? p.characterId() : 0;
    }

    public void updateObservation(ObservationSnapshot snapshot) {
        boolean nearBottom = table.getRowCount() == 0
                || table.getVisibleRect().y + table.getVisibleRect().height
                >= table.getHeight() - table.getRowHeight() * 2;
        model.updateMessages(snapshot.messages());
        if (nearBottom && table.getRowCount() > 0) {
            table.scrollRectToVisible(table.getCellRect(table.getRowCount() - 1, 0, true));
        }
        status.setText(snapshot.active()
                ? "Observing " + snapshot.target().description() + " — " + snapshot.messages().size() + " captured message(s)."
                : "No active observation.");
        status.setForeground(snapshot.active() ? ConsoleTheme.GOOD : ConsoleTheme.MUTED_TEXT);
    }

    public void showResult(ConsoleActionResult result) {
        status.setText(result.message());
        status.setForeground(result.success() ? ConsoleTheme.GOOD : ConsoleTheme.WARNING);
    }

    private static String pretty(Enum<?> value) {
        String text = value.name().toLowerCase().replace('_', ' ');
        return java.lang.Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String categoryLabel(ChatCategory category) {
        return switch (category) {
            case GENERAL -> "Global / Channel";
            case PRIVATE_CHAT -> "Private";
            default -> pretty(category);
        };
    }

    private void configureTable() {
        ConsoleTheme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setCellSelectionEnabled(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setDefaultRenderer(Object.class, new ChatRenderer());
        int[] widths = {82, 125, 520, 125, 72, 100, 105};
        for (int column = 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }
        table.getColumnModel().getColumn(2).setMinWidth(240);
    }

    private void updateTargetMode() {
        boolean playerMode = targetType.getSelectedItem() == TargetType.PLAYER;
        characterSelector.setVisible(playerMode);
        observedCharacter.setVisible(playerMode);
        numericTarget.setVisible(!playerMode);
        numericTarget.setToolTipText(targetType.getSelectedItem() == TargetType.MAP
                ? "Authoritative map ID"
                : "Authoritative channel ID");
        revalidate();
        repaint();
    }

    private void updateObservedCharacterLabel() {
        ConsolePlayerSummary selected = characterSelector.selectedCharacter();
        observedCharacter.setText(selected == null
                ? "Observe: select a character below"
                : "Observe: " + selected.name() + " (Ch " + selected.channel()
                + ", Map " + selected.mapId() + ")");
    }

    private final class ChatRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable source,
                Object value,
                boolean selected,
                boolean focused,
                int row,
                int column
        ) {
            Component component = super.getTableCellRendererComponent(
                    source, value, selected, focused, row, column);
            if (!selected) {
                int modelRow = source.convertRowIndexToModel(row);
                component.setForeground(ConsoleTheme.chatCategoryColor(
                        model.categoryAt(modelRow).name()));
                component.setBackground(ConsoleTheme.PANEL);
            }
            return component;
        }
    }

    private static final class ChatTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "TIME", "SENDER", "MESSAGE", "RECIPIENT", "CHANNEL", "MAP ID", "THREAT LEVEL"
        };
        private List<ObservedChat> messages = List.of();

        void updateMessages(List<ObservedChat> updated) {
            List<ObservedChat> next = List.copyOf(updated);
            if (next.equals(messages)) return;
            if (next.size() >= messages.size()
                    && next.subList(0, messages.size()).equals(messages)) {
                int firstAdded = messages.size();
                messages = next;
                if (firstAdded < next.size()) {
                    fireTableRowsInserted(firstAdded, next.size() - 1);
                }
                return;
            }
            messages = next;
            fireTableDataChanged();
        }

        ChatCategory categoryAt(int row) {
            return messages.get(row).category();
        }

        @Override public int getRowCount() { return messages.size(); }

        @Override public int getColumnCount() { return COLUMNS.length; }

        @Override public String getColumnName(int column) { return COLUMNS[column]; }

        @Override
        public Object getValueAt(int row, int column) {
            ObservedChat chat = messages.get(row);
            return switch (column) {
                case 0 -> TIME.format(chat.timestamp());
                case 1 -> chat.senderName();
                case 2 -> chat.message();
                case 3 -> chat.recipientName();
                case 4 -> chat.channel();
                case 5 -> chat.mapId();
                case 6 -> "—";
                default -> "";
            };
        }
    }

    public interface Actions {
        Actions NO_OP = new Actions() {};
        default void start(int actorId, ObservationTarget target, Set<ChatCategory> filters) {}
        default void stop(int actorId) {}
    }
}

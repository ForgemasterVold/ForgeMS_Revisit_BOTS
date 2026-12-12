package server.console.panels;

import client.inventory.InventoryType;
import server.console.ConsoleTheme;
import server.console.ConsoleAuditService;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleInventoryItem;
import server.console.model.ConsolePlayerDetails;
import server.console.model.ConsolePlayerSummary;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

public final class PlayersPanel extends JPanel {
    private final Actions actions;
    private final PlayerTableModel playerTableModel = new PlayerTableModel();
    private final JTable playerTable = new JTable(playerTableModel);
    private final TableRowSorter<PlayerTableModel> playerSorter = new TableRowSorter<>(playerTableModel);
    private final DefaultComboBoxModel<ConsolePlayerSummary> actorModel = new DefaultComboBoxModel<>();
    private final JComboBox<ConsolePlayerSummary> actorBox = new JComboBox<>(actorModel);
    private final JComboBox<SearchScope> searchScopeBox = new JComboBox<>(SearchScope.values());
    private final JComboBox<PlayerAction> actionBox = new JComboBox<>(PlayerAction.values());
    private final JTextField searchField = new JTextField(24);
    private final JLabel playerCount = new JLabel("0 online");
    private final Map<String, JLabel> detailValues = new LinkedHashMap<>();
    private final ActionHistoryPanel actionHistory = new ActionHistoryPanel(
            "Character Action History",
            "Recorded staff actions for the selected character.",
            "No recorded staff actions for the selected character.");
    private InventoryDialog inventoryDialog;
    private boolean updatingPlayers;

    public PlayersPanel(Actions actions) {
        super(new BorderLayout(12, 12));
        this.actions = actions;
        setBackground(ConsoleTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        add(createToolbar(), BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);
        configureListeners();
    }

    public void updatePlayers(List<ConsolePlayerSummary> players) {
        updatingPlayers = true;
        try {
            int previousActor = actorId();
            int previousTarget = targetId();
            actorModel.removeAllElements();
            for (ConsolePlayerSummary player : players) {
                if (player.isStaff()) {
                    actorModel.addElement(player);
                }
            }
            selectActor(previousActor);
            playerTableModel.setPlayers(players);
            playerCount.setText(players.size() + " online");
            selectTarget(previousTarget);
        } finally {
            updatingPlayers = false;
        }
    }

    public void updateDetails(Optional<ConsolePlayerDetails> details) {
        if (details.isEmpty() || details.get().characterId() != targetId()) {
            clearDetails();
            return;
        }

        ConsolePlayerDetails player = details.get();
        setDetail("Character ID", Integer.toString(player.characterId()));
        setDetail("Name", player.name());
        setDetail("Level", Integer.toString(player.level()));
        setDetail("Job", player.jobName() + " (" + player.jobId() + ")");
        setDetail("Channel", Integer.toString(player.channel()));
        setDetail("Map", player.mapId() + " — " + player.mapName());
        setDetail("Mesos", formatNumber(player.mesos()));
        setDetail("Rebirth Count", formatNumber(player.rebirths()));
        setDetail("Rebirth Rank", player.rebirthRank());
        setDetail("Current Gold Leaves", formatNumber(player.currentGoldLeaves()));
        setDetail("Lifetime Gold Leaves", formatNumber(player.lifetimeGoldLeaves()));
        setDetail("Gold Leaf Rank", player.goldLeafRank());
        setDetail("MSI Amount", formatNumber(player.msiAmount()));
        setDetail("Belt Progression", player.beltProgressionStage());
        setDetail("AutoRB", player.autoRebirth() ? "Enabled" : "Disabled");
        setDetail("AutoGL", player.autoGoldLeaf() ? "Enabled" : "Disabled");
    }

    public void updateActionHistory(List<ConsoleAuditService.AuditEntry> entries) {
        actionHistory.updateEntries(entries);
    }

    public int selectedActorId() {
        return actorId();
    }

    public int selectedTargetId() {
        return targetId();
    }

    public void showInventory(
            Frame owner,
            String playerName,
            List<ConsoleInventoryItem> items,
            Runnable refreshAction
    ) {
        if (inventoryDialog == null || !inventoryDialog.isDisplayable()) {
            inventoryDialog = new InventoryDialog(owner);
        }
        inventoryDialog.updateInventory(playerName, items, refreshAction);
        inventoryDialog.setVisible(true);
        inventoryDialog.toFront();
    }

    public void showResult(ConsoleActionResult result) {
        JOptionPane.showMessageDialog(
                this,
                result.message(),
                result.success() ? "ForgeMS Console" : "Action Failed",
                result.success() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
        if (result.success()) {
            actions.refresh();
            requestDetails();
        }
    }

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(12, 8));
        toolbar.setOpaque(false);

        JPanel heading = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        heading.setOpaque(false);
        JLabel title = new JLabel("Online Players");
        title.setForeground(ConsoleTheme.TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        heading.add(title);
        playerCount.setForeground(ConsoleTheme.MUTED_TEXT);
        heading.add(playerCount);
        toolbar.add(heading, BorderLayout.NORTH);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        filters.add(mutedLabel("Search"));
        ConsoleTheme.styleInput(searchField);
        searchField.setToolTipText("Type to filter the online player table");
        filters.add(searchField);
        filters.add(mutedLabel("in"));
        ConsoleTheme.styleCombo(searchScopeBox);
        filters.add(searchScopeBox);
        filters.add(mutedLabel("Acting staff"));
        actorBox.setPrototypeDisplayValue(new ConsolePlayerSummary(
                0, "LongStaffName", 0, 0, "", 0, 0, 0, "", 6));
        ConsoleTheme.styleCombo(actorBox);
        filters.add(actorBox);
        JButton refresh = new JButton("Refresh");
        ConsoleTheme.styleButton(refresh, false);
        refresh.addActionListener(event -> actions.refresh());
        filters.add(refresh);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(createActions(), BorderLayout.SOUTH);
        return toolbar;
    }

    private JSplitPane createMainContent() {
        playerTable.setRowSorter(playerSorter);
        playerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        playerTable.setFillsViewportHeight(true);
        playerTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        ConsoleTheme.styleTable(playerTable);
        playerTable.getColumnModel().getColumn(0).setPreferredWidth(125);
        playerTable.getColumnModel().getColumn(1).setPreferredWidth(55);
        playerTable.getColumnModel().getColumn(2).setPreferredWidth(175);
        playerTable.getColumnModel().getColumn(3).setPreferredWidth(65);
        playerTable.getColumnModel().getColumn(4).setPreferredWidth(260);

        JScrollPane playerScroll = new JScrollPane(playerTable);
        playerScroll.setBorder(BorderFactory.createLineBorder(ConsoleTheme.BORDER));
        JTabbedPane selectedPlayerViews = new JTabbedPane();
        JScrollPane detailsScroll = new JScrollPane(createDetailsPanel());
        detailsScroll.setBorder(BorderFactory.createEmptyBorder());
        detailsScroll.getViewport().setBackground(ConsoleTheme.PANEL);
        detailsScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        detailsScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        selectedPlayerViews.addTab("Player Details", detailsScroll);
        selectedPlayerViews.addTab("Action History", actionHistory);
        ConsoleTheme.styleTabs(selectedPlayerViews);
        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT, playerScroll, selectedPlayerViews);
        splitPane.setResizeWeight(0.58);
        splitPane.setDividerLocation(650);
        ConsoleTheme.styleSplitPane(splitPane);
        return splitPane;
    }

    private JPanel createDetailsPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(ConsoleTheme.PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                ConsoleTheme.titledBorder("Selected Player"),
                BorderFactory.createEmptyBorder(7, 5, 7, 5)));

        String[] fields = {
                "Character ID", "Name", "Level", "Job", "Channel", "Map", "Mesos",
                "Rebirth Count", "Rebirth Rank", "Current Gold Leaves", "Lifetime Gold Leaves",
                "Gold Leaf Rank", "MSI Amount", "Belt Progression", "AutoRB", "AutoGL"
        };
        for (int row = 0; row < fields.length; row++) {
            GridBagConstraints labelConstraints = detailConstraints(0, row);
            JLabel label = new JLabel(fields[row] + ":");
            label.setForeground(ConsoleTheme.MUTED_TEXT);
            panel.add(label, labelConstraints);

            GridBagConstraints valueConstraints = detailConstraints(1, row);
            valueConstraints.weightx = 1;
            JLabel value = new JLabel("N/A");
            value.setForeground(ConsoleTheme.TEXT);
            value.setFont(value.getFont().deriveFont(Font.BOLD));
            detailValues.put(fields[row], value);
            panel.add(value, valueConstraints);
        }

        GridBagConstraints filler = detailConstraints(0, fields.length);
        filler.gridwidth = 2;
        filler.weighty = 1;
        JPanel empty = new JPanel();
        empty.setOpaque(false);
        panel.add(empty, filler);
        return panel;
    }

    private JPanel createActions() {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setOpaque(false);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        controls.setOpaque(false);
        controls.add(mutedLabel("Player action"));
        actionBox.setPrototypeDisplayValue(PlayerAction.WARP_PLAYER_TO_STAFF);
        ConsoleTheme.styleCombo(actionBox);
        controls.add(actionBox);
        JButton run = new JButton("Run Action");
        ConsoleTheme.styleButton(run, true);
        run.addActionListener(event -> executeSelectedAction());
        controls.add(run);
        panel.add(controls, BorderLayout.WEST);

        JLabel hint = new JLabel("Actions use the selected staff identity and selected player.");
        hint.setForeground(ConsoleTheme.MUTED_TEXT);
        panel.add(hint, BorderLayout.EAST);
        return panel;
    }

    private void configureListeners() {
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                filterPlayers();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                filterPlayers();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                filterPlayers();
            }
        });
        searchScopeBox.addActionListener(event -> filterPlayers());
        searchField.addActionListener(event -> {
            if (playerTable.getRowCount() > 0) {
                playerTable.setRowSelectionInterval(0, 0);
                requestDetails();
            }
        });
        actorBox.addActionListener(event -> {
            if (!updatingPlayers) {
                ConsolePlayerSummary actor = selectedActor();
                if (actor != null) {
                    actions.actingStaffChanged(actor);
                }
                requestDetails();
            }
        });
        playerTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !updatingPlayers) {
                ConsolePlayerSummary target = selectedTarget();
                if (target != null) {
                    actions.playerSelected(selectedActor(), target);
                }
                requestDetails();
            }
        });
    }

    private void filterPlayers() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            playerSorter.setRowFilter(null);
            return;
        }

        String expression = "(?i)" + Pattern.quote(query);
        SearchScope scope = (SearchScope) searchScopeBox.getSelectedItem();
        int[] columns = scope == null ? new int[0] : scope.columns;
        playerSorter.setRowFilter(columns.length == 0
                ? RowFilter.regexFilter(expression)
                : RowFilter.regexFilter(expression, columns));
    }

    private void executeSelectedAction() {
        PlayerAction action = (PlayerAction) actionBox.getSelectedItem();
        if (action == null) {
            return;
        }
        switch (action) {
            case SEND_MESSAGE -> sendMessage();
            case WARP_STAFF_TO_PLAYER -> withSelection(actions::warpStaffToPlayer);
            case WARP_PLAYER_TO_STAFF -> withSelection(actions::warpPlayerToStaff);
            case WARP_PLAYER_TO_MAP -> warpPlayerToMap();
            case HEAL -> withSelection(actions::healPlayer);
            case SAVE -> withSelection(actions::savePlayer);
            case DISCONNECT -> disconnectSelectedPlayer();
            case VIEW_INFO -> requestDetails();
            case VIEW_INVENTORY -> withSelection(actions::viewInventory);
        }
    }

    private void sendMessage() {
        int[] selection = selection();
        if (selection == null) {
            return;
        }
        String message = JOptionPane.showInputDialog(this, "Message:", "Send Message", JOptionPane.PLAIN_MESSAGE);
        if (message != null) {
            actions.sendMessage(selection[0], selection[1], message);
        }
    }

    private void warpPlayerToMap() {
        int[] selection = selection();
        if (selection == null) {
            return;
        }
        String input = JOptionPane.showInputDialog(this, "Destination map ID:", "Warp Player", JOptionPane.PLAIN_MESSAGE);
        if (input == null) {
            return;
        }
        try {
            actions.warpPlayerToMap(selection[0], selection[1], Integer.parseInt(input.trim()));
        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(this, "Enter a valid numeric map ID.", "Invalid Map",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void disconnectSelectedPlayer() {
        int[] selection = selection();
        if (selection == null) return;
        if (JOptionPane.showConfirmDialog(this,
                "Save and disconnect the selected player?\n\nUse this for stuck characters.",
                "Confirm Disconnect",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION) {
            actions.disconnectPlayer(selection[0], selection[1]);
        }
    }

    private void requestDetails() {
        withSelection(actions::loadDetails);
    }

    private void withSelection(SelectedAction action) {
        int[] selection = selection();
        if (selection != null) {
            action.perform(selection[0], selection[1]);
        }
    }

    private int[] selection() {
        int actorId = actorId();
        int targetId = targetId();
        if (actorId < 0 || targetId < 0) {
            JOptionPane.showMessageDialog(this,
                    "Select an online acting staff member and a target player.",
                    "Selection Required",
                    JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return new int[]{actorId, targetId};
    }

    private int actorId() {
        ConsolePlayerSummary actor = selectedActor();
        return actor == null ? -1 : actor.characterId();
    }

    private ConsolePlayerSummary selectedActor() {
        return (ConsolePlayerSummary) actorBox.getSelectedItem();
    }

    private int targetId() {
        ConsolePlayerSummary target = selectedTarget();
        return target == null ? -1 : target.characterId();
    }

    private ConsolePlayerSummary selectedTarget() {
        int viewRow = playerTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = playerTable.convertRowIndexToModel(viewRow);
        return playerTableModel.playerAt(modelRow);
    }

    private void selectActor(int characterId) {
        for (int index = 0; index < actorModel.getSize(); index++) {
            if (actorModel.getElementAt(index).characterId() == characterId) {
                actorBox.setSelectedIndex(index);
                return;
            }
        }
        if (actorModel.getSize() > 0) {
            actorBox.setSelectedIndex(0);
        }
    }

    private void selectTarget(int characterId) {
        for (int modelRow = 0; modelRow < playerTableModel.getRowCount(); modelRow++) {
            if (playerTableModel.playerAt(modelRow).characterId() == characterId) {
                int viewRow = playerTable.convertRowIndexToView(modelRow);
                if (viewRow >= 0) {
                    playerTable.setRowSelectionInterval(viewRow, viewRow);
                }
                return;
            }
        }
        playerTable.clearSelection();
        clearDetails();
    }

    private void clearDetails() {
        detailValues.values().forEach(label -> label.setText("N/A"));
    }

    private void setDetail(String name, String value) {
        detailValues.get(name).setText(value);
    }

    private static JLabel mutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(ConsoleTheme.MUTED_TEXT);
        return label;
    }

    private static GridBagConstraints detailConstraints(int column, int row) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = row;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(5, 8, 5, 8);
        return constraints;
    }

    private static String formatNumber(long value) {
        return String.format(Locale.US, "%,d", value);
    }

    private enum SearchScope {
        ALL_FIELDS("All fields"),
        NAME("Name", 0),
        LEVEL("Level", 1),
        JOB("Job", 2),
        CHANNEL("Channel", 3),
        MAP("Map", 4);

        private final String label;
        private final int[] columns;

        SearchScope(String label, int... columns) {
            this.label = label;
            this.columns = columns;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private enum PlayerAction {
        VIEW_INFO("View Player Info"),
        VIEW_INVENTORY("Inspect Inventory"),
        SEND_MESSAGE("Send Message"),
        WARP_STAFF_TO_PLAYER("Warp GM To Player"),
        WARP_PLAYER_TO_STAFF("Warp Player To GM"),
        WARP_PLAYER_TO_MAP("Warp Player To Map"),
        HEAL("Heal"),
        SAVE("Save Player"),
        DISCONNECT("DC Stuck Character");

        private final String label;

        PlayerAction(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public interface Actions {
        void refresh();

        void loadDetails(int actorId, int targetId);

        void sendMessage(int actorId, int targetId, String message);

        void warpStaffToPlayer(int actorId, int targetId);

        void warpPlayerToStaff(int actorId, int targetId);

        void warpPlayerToMap(int actorId, int targetId, int mapId);

        void healPlayer(int actorId, int targetId);

        void savePlayer(int actorId, int targetId);

        void viewInventory(int actorId, int targetId);

        void disconnectPlayer(int actorId, int targetId);

        default void actingStaffChanged(ConsolePlayerSummary actor) {
        }

        default void playerSelected(ConsolePlayerSummary actor, ConsolePlayerSummary target) {
        }
    }

    @FunctionalInterface
    private interface SelectedAction {
        void perform(int actorId, int targetId);
    }

    private static final class PlayerTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Character", "Level", "Job", "Channel", "Map"};
        private List<ConsolePlayerSummary> players = List.of();

        void setPlayers(List<ConsolePlayerSummary> players) {
            this.players = List.copyOf(players);
            fireTableDataChanged();
        }

        ConsolePlayerSummary playerAt(int row) {
            return players.get(row);
        }

        @Override
        public int getRowCount() {
            return players.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            ConsolePlayerSummary player = players.get(row);
            return switch (column) {
                case 0 -> player.name();
                case 1 -> player.level();
                case 2 -> player.jobName() + " (" + player.jobId() + ")";
                case 3 -> player.channel();
                case 4 -> player.mapId() + " — " + player.mapName();
                default -> "";
            };
        }
    }

    private static final class InventoryTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "Inventory", "Slot", "Item ID", "Name", "Quantity", "Owner", "Expiration"
        };
        private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter
                .ofPattern("yyyy-MM-dd HH:mm:ss")
                .withZone(ZoneId.systemDefault());
        private final List<ConsoleInventoryItem> items;

        private InventoryTableModel(List<ConsoleInventoryItem> items) {
            this.items = List.copyOf(items);
        }

        @Override
        public int getRowCount() {
            return items.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            ConsoleInventoryItem item = items.get(row);
            return switch (column) {
                case 0 -> item.inventoryType();
                case 1 -> item.slot();
                case 2 -> item.itemId();
                case 3 -> item.itemName();
                case 4 -> item.quantity();
                case 5 -> item.owner();
                case 6 -> item.expiration() <= 0 || item.expiration() == Long.MAX_VALUE
                        ? "Never"
                        : DATE_FORMAT.format(Instant.ofEpochMilli(item.expiration()));
                default -> "";
            };
        }
    }

    private static final class InventoryDialog extends JDialog {
        private static final List<InventoryType> DISPLAYED_TYPES = List.of(
                InventoryType.EQUIPPED,
                InventoryType.EQUIP,
                InventoryType.USE,
                InventoryType.SETUP,
                InventoryType.ETC,
                InventoryType.CASH);

        private final JLabel summary = new JLabel(" ");
        private final JTabbedPane inventoryTabs = new JTabbedPane();
        private final JTextField search = new JTextField(24);
        private final java.util.List<TableRowSorter<InventoryTableModel>> sorters = new java.util.ArrayList<>();
        private Runnable refreshAction = () -> {};

        private InventoryDialog(Frame owner) {
            super(owner, "Player Inventory", false);
            setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            setSize(1080, 620);
            setLocationRelativeTo(owner);
            setLayout(new BorderLayout(8, 8));
            getContentPane().setBackground(ConsoleTheme.BACKGROUND);

            JPanel header = new JPanel(new BorderLayout(12, 8));
            header.setOpaque(false);
            header.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));
            summary.setForeground(ConsoleTheme.TEXT);
            summary.setFont(summary.getFont().deriveFont(Font.BOLD));
            header.add(summary, BorderLayout.WEST);
            JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            searchPanel.setOpaque(false);
            searchPanel.add(mutedLabel("Search inventory"));
            ConsoleTheme.styleInput(search);
            search.setToolTipText("Search item ID, item name, or owner in every inventory tab");
            searchPanel.add(search);
            header.add(searchPanel, BorderLayout.EAST);
            add(header, BorderLayout.NORTH);
            ConsoleTheme.styleTabs(inventoryTabs);
            add(inventoryTabs, BorderLayout.CENTER);

            JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            controls.setBackground(ConsoleTheme.PANEL);
            JButton refresh = new JButton("Refresh Inventory");
            ConsoleTheme.styleButton(refresh, true);
            refresh.addActionListener(event -> refreshAction.run());
            controls.add(refresh);
            add(controls, BorderLayout.SOUTH);

            search.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent event) {
                    filterInventory();
                }

                @Override
                public void removeUpdate(DocumentEvent event) {
                    filterInventory();
                }

                @Override
                public void changedUpdate(DocumentEvent event) {
                    filterInventory();
                }
            });
        }

        private void updateInventory(
                String playerName,
                List<ConsoleInventoryItem> items,
                Runnable refreshAction
        ) {
            this.refreshAction = refreshAction;
            setTitle(playerName + " — Inventory");
            summary.setText(playerName + " — " + items.size() + " inventory entries");
            inventoryTabs.removeAll();
            sorters.clear();

            for (InventoryType type : DISPLAYED_TYPES) {
                List<ConsoleInventoryItem> typeItems = items.stream()
                        .filter(item -> item.inventoryType() == type)
                        .toList();
                JTable table = new JTable(new InventoryTableModel(typeItems));
                ConsoleTheme.styleTable(table);
                @SuppressWarnings("unchecked")
                InventoryTableModel model = (InventoryTableModel) table.getModel();
                TableRowSorter<InventoryTableModel> sorter = new TableRowSorter<>(model);
                table.setRowSorter(sorter);
                sorters.add(sorter);
                table.setFillsViewportHeight(true);
                inventoryTabs.addTab(type.name() + " (" + typeItems.size() + ")", new JScrollPane(table));
            }
            filterInventory();
        }

        private void filterInventory() {
            String query = search.getText().trim();
            RowFilter<InventoryTableModel, Integer> filter = query.isEmpty()
                    ? null
                    : RowFilter.regexFilter("(?i)" + Pattern.quote(query), 2, 3, 5);
            sorters.forEach(sorter -> sorter.setRowFilter(filter));
        }
    }
}

package server.console.panels;

import server.console.ConsoleTheme;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsolePlayerSummary;
import server.console.service.ConsoleMapService.MapAction;
import server.console.service.ConsoleStaticDataService.MapReference;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.regex.Pattern;

/** Searchable in-memory map catalog with permission-controlled live map actions. */
public final class MapsPanel extends JPanel {
    private final Actions actions;
    private final JComboBox<ConsolePlayerSummary> actor = new JComboBox<>();
    private final JComboBox<Integer> world = new JComboBox<>(new Integer[]{0});
    private final JComboBox<Integer> channel = new JComboBox<>();
    private final JTextField search = new JTextField(28);
    private final JTextField typedMap = new JTextField(10);
    private final DefaultTableModel model = PanelSupport.model("Map ID", "Map Key", "Display Name");
    private final JTable table = PanelSupport.table(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final JLabel actingStaffLocation = new JLabel("Acting GM: select an online staff character");
    private final JLabel catalogStatus = new JLabel("Map catalog is loading once in the background…");
    private final JLabel status = PanelSupport.status();
    private boolean updatingActors;

    public MapsPanel() {
        this(Actions.NO_OP);
    }

    public MapsPanel(Actions actions) {
        super(new BorderLayout());
        this.actions = actions;

        JPanel root = PanelSupport.root("Maps",
                "Search the startup-cached map catalog by ID, key, or name. Ctrl+C copies selected map data.");
        JPanel workspace = new JPanel(new BorderLayout(0, 9));
        workspace.setOpaque(false);
        workspace.add(createControls(), BorderLayout.NORTH);
        workspace.add(PanelSupport.scroll(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        catalogStatus.setForeground(ConsoleTheme.MUTED_TEXT);
        footer.add(catalogStatus, BorderLayout.WEST);
        footer.add(status, BorderLayout.EAST);
        workspace.add(footer, BorderLayout.SOUTH);
        root.add(workspace, BorderLayout.CENTER);
        add(root, BorderLayout.CENTER);

        configureTable();
        actor.addActionListener(event -> updateActingStaffLocation());
    }

    private JPanel createControls() {
        JPanel stack = new JPanel(new BorderLayout(0, 5));
        stack.setBackground(ConsoleTheme.PANEL);
        stack.setBorder(ConsoleTheme.titledBorder("Controls"));

        JPanel selectors = new JPanel(new GridBagLayout());
        selectors.setOpaque(false);
        ConsoleTheme.styleCombo(actor);
        ConsoleTheme.styleCombo(world);
        ConsoleTheme.styleCombo(channel);
        ConsoleTheme.styleInput(search);
        ConsoleTheme.styleInput(typedMap);
        search.setToolTipText("Filter the cached list by map ID, WZ key, or display name");
        typedMap.setToolTipText("Exact map ID used by map actions");
        actor.setPrototypeDisplayValue(new ConsolePlayerSummary(
                0, "LongStaffName", 0, 0, "", 0, 1, 0, "", 6));

        selectors.add(new JLabel("Acting staff"), selectorConstraints(0, 0));
        GridBagConstraints constraints = selectorConstraints(1, 0);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 0.35;
        selectors.add(actor, constraints);
        selectors.add(new JLabel("Search"), selectorConstraints(2, 0));
        constraints = selectorConstraints(3, 0);
        constraints.gridwidth = 3;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        selectors.add(search, constraints);

        selectors.add(new JLabel("Map ID"), selectorConstraints(0, 1));
        constraints = selectorConstraints(1, 1);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        selectors.add(typedMap, constraints);
        selectors.add(new JLabel("World"), selectorConstraints(2, 1));
        selectors.add(world, selectorConstraints(3, 1));
        selectors.add(new JLabel("Channel"), selectorConstraints(4, 1));
        selectors.add(channel, selectorConstraints(5, 1));

        JPanel operations = new JPanel(new BorderLayout(0, 3));
        operations.setOpaque(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.setOpaque(false);
        for (MapAction action : MapAction.values()) {
            var button = action == MapAction.WARP_STAFF
                    ? PanelSupport.button(action.toString(), true)
                    : action == MapAction.CLEAR_DROPS
                    ? PanelSupport.button(action.toString(), false)
                    : PanelSupport.destructiveButton(action.toString());
            button.addActionListener(event -> execute(action));
            buttons.add(button);
        }
        var refreshStaff = PanelSupport.button("Refresh Staff Status", false);
        refreshStaff.addActionListener(event -> actions.refreshPlayers());
        buttons.add(refreshStaff);
        operations.add(buttons, BorderLayout.CENTER);
        actingStaffLocation.setForeground(ConsoleTheme.FORGE_AMBER);
        operations.add(actingStaffLocation, BorderLayout.SOUTH);

        stack.add(selectors, BorderLayout.NORTH);
        stack.add(operations, BorderLayout.SOUTH);
        return stack;
    }

    private static GridBagConstraints selectorConstraints(int x, int y) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = x;
        constraints.gridy = y;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(4, 5, 4, 5);
        return constraints;
    }

    private void configureTable() {
        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setRowSelectionAllowed(true);
        table.setCellSelectionEnabled(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.getColumnModel().getColumn(0).setPreferredWidth(105);
        table.getColumnModel().getColumn(0).setMaxWidth(135);
        table.getColumnModel().getColumn(1).setPreferredWidth(360);
        table.getColumnModel().getColumn(2).setPreferredWidth(480);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) selectMap();
        });
        search.getDocument().addDocumentListener(PanelModels.document(this::filterMaps));
    }

    private void selectMap() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return;
        int modelRow = table.convertRowIndexToModel(viewRow);
        typedMap.setText(String.valueOf(model.getValueAt(modelRow, 0)));
    }

    private void filterMaps() {
        String query = search.getText().trim();
        sorter.setRowFilter(query.isEmpty()
                ? null
                : RowFilter.regexFilter("(?i)" + Pattern.quote(query), 0, 1, 2));
        catalogStatus.setText(table.getRowCount() + " shown of " + model.getRowCount()
                + " cached maps. Select cells or rows and press Ctrl+C to copy.");
    }

    private void execute(MapAction action) {
        if (!(actor.getSelectedItem() instanceof ConsolePlayerSummary staff)) {
            showResult(ConsoleActionResult.failure("Select an online staff member."));
            return;
        }
        try {
            Integer selectedWorld = (Integer) world.getSelectedItem();
            Integer selectedChannel = (Integer) channel.getSelectedItem();
            if (selectedWorld == null || selectedChannel == null) {
                throw new IllegalArgumentException("No live channel selected");
            }
            actions.execute(staff.characterId(), selectedWorld, selectedChannel,
                    Integer.parseInt(typedMap.getText().trim()), action);
        } catch (RuntimeException exception) {
            showResult(ConsoleActionResult.failure(
                    "Select a live channel and enter a valid numeric map ID."));
        }
    }

    public void updatePlayers(List<ConsolePlayerSummary> players) {
        updatingActors = true;
        try {
            PanelModels.replaceStaff(actor, players);
        } finally {
            updatingActors = false;
        }
        updateActingStaffLocation();
    }

    public void updateReferenceData(List<MapReference> maps, List<Integer> channelIds) {
        if (model.getRowCount() == 0) {
            maps.forEach(map -> model.addRow(new Object[]{
                    map.mapId(), map.keyName(), map.displayName()}));
        }

        Integer selectedChannel = (Integer) channel.getSelectedItem();
        channel.removeAllItems();
        channelIds.forEach(channel::addItem);
        if (selectedChannel != null) channel.setSelectedItem(selectedChannel);
        if (channel.getSelectedItem() == null && channel.getItemCount() > 0) {
            channel.setSelectedIndex(0);
        }
        filterMaps();
    }

    private void updateActingStaffLocation() {
        if (updatingActors) return;
        if (!(actor.getSelectedItem() instanceof ConsolePlayerSummary staff)) {
            actingStaffLocation.setText("Acting GM: select an online staff character");
            return;
        }
        world.setSelectedItem(staff.world());
        channel.setSelectedItem(staff.channel());
        actingStaffLocation.setText("Acting GM: Channel " + staff.channel() + "  |  Map "
                + staff.mapId() + " — " + staff.mapName());
    }

    public void showResult(ConsoleActionResult result) {
        status.setText(result.message());
        status.setForeground(result.success() ? ConsoleTheme.GOOD : ConsoleTheme.WARNING);
    }

    public interface Actions {
        Actions NO_OP = new Actions() {};

        default void execute(int actorId, int world, int channel, int mapId, MapAction action) {}

        default void refreshPlayers() {}
    }
}

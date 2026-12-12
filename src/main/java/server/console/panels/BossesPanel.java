package server.console.panels;

import server.console.ConsoleTheme;
import server.console.service.ConsoleBossService.BossChannelStatus;
import server.console.service.ConsoleBossService.FmBossRoomStatus;

import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JButton;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.util.List;

/** Live view over authoritative permanent-boss controllers and independent FM rooms. */
public final class BossesPanel extends JPanel {
    private final Actions actions;
    private final DefaultTableModel permanentModel = PanelSupport.model("Boss", "Map ID", "World", "Channel", "Status");
    private final DefaultTableModel fmModel = PanelSupport.model("FM Room", "World", "Channel", "Status");
    public BossesPanel() { this(Actions.NO_OP); }
    public BossesPanel(Actions actions) {
        super(new BorderLayout());
        this.actions = actions;
        JPanel root = PanelSupport.root("Bosses", "Live boss state by encounter and channel; countdowns come from the server controller.");
        var permanent = PanelSupport.table(permanentModel); var fm = PanelSupport.table(fmModel);
        permanent.setDefaultRenderer(Object.class, new StatusRenderer(4));
        fm.setDefaultRenderer(Object.class, new StatusRenderer(3));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, PanelSupport.scroll(permanent), PanelSupport.scroll(fm));
        split.setResizeWeight(.68); split.setBorder(ConsoleTheme.titledBorder("Permanent Bosses (top) / FM18–22 (bottom)"));
        ConsoleTheme.styleSplitPane(split); root.add(split, BorderLayout.CENTER);
        JButton refresh = PanelSupport.button("Refresh Boss Status", true);
        refresh.addActionListener(event -> this.actions.refresh());
        JPanel controls = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));
        controls.setOpaque(false); controls.add(refresh); root.add(controls, BorderLayout.SOUTH); add(root);
    }
    public void updateStatuses(List<BossChannelStatus> bosses, List<FmBossRoomStatus> rooms) {
        permanentModel.setRowCount(0); bosses.forEach(b -> permanentModel.addRow(new Object[]{b.bossName(), b.mapId(), b.world(), b.channel(), b.status()}));
        fmModel.setRowCount(0); rooms.forEach(r -> fmModel.addRow(new Object[]{r.mapId(), r.world(), r.channel(), r.status()}));
    }
    private static final class StatusRenderer extends DefaultTableCellRenderer {
        private final int statusColumn; private StatusRenderer(int statusColumn) { this.statusColumn = statusColumn; }
        @Override public Component getTableCellRendererComponent(javax.swing.JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            if (!selected && column == statusColumn) {
                String text = String.valueOf(value).toLowerCase();
                component.setForeground(text.contains("alive") || text.contains("available") ? ConsoleTheme.GOOD
                        : text.contains("spawning") ? ConsoleTheme.WARNING : ConsoleTheme.BAD);
            } else if (!selected) component.setForeground(ConsoleTheme.TEXT);
            return component;
        }
    }
    public interface Actions { Actions NO_OP = new Actions() {}; default void refresh() {} }
}

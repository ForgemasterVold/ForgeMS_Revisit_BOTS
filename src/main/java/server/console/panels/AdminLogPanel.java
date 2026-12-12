package server.console.panels;

import server.console.ConsoleAuditService.AuditEntry;
import server.console.ConsoleTheme;
import server.console.model.ConsolePlayerSummary;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Database-backed administrative action history. */
public final class AdminLogPanel extends JPanel {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private final Actions actions; private final JComboBox<ConsolePlayerSummary> actor = new JComboBox<>();
    private final JTextField search = new JTextField(20); private final DefaultTableModel model = PanelSupport.model("Time", "GM", "Level", "Action", "Target", "Details");
    public AdminLogPanel() { this(Actions.NO_OP); }
    public AdminLogPanel(Actions actions) {
        super(new BorderLayout()); this.actions = actions; JPanel root = PanelSupport.root("Admin Log", "Durable audit trail for significant console operations.");
        JPanel controls=PanelSupport.controls(); ConsoleTheme.styleCombo(actor); ConsoleTheme.styleInput(search); controls.add(new JLabel("Viewing as")); controls.add(actor); controls.add(new JLabel("Search")); controls.add(search);
        var refresh=PanelSupport.button("Refresh",true); refresh.addActionListener(e -> { if(actor.getSelectedItem() instanceof ConsolePlayerSummary p) actions.refresh(p.characterId()); }); controls.add(refresh); root.add(controls,BorderLayout.NORTH);
        var table=PanelSupport.table(model); TableRowSorter<DefaultTableModel> sorter=new TableRowSorter<>(model); table.setRowSorter(sorter); search.getDocument().addDocumentListener(PanelModels.document(() -> sorter.setRowFilter(RowFilter.regexFilter("(?i)"+java.util.regex.Pattern.quote(search.getText())))));
        root.add(PanelSupport.scroll(table),BorderLayout.CENTER); add(root);
    }
    public void updatePlayers(List<ConsolePlayerSummary> players){PanelModels.replaceStaff(actor,players);} public int selectedActorId(){return actor.getSelectedItem() instanceof ConsolePlayerSummary p?p.characterId():0;}
    public void updateEntries(List<AuditEntry> entries){model.setRowCount(0); entries.forEach(e->model.addRow(new Object[]{TIME.format(e.timestamp()),e.actorName(),"GM"+e.actorGmLevel(),e.actionType(),e.targetName(),e.details()}));}
    public interface Actions{Actions NO_OP=new Actions(){};default void refresh(int actorId){}}
}

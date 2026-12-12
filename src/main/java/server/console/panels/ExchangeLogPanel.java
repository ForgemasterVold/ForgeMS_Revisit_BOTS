package server.console.panels;

import database.exchange.ExchangeLogDao.ExchangeItemRow;
import database.exchange.ExchangeLogDao.ExchangeRow;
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
import java.util.regex.Pattern;

/** Durable belt, MSI, and completed direct player-trade ledger. */
public final class ExchangeLogPanel extends JPanel {
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private final Actions actions;private final JComboBox<ConsolePlayerSummary> actor=new JComboBox<>();private final JComboBox<String> type=new JComboBox<>(new String[]{"ALL","BELT","MSI","PLAYER_TRADE"});private final JTextField search=new JTextField(18);
    private final DefaultTableModel model=PanelSupport.model("Time","Type","Player A","Player B","A Mesos","B Mesos","Items","Summary"); private final TableRowSorter<DefaultTableModel> sorter=new TableRowSorter<>(model);
    public ExchangeLogPanel(){this(Actions.NO_OP);} public ExchangeLogPanel(Actions actions){super(new BorderLayout());this.actions=actions;JPanel root=PanelSupport.root("Exchange Log","Database-backed belt exchanges, MSI changes, and every completed direct player trade.");JPanel controls=PanelSupport.controls();ConsoleTheme.styleCombo(actor);ConsoleTheme.styleCombo(type);ConsoleTheme.styleInput(search);controls.add(new JLabel("Viewing as"));controls.add(actor);controls.add(new JLabel("Type"));controls.add(type);controls.add(new JLabel("Player / item search"));controls.add(search);var refresh=PanelSupport.button("Refresh",true);refresh.addActionListener(e->{if(actor.getSelectedItem() instanceof ConsolePlayerSummary p)actions.refresh(p.characterId());});controls.add(refresh);root.add(controls,BorderLayout.NORTH);var table=PanelSupport.table(model);table.setRowSorter(sorter);type.addActionListener(e->filter());search.getDocument().addDocumentListener(PanelModels.document(this::filter));root.add(PanelSupport.scroll(table),BorderLayout.CENTER);add(root);}
    private void filter(){String selected=String.valueOf(type.getSelectedItem());String query=search.getText().trim();List<RowFilter<Object,Object>> filters=new java.util.ArrayList<>();if(!"ALL".equals(selected))filters.add(RowFilter.regexFilter("^"+Pattern.quote(selected)+"$",1));if(!query.isBlank())filters.add(RowFilter.regexFilter("(?i)"+Pattern.quote(query)));sorter.setRowFilter(filters.isEmpty()?null:RowFilter.andFilter(filters));}
    public void updatePlayers(List<ConsolePlayerSummary> players){PanelModels.replaceStaff(actor,players);}public int selectedActorId(){return actor.getSelectedItem() instanceof ConsolePlayerSummary p?p.characterId():0;}
    public void updateEntries(List<ExchangeRow> rows){model.setRowCount(0);rows.forEach(r->model.addRow(new Object[]{TIME.format(r.timestamp()),r.type(),r.actorAName(),r.actorBName(),r.actorAMesos(),r.actorBMesos(),items(r.items()),r.summary()}));}
    private static String items(List<ExchangeItemRow> items){return items.stream().map(i->i.direction()+": "+i.itemName()+" ("+i.itemId()+") x"+i.quantity()).collect(java.util.stream.Collectors.joining("; "));}
    public interface Actions{Actions NO_OP=new Actions(){};default void refresh(int actorId){}}
}

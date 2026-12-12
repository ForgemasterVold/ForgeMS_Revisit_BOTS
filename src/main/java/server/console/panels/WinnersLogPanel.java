package server.console.panels;

import server.console.ConsoleTheme;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsolePlayerSummary;
import server.console.service.EventWinnerService.EventWinnerRecord;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

/** Database-backed official event host, winner, and reward history. */
public final class WinnersLogPanel extends JPanel {
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private final Actions actions; private final JComboBox<ConsolePlayerSummary> actor=new JComboBox<>(); private final JTextField eventType=new JTextField(12);
    private final JTextArea winners=new JTextArea(2,18); private final JTextArea rewards=new JTextArea(2,18); private final JLabel status=PanelSupport.status();
    private final DefaultTableModel model=PanelSupport.model("Time","Hosting GM","Event Type","Winner(s)","Reward(s)");
    public WinnersLogPanel(){this(Actions.NO_OP);} public WinnersLogPanel(Actions actions){super(new BorderLayout());this.actions=actions; JPanel root=PanelSupport.root("Winners Log","Record official event results with multiple winners and rewards under one event.");
        JPanel controls=PanelSupport.controls();ConsoleTheme.styleCombo(actor);ConsoleTheme.styleInput(eventType);winners.setLineWrap(true);rewards.setLineWrap(true); controls.add(new JLabel("Hosting GM"));controls.add(actor);controls.add(new JLabel("Event Type"));controls.add(eventType);controls.add(new JLabel("Winners (comma/new line)"));controls.add(winners);controls.add(new JLabel("Rewards"));controls.add(rewards);var record=PanelSupport.button("Record Winners",true);record.addActionListener(e->record());controls.add(record);root.add(controls,BorderLayout.NORTH);
        JPanel body=new JPanel(new BorderLayout(0,7));body.setOpaque(false);body.add(PanelSupport.scroll(PanelSupport.table(model)),BorderLayout.CENTER);body.add(status,BorderLayout.SOUTH);root.add(body,BorderLayout.CENTER);add(root);}
    private void record(){if(!(actor.getSelectedItem() instanceof ConsolePlayerSummary p)){showResult(ConsoleActionResult.failure("Select an online staff member."));return;}actions.record(p.characterId(),eventType.getText().trim(),split(winners.getText()),split(rewards.getText()));}
    private static List<String> split(String text){return Arrays.stream(text.split("[,\\r\\n]+" )).map(String::trim).filter(s->!s.isBlank()).toList();}
    public void updatePlayers(List<ConsolePlayerSummary> players){PanelModels.replaceStaff(actor,players);}public void updateEntries(List<EventWinnerRecord> records){model.setRowCount(0);records.forEach(r->model.addRow(new Object[]{TIME.format(r.timestamp()),r.hostingGmName(),r.eventType(),String.join(", ",r.winners()),String.join(", ",r.rewards())}));}
    public void showResult(ConsoleActionResult result){status.setText(result.message());status.setForeground(result.success()?ConsoleTheme.GOOD:ConsoleTheme.WARNING);}
    public interface Actions{Actions NO_OP=new Actions(){};default void record(int actorId,String eventType,List<String>winners,List<String>rewards){}}
}

package server.console.panels;

import server.console.ConsoleAuditService;
import server.console.ConsoleTheme;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsolePlayerSummary;
import server.console.service.ConsoleModerationService.ModerationAction;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.util.List;

/** Explicit online moderation workstation with centralized permission enforcement and audit. */
public final class ModerationPanel extends JPanel {
    private final Actions actions;private final JComboBox<ConsolePlayerSummary> actor=new JComboBox<>();private final JComboBox<ConsolePlayerSummary> target=new JComboBox<>();private final JComboBox<ModerationAction> action=new JComboBox<>(ModerationAction.values());private final JTextField reason=new JTextField(22);private final JSpinner minutes=new JSpinner(new SpinnerNumberModel(5,1,10_080,1));private final JLabel status=PanelSupport.status();
    private final ActionHistoryPanel actionHistory = new ActionHistoryPanel(
            "Moderation Action History",
            "Warnings, jail actions, disconnects, bans, notes, and chat-observation activity.",
            "No recorded moderation activity is available.");
    private boolean updatingPlayers;
    public ModerationPanel() {
        this(Actions.NO_OP);
    }

    public ModerationPanel(Actions actions) {
        super(new BorderLayout());
        this.actions = actions;
        JPanel root = PanelSupport.root("Moderation",
                "Warn, jail, release, disconnect, or ban an online player. Every successful action is audited.");
        JPanel controls = new JPanel(new BorderLayout(0, 4));
        controls.setBackground(ConsoleTheme.PANEL);
        controls.setBorder(ConsoleTheme.titledBorder("Controls"));
        ConsoleTheme.styleCombo(actor);
        ConsoleTheme.styleCombo(target);
        ConsoleTheme.styleCombo(action);
        ConsoleTheme.styleInput(reason);

        JPanel selection = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 4));
        selection.setOpaque(false);
        selection.add(new JLabel("Acting staff"));
        selection.add(actor);
        selection.add(new JLabel("Target"));
        selection.add(target);
        selection.add(new JLabel("Action"));
        selection.add(action);

        JPanel parameters = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 4));
        parameters.setOpaque(false);
        parameters.add(new JLabel("Reason"));
        parameters.add(reason);
        parameters.add(new JLabel("Jail minutes"));
        parameters.add(minutes);
        var run = PanelSupport.destructiveButton("Execute Moderation Action");
        run.addActionListener(event -> execute());
        parameters.add(run);

        controls.add(selection, BorderLayout.NORTH);
        controls.add(parameters, BorderLayout.SOUTH);
        root.add(controls, BorderLayout.NORTH);
        root.add(actionHistory, BorderLayout.CENTER);
        root.add(status, BorderLayout.SOUTH);
        add(root);
        actor.addActionListener(event -> notifySelection());
        target.addActionListener(event -> notifySelection());
    }
    private void execute(){if(!(actor.getSelectedItem() instanceof ConsolePlayerSummary staff)||!(target.getSelectedItem() instanceof ConsolePlayerSummary player)){showResult(ConsoleActionResult.failure("Select acting staff and an online target."));return;}ModerationAction selected=(ModerationAction)action.getSelectedItem();int confirm=JOptionPane.showConfirmDialog(this,"Confirm "+selected+" for "+player.name()+"?","ForgeMS Moderation",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE);if(confirm==JOptionPane.YES_OPTION)actions.execute(staff.characterId(),player.characterId(),selected,reason.getText().trim(),(Integer)minutes.getValue());}
    public void updatePlayers(List<ConsolePlayerSummary> players){updatingPlayers=true;try{int selected=selectedTargetId();PanelModels.replaceStaff(actor,players);target.removeAllItems();players.forEach(target::addItem);if(selected!=-1)for(int i=0;i<target.getItemCount();i++)if(target.getItemAt(i).characterId()==selected)target.setSelectedIndex(i);}finally{updatingPlayers=false;}notifySelection();}
    public void updateActionHistory(List<ConsoleAuditService.AuditEntry> entries){actionHistory.updateEntries(entries);}
    public int selectedActorId(){return actor.getSelectedItem() instanceof ConsolePlayerSummary p?p.characterId():-1;}
    public int selectedTargetId(){return target.getSelectedItem() instanceof ConsolePlayerSummary p?p.characterId():-1;}
    private void notifySelection(){if(!updatingPlayers)actions.selectionChanged(selectedActorId(),selectedTargetId());}
    public void showResult(ConsoleActionResult result){status.setText(result.message());status.setForeground(result.success()?ConsoleTheme.GOOD:ConsoleTheme.WARNING);}
    public interface Actions{Actions NO_OP=new Actions(){};default void execute(int actorId,int targetId,ModerationAction action,String reason,int jailMinutes){}default void selectionChanged(int actorId,int targetId){}}
}

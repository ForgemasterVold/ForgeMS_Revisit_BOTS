package server.console.panels;

import client.inventory.InventoryType;
import server.console.ConsoleTheme;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleInventoryItem;
import server.console.model.ConsoleInventorySnapshot;
import server.console.model.ConsolePlayerSummary;
import server.console.service.ItemForgeService.ForgeRequest;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import server.console.service.ItemForgeService;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/** Inventory-backed GM batch-scroll workstation. */
public final class ItemForgePanel extends JPanel {
    private final Actions actions;
    private final JComboBox<ConsolePlayerSummary> actor = new JComboBox<>();
    private final JComboBox<ItemChoice> equipment = new JComboBox<>();
    private final JComboBox<ItemChoice> scroll = new JComboBox<>();
    private final JSpinner attempts = new JSpinner(new SpinnerNumberModel(7, 1, ItemForgeService.MAX_SCROLL_APPLICATIONS, 1));
    private final JLabel status = PanelSupport.status();

    public ItemForgePanel() { this(Actions.NO_OP); }
    public ItemForgePanel(Actions actions) {
        super(new BorderLayout()); this.actions = actions;
        JPanel root = PanelSupport.root("GM Scroller", "Scroll equipment from the acting GM's live inventory using real scroll quantities.");
        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(ConsoleTheme.PANEL); form.setBorder(ConsoleTheme.titledBorder("ITEM FORGE"));
        ConsoleTheme.styleCombo(actor); ConsoleTheme.styleCombo(equipment); ConsoleTheme.styleCombo(scroll);
        actor.addActionListener(e -> load());
        int row=0; addRow(form,row++,"GM",actor); addRow(form,row++,"Item",equipment); addRow(form,row++,"Place GM Scrolls",attempts); addRow(form,row++,"Scroll Type",scroll);
        var refresh=PanelSupport.button("Refresh Inventory",false);refresh.addActionListener(e->load());
        var apply=PanelSupport.button("SCROLL ITEM",true);apply.addActionListener(e->forge());
        GridBagConstraints buttons=new GridBagConstraints();buttons.gridx=1;buttons.gridy=row;buttons.anchor=GridBagConstraints.WEST;buttons.insets=new Insets(14,5,6,5);JPanel buttonPanel=new JPanel();buttonPanel.setOpaque(false);buttonPanel.add(refresh);buttonPanel.add(apply);form.add(buttonPanel,buttons);
        root.add(form,BorderLayout.CENTER);root.add(status,BorderLayout.SOUTH);add(root);
    }
    private static void addRow(JPanel panel,int row,String label,java.awt.Component input){GridBagConstraints l=new GridBagConstraints();l.gridx=0;l.gridy=row;l.anchor=GridBagConstraints.EAST;l.insets=new Insets(8,8,8,10);panel.add(new JLabel(label+":"),l);GridBagConstraints i=new GridBagConstraints();i.gridx=1;i.gridy=row;i.weightx=1;i.fill=GridBagConstraints.HORIZONTAL;i.insets=new Insets(8,0,8,10);panel.add(input,i);}
    private void load(){if(actor.getSelectedItem() instanceof ConsolePlayerSummary p)actions.loadInventory(p.characterId());}
    private void forge(){
        if(!(actor.getSelectedItem() instanceof ConsolePlayerSummary p)||!(equipment.getSelectedItem() instanceof ItemChoice equip)||!(scroll.getSelectedItem() instanceof ItemChoice scrollChoice)){showResult(ConsoleActionResult.failure("Select an acting GM, equipment, and scroll."));return;}
        try { attempts.commitEdit(); }
        catch (java.text.ParseException invalid) { showResult(ConsoleActionResult.failure("Enter a scroll count from 1 to 99.")); return; }
        actions.forge(p.characterId(),new ForgeRequest(p.characterId(),InventoryType.EQUIP,equip.slot(),InventoryType.USE,scrollChoice.slot(),(Integer)attempts.getValue()));
    }
    public void updatePlayers(List<ConsolePlayerSummary> players){PanelModels.replaceStaff(actor,players);}
    public void updateInventory(ConsoleInventorySnapshot snapshot){equipment.removeAllItems();scroll.removeAllItems();if(!snapshot.available()){showResult(ConsoleActionResult.failure(snapshot.message()));return;}snapshot.items().forEach(item->{ItemChoice choice=new ItemChoice(item.slot(),item.itemId(),item.itemName(),item.quantity());if(item.inventoryType()==InventoryType.EQUIP)equipment.addItem(choice);else if(item.inventoryType()==InventoryType.USE&&item.itemId()/10_000==204)scroll.addItem(choice);});status.setText("Loaded "+equipment.getItemCount()+" equipment item(s) and "+scroll.getItemCount()+" scroll stack(s) for "+snapshot.playerName()+".");status.setForeground(ConsoleTheme.GOOD);}
    public void showResult(ConsoleActionResult result){status.setText(result.message());status.setForeground(result.success()?ConsoleTheme.GOOD:ConsoleTheme.WARNING);}
    private record ItemChoice(short slot,int itemId,String name,short quantity){@Override public String toString(){return name+" ["+itemId+"] — slot "+slot+" — x"+quantity;}}
    public interface Actions{Actions NO_OP=new Actions(){};default void loadInventory(int actorId){}default void forge(int actorId,ForgeRequest request){}}
}

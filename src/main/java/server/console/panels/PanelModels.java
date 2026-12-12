package server.console.panels;

import server.console.model.ConsolePlayerSummary;

import javax.swing.JComboBox;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.util.List;

final class PanelModels {
    private PanelModels() {}
    static void replaceStaff(JComboBox<ConsolePlayerSummary> combo, List<ConsolePlayerSummary> players) {
        Integer selected=combo.getSelectedItem() instanceof ConsolePlayerSummary p?p.characterId():null;combo.removeAllItems();players.stream().filter(ConsolePlayerSummary::isStaff).forEach(combo::addItem);if(selected!=null)for(int i=0;i<combo.getItemCount();i++)if(combo.getItemAt(i).characterId()==selected)combo.setSelectedIndex(i);
    }
    static DocumentListener document(Runnable runnable){return new DocumentListener(){public void insertUpdate(DocumentEvent e){runnable.run();}public void removeUpdate(DocumentEvent e){runnable.run();}public void changedUpdate(DocumentEvent e){runnable.run();}};}
}

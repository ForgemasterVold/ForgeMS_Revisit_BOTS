package server.console;

import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ConsoleThemeTest {
    @Test
    void themedInteractiveControlsMaintainForegroundContrast() {
        assertDoesNotThrow(() -> SwingUtilities.invokeAndWait(() -> {
            ConsoleTheme.install();

            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Dashboard", new javax.swing.JPanel());
            ConsoleTheme.styleTabs(tabs);
            assertNotEquals(tabs.getForeground(), tabs.getBackground());

            JButton button = new JButton("Action");
            ConsoleTheme.styleButton(button, false);
            assertNotEquals(button.getForeground(), button.getBackground());

            JTextField input = new JTextField();
            ConsoleTheme.styleInput(input);
            assertNotEquals(input.getForeground(), input.getBackground());

            JComboBox<String> combo = new JComboBox<>(new String[]{"One"});
            ConsoleTheme.styleCombo(combo);
            assertNotEquals(combo.getForeground(), combo.getBackground());

            JTable table = new JTable(new Object[][]{{"Player"}}, new Object[]{"Name"});
            ConsoleTheme.styleTable(table);
            assertNotEquals(table.getForeground(), table.getBackground());
            assertNotEquals(table.getTableHeader().getForeground(), table.getTableHeader().getBackground());
        }));
    }
}

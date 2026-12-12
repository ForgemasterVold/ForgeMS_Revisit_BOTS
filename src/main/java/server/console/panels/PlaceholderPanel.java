package server.console.panels;

import server.console.ConsoleTheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Font;

abstract class PlaceholderPanel extends JPanel {
    protected PlaceholderPanel(String title, String responsibility) {
        super(new BorderLayout(12, 12));
        setBackground(ConsoleTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel heading = new JLabel(title);
        heading.setForeground(ConsoleTheme.TEXT);
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 24f));
        add(heading, BorderLayout.NORTH);

        JLabel placeholder = new JLabel(
                "<html><div style='text-align:center'><b>Not Implemented Yet</b><br><br>"
                        + responsibility + "</div></html>",
                SwingConstants.CENTER);
        placeholder.setForeground(ConsoleTheme.MUTED_TEXT);
        add(placeholder, BorderLayout.CENTER);
    }
}

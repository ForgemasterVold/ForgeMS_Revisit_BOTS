package server.console.panels;

import server.console.ConsoleTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;

final class PanelSupport {
    private PanelSupport() {}

    static JPanel root(String title, String subtitle) {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(ConsoleTheme.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JPanel heading = new JPanel(new BorderLayout(0, 3));
        heading.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(ConsoleTheme.UI_FONT.deriveFont(Font.BOLD, 22f));
        titleLabel.setForeground(ConsoleTheme.TEXT);
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setForeground(ConsoleTheme.MUTED_TEXT);
        heading.add(titleLabel, BorderLayout.NORTH);
        heading.add(subtitleLabel, BorderLayout.SOUTH);
        root.add(heading, BorderLayout.NORTH);
        return root;
    }

    static JPanel controls() {
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 8));
        controls.setBackground(ConsoleTheme.PANEL);
        controls.setBorder(ConsoleTheme.titledBorder("Controls"));
        return controls;
    }

    static JButton button(String label, boolean primary) {
        JButton button = new JButton(label);
        ConsoleTheme.styleButton(button, primary);
        return button;
    }

    static JButton destructiveButton(String label) {
        JButton button = new JButton(label);
        ConsoleTheme.styleDestructiveButton(button);
        return button;
    }

    static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        ConsoleTheme.styleTable(table);
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        return table;
    }

    static JScrollPane scroll(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(ConsoleTheme.PANEL);
        return scroll;
    }

    static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    static JLabel status() {
        JLabel status = new JLabel("Ready.");
        status.setForeground(ConsoleTheme.MUTED_TEXT);
        status.setBorder(BorderFactory.createEmptyBorder(3, 4, 0, 4));
        return status;
    }
}

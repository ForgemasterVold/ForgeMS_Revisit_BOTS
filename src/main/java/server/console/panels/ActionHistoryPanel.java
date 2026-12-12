package server.console.panels;

import server.console.ConsoleAuditService;
import server.console.ConsoleTheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Read-only, bounded view over the real ForgeMS console audit ledger. */
final class ActionHistoryPanel extends JPanel {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter
            .ofPattern("EEE MM/dd HH:mm")
            .withZone(ZoneId.systemDefault());
    private static final int MAX_VISIBLE_ENTRIES = 200;

    private final JTextPane output = new JTextPane();
    private final SimpleAttributeSet timestampStyle = style(ConsoleTheme.FORGE_AMBER, Font.BOLD);
    private final SimpleAttributeSet targetStyle = style(ConsoleTheme.FROSTFORGE, Font.BOLD);
    private final SimpleAttributeSet textStyle = style(ConsoleTheme.TEXT, Font.PLAIN);
    private final SimpleAttributeSet warningStyle = style(ConsoleTheme.WARNING, Font.PLAIN);
    private final String emptyMessage;

    ActionHistoryPanel(String title, String subtitle, String emptyMessage) {
        super(new BorderLayout(0, 7));
        this.emptyMessage = emptyMessage;
        setBackground(ConsoleTheme.PANEL);
        setBorder(BorderFactory.createCompoundBorder(
                ConsoleTheme.titledBorder(title),
                BorderFactory.createEmptyBorder(7, 9, 9, 9)));

        JLabel description = new JLabel(subtitle);
        description.setForeground(ConsoleTheme.MUTED_TEXT);
        add(description, BorderLayout.NORTH);

        output.setEditable(false);
        output.setBackground(ConsoleTheme.ACTIVITY_BACKGROUND);
        output.setForeground(ConsoleTheme.TEXT);
        output.setCaretColor(ConsoleTheme.TEXT);
        output.setFont(ConsoleTheme.MONOSPACED_FONT);
        output.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createLineBorder(ConsoleTheme.ACTIVITY_BORDER));
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
        updateEntries(List.of());
    }

    void updateEntries(List<ConsoleAuditService.AuditEntry> entries) {
        output.setText("");
        if (entries == null || entries.isEmpty()) {
            append(emptyMessage + System.lineSeparator(), style(ConsoleTheme.MUTED_TEXT, Font.ITALIC));
            return;
        }

        entries.stream().limit(MAX_VISIBLE_ENTRIES).forEach(this::appendEntry);
        output.setCaretPosition(0);
    }

    String displayedText() {
        return output.getText();
    }

    private void appendEntry(ConsoleAuditService.AuditEntry entry) {
        append("[" + TIME_FORMAT.format(entry.timestamp()) + "] ", timestampStyle);
        if (!entry.targetName().isBlank()) {
            append(entry.targetName() + " ", targetStyle);
        }
        append(humanize(entry.actionType()) + " by " + entry.actorName(),
                isWarning(entry.actionType()) ? warningStyle : textStyle);
        if (!entry.details().isBlank()) {
            append(" — " + entry.details(), textStyle);
        }
        append(System.lineSeparator(), textStyle);
    }

    private void append(String text, SimpleAttributeSet style) {
        StyledDocument document = output.getStyledDocument();
        try {
            document.insertString(document.getLength(), text, style);
        } catch (BadLocationException ignored) {
            // The document is only updated on the Swing event thread.
        }
    }

    private static SimpleAttributeSet style(Color color, int fontStyle) {
        SimpleAttributeSet attributes = new SimpleAttributeSet();
        StyleConstants.setForeground(attributes, color);
        StyleConstants.setFontFamily(attributes, ConsoleTheme.MONOSPACED_FONT.getFamily());
        StyleConstants.setFontSize(attributes, ConsoleTheme.MONOSPACED_FONT.getSize());
        StyleConstants.setBold(attributes, (fontStyle & Font.BOLD) != 0);
        StyleConstants.setItalic(attributes, (fontStyle & Font.ITALIC) != 0);
        return attributes;
    }

    private static String humanize(String actionType) {
        String value = actionType == null ? "ACTION" : actionType;
        value = value.replaceFirst("^CONSOLE_", "").replace('_', ' ').toLowerCase(Locale.ROOT);
        StringBuilder result = new StringBuilder(value.length());
        boolean capitalize = true;
        for (char character : value.toCharArray()) {
            result.append(capitalize ? java.lang.Character.toUpperCase(character) : character);
            capitalize = character == ' ';
        }
        return result.toString();
    }

    private static boolean isWarning(String actionType) {
        String value = actionType == null ? "" : actionType.toUpperCase(Locale.ROOT);
        return value.contains("WARN") || value.contains("JAIL")
                || value.contains("BAN") || value.contains("DISCONNECT");
    }
}

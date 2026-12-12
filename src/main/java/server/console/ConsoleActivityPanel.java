package server.console;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/** Shared collapsible view for the bounded ConsoleActivityService feed. */
public final class ConsoleActivityPanel extends JPanel
        implements ConsoleActivityService.ActivityListener, AutoCloseable {
    private static final int EXPANDED_HEIGHT = 260;
    private static final int COLLAPSED_HEIGHT = 38;

    private final ConsoleActivityService activityService;
    private final JTextPane output = new JTextPane();
    private final JTextPane serverErrors = new JTextPane();
    private final JTextPane antiCheat = new JTextPane();
    private final JTabbedPane views = new JTabbedPane();
    private final JPanel body = new JPanel(new BorderLayout());
    private final JButton collapseButton = new JButton("▼ Console Activity");
    private final JCheckBox autoScroll = new JCheckBox("Auto Scroll", true);
    private final JCheckBox errorsOnly = new JCheckBox("Errors Only", false);
    private final Map<ConsoleActivityService.ActivityLevel, SimpleAttributeSet> styles =
            new EnumMap<>(ConsoleActivityService.ActivityLevel.class);

    private Consumer<Boolean> collapseListener = collapsed -> {};
    private boolean collapsed;

    public ConsoleActivityPanel() {
        this(ConsoleActivityService.getInstance());
    }

    public ConsoleActivityPanel(ConsoleActivityService activityService) {
        super(new BorderLayout());
        this.activityService = activityService;
        setBackground(ConsoleTheme.ACTIVITY_BACKGROUND);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 0, 0, 0, ConsoleTheme.FROSTFORGE),
                BorderFactory.createLineBorder(ConsoleTheme.ACTIVITY_BORDER)));
        setMinimumSize(new Dimension(0, COLLAPSED_HEIGHT));
        setPreferredSize(new Dimension(0, EXPANDED_HEIGHT));

        initializeStyles();
        add(createHeader(), BorderLayout.NORTH);
        createBody();
        add(body, BorderLayout.CENTER);
        activityService.addListener(this);
        renderEntries();
    }

    public void setCollapseListener(Consumer<Boolean> collapseListener) {
        this.collapseListener = collapseListener == null ? collapsed -> {} : collapseListener;
    }

    public boolean isCollapsed() {
        return collapsed;
    }

    public boolean isAutoScrollEnabled() {
        return autoScroll.isSelected();
    }

    public boolean isErrorsOnlyEnabled() {
        return errorsOnly.isSelected();
    }

    public void setCollapsed(boolean collapsed) {
        if (this.collapsed == collapsed) {
            return;
        }
        this.collapsed = collapsed;
        body.setVisible(!collapsed);
        collapseButton.setText((collapsed ? "▶" : "▼") + " Console Activity");
        setPreferredSize(new Dimension(0, collapsed ? COLLAPSED_HEIGHT : EXPANDED_HEIGHT));
        revalidate();
        collapseListener.accept(collapsed);
    }

    public void setErrorsOnly(boolean errorsOnly) {
        this.errorsOnly.setSelected(errorsOnly);
        renderEntries();
    }

    public String displayedText() {
        return output.getText();
    }

    public String displayedServerErrors() {
        return serverErrors.getText();
    }

    public String displayedAntiCheat() {
        return antiCheat.getText();
    }

    public int viewCount() {
        return views.getTabCount();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(ConsoleTheme.ACTIVITY_HEADER);
        header.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 8));

        collapseButton.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        collapseButton.setForeground(ConsoleTheme.FROSTFORGE);
        collapseButton.setBackground(ConsoleTheme.ACTIVITY_HEADER);
        collapseButton.setFont(ConsoleTheme.UI_FONT.deriveFont(java.awt.Font.BOLD));
        collapseButton.setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 10));
        collapseButton.setFocusPainted(false);
        collapseButton.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        collapseButton.addActionListener(event -> toggleCollapsed());
        header.add(collapseButton, BorderLayout.WEST);

        ConsoleTheme.styleCheckBox(errorsOnly);
        errorsOnly.setBackground(ConsoleTheme.ACTIVITY_HEADER);
        errorsOnly.addActionListener(event -> renderEntries());
        header.add(errorsOnly, BorderLayout.EAST);
        return header;
    }

    private void createBody() {
        configureOutput(output);
        configureOutput(serverErrors);
        configureOutput(antiCheat);
        views.addTab("ACTIVITY", createLogScroll(output));
        views.addTab("SERVER ERROR LOG", createLogScroll(serverErrors));
        views.addTab("HAXSHIELD / ANTI-CHEAT", createLogScroll(antiCheat));
        ConsoleTheme.styleTabs(views);
        body.setBackground(ConsoleTheme.ACTIVITY_BACKGROUND);
        body.add(views, BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        controls.setBackground(ConsoleTheme.ACTIVITY_FOOTER);
        JButton clear = new JButton("Clear View");
        ConsoleTheme.styleButton(clear, false);
        clear.addActionListener(event -> activityService.clear());
        controls.add(clear);
        ConsoleTheme.styleCheckBox(autoScroll);
        autoScroll.setBackground(ConsoleTheme.ACTIVITY_FOOTER);
        autoScroll.addActionListener(event -> {
            if (autoScroll.isSelected()) {
                scrollToEnd(output);
                scrollToEnd(serverErrors);
                scrollToEnd(antiCheat);
            }
        });
        controls.add(autoScroll);
        body.add(controls, BorderLayout.SOUTH);
    }

    private void configureOutput(JTextPane pane) {
        pane.setEditable(false);
        pane.setFont(ConsoleTheme.MONOSPACED_FONT);
        pane.setBackground(ConsoleTheme.ACTIVITY_BACKGROUND);
        pane.setForeground(ConsoleTheme.TEXT);
        pane.setCaretColor(ConsoleTheme.TEXT);
        pane.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
    }

    private JScrollPane createLogScroll(JTextPane pane) {
        JScrollPane scrollPane = new JScrollPane(pane);
        scrollPane.setBorder(BorderFactory.createMatteBorder(
                1, 0, 0, 0, ConsoleTheme.ACTIVITY_BORDER));
        scrollPane.getViewport().setBackground(ConsoleTheme.ACTIVITY_BACKGROUND);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        scrollPane.addMouseWheelListener(event -> {
            if (event.getWheelRotation() < 0) {
                autoScroll.setSelected(false);
            }
        });
        return scrollPane;
    }

    private void initializeStyles() {
        styles.put(ConsoleActivityService.ActivityLevel.INFO, style(ConsoleTheme.MUTED_TEXT));
        styles.put(ConsoleActivityService.ActivityLevel.SUCCESS, style(ConsoleTheme.GOOD));
        styles.put(ConsoleActivityService.ActivityLevel.ACTION, style(ConsoleTheme.FORGE_GOLD));
        styles.put(ConsoleActivityService.ActivityLevel.WARN, style(ConsoleTheme.WARNING));
        styles.put(ConsoleActivityService.ActivityLevel.ERROR, style(ConsoleTheme.BAD));
    }

    private static SimpleAttributeSet style(Color color) {
        SimpleAttributeSet attributes = new SimpleAttributeSet();
        StyleConstants.setForeground(attributes, color);
        StyleConstants.setFontFamily(attributes, ConsoleTheme.MONOSPACED_FONT.getFamily());
        StyleConstants.setFontSize(attributes, ConsoleTheme.MONOSPACED_FONT.getSize());
        return attributes;
    }

    private void toggleCollapsed() {
        setCollapsed(!collapsed);
    }

    @Override
    public void onEntry(ConsoleActivityService.ActivityEntry entry, boolean oldestRemoved) {
        SwingUtilities.invokeLater(() -> {
            if (oldestRemoved) {
                renderEntries();
                return;
            }
            if (isVisible(entry)) {
                append(output, entry);
            }
            if (entry.level() == ConsoleActivityService.ActivityLevel.ERROR) {
                append(serverErrors, entry);
            }
            if (isSecurityEntry(entry)) {
                append(antiCheat, entry);
            }
        });
    }

    @Override
    public void onCleared() {
        SwingUtilities.invokeLater(() -> {
            output.setText("");
            serverErrors.setText("");
            antiCheat.setText("");
        });
    }

    private void renderEntries() {
        Runnable render = () -> {
            output.setText("");
            serverErrors.setText("");
            antiCheat.setText("");
            for (ConsoleActivityService.ActivityEntry entry : activityService.entries()) {
                if (isVisible(entry)) {
                    append(output, entry);
                }
                if (entry.level() == ConsoleActivityService.ActivityLevel.ERROR) {
                    append(serverErrors, entry);
                }
                if (isSecurityEntry(entry)) {
                    append(antiCheat, entry);
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            render.run();
        } else {
            SwingUtilities.invokeLater(render);
        }
    }

    private boolean isVisible(ConsoleActivityService.ActivityEntry entry) {
        return !errorsOnly.isSelected()
                || entry.level() == ConsoleActivityService.ActivityLevel.WARN
                || entry.level() == ConsoleActivityService.ActivityLevel.ERROR;
    }

    private static boolean isSecurityEntry(ConsoleActivityService.ActivityEntry entry) {
        String line = entry.formattedLine().toLowerCase(java.util.Locale.ROOT);
        return line.contains("[anti-cheat]")
                || line.contains("haxshield")
                || line.contains("hackshield")
                || line.contains("autoban")
                || line.contains("packet edit")
                || line.contains("client integrity")
                || line.contains("packet anomaly");
    }

    private void append(JTextPane target, ConsoleActivityService.ActivityEntry entry) {
        StyledDocument document = target.getStyledDocument();
        try {
            document.insertString(
                    document.getLength(),
                    entry.formattedLine() + System.lineSeparator(),
                    styles.get(entry.level()));
            if (autoScroll.isSelected()) {
                target.setCaretPosition(document.getLength());
            }
        } catch (BadLocationException exception) {
            // The document is only mutated on the EDT; a bad offset is nonfatal and unexpected.
        }
    }

    private static void scrollToEnd(JTextPane pane) {
        pane.setCaretPosition(pane.getDocument().getLength());
    }

    @Override
    public void close() {
        activityService.removeListener(this);
    }
}

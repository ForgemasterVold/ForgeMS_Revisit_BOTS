package server.console;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.plaf.basic.BasicToggleButtonUI;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Shared ForgeMS Coal/Cinder forge palette and reliable cross-platform Swing styling. */
public final class ConsoleTheme {
    // ForgeMS Launcher accent family over a Dark Ember Steel workspace.
    public static final Color COAL_AND_CINDER = new Color(0x08090A);
    public static final Color WINTER_HEARTH = new Color(0xF3E9DC);
    public static final Color MOLTEN_CORE = new Color(0xFF5A14);
    public static final Color RUNEFIRE = new Color(0x9A7770);
    public static final Color RUNE_STEEL = new Color(0x64432F);
    public static final Color FROSTFORGE = new Color(0xA9B4BA);
    public static final Color ANVIL_GLOW = new Color(0xD8A65B);
    public static final Color COALITION_BANNER = new Color(0xC37030);

    public static final Color BACKGROUND = COAL_AND_CINDER;
    public static final Color HEADER = new Color(0x15171B);
    public static final Color PANEL = new Color(0x15171B);
    public static final Color PANEL_ALT = new Color(0x1F2328);
    public static final Color INPUT = new Color(0x0D0F12);
    public static final Color ACTIVITY_BACKGROUND = new Color(0x0B0D0F);
    public static final Color ACTIVITY_HEADER = new Color(0x2A1C16);
    public static final Color ACTIVITY_FOOTER = new Color(0x151B20);
    public static final Color ACTIVITY_BORDER = RUNE_STEEL;
    public static final Color BORDER = RUNE_STEEL;
    public static final Color TEXT = WINTER_HEARTH;
    public static final Color MUTED_TEXT = new Color(0xAEB5BD);
    public static final Color FORGE_GOLD = MOLTEN_CORE;
    public static final Color FORGE_AMBER = ANVIL_GLOW;
    public static final Color STEEL_BLUE = new Color(0x304557);
    public static final Color SELECTED_BLUE = new Color(0x2D4457);
    public static final Color HOVER_BLUE = new Color(0x3F5D73);
    public static final Color GOOD = new Color(0x53C797);
    public static final Color WARNING = ANVIL_GLOW;
    public static final Color BAD = new Color(0xDB5B63);
    public static final Color DESTRUCTIVE = new Color(0x74383E);
    public static final Color DESTRUCTIVE_HOVER = new Color(0x91474E);

    // Compatibility aliases used by the original Phase-1 panels.
    public static final Color ACCENT = FORGE_GOLD;
    public static final Color ACCENT_HOVER = FORGE_AMBER;
    public static final Color SELECTION = SELECTED_BLUE;

    public static final Font UI_FONT = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font MONOSPACED_FONT = new Font("Consolas", Font.PLAIN, 12);

    private ConsoleTheme() {
    }

    /** Installs a complete dark baseline before console components are created. */
    public static void install() {
        UIManager.put("control", PANEL);
        UIManager.put("info", PANEL);
        UIManager.put("nimbusBase", STEEL_BLUE);
        UIManager.put("nimbusBlueGrey", PANEL_ALT);
        UIManager.put("text", TEXT);
        UIManager.put("Label.font", UI_FONT);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Panel.foreground", TEXT);
        UIManager.put("Button.font", UI_FONT.deriveFont(Font.BOLD));
        UIManager.put("Button.background", STEEL_BLUE);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("Button.select", SELECTED_BLUE);
        UIManager.put("Button.focus", FORGE_GOLD);
        UIManager.put("Button.disabledText", MUTED_TEXT.darker());
        UIManager.put("Button.margin", new Insets(7, 12, 7, 12));
        UIManager.put("CheckBox.font", UI_FONT);
        UIManager.put("CheckBox.background", PANEL);
        UIManager.put("CheckBox.foreground", TEXT);
        UIManager.put("ComboBox.font", UI_FONT);
        UIManager.put("ComboBox.background", INPUT);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", SELECTED_BLUE);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        UIManager.put("TextField.font", UI_FONT);
        UIManager.put("TextField.background", INPUT);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", TEXT);
        UIManager.put("TextField.selectionBackground", SELECTED_BLUE);
        UIManager.put("TextField.selectionForeground", TEXT);
        UIManager.put("TextArea.font", UI_FONT);
        UIManager.put("TextArea.background", INPUT);
        UIManager.put("TextArea.foreground", TEXT);
        UIManager.put("TextPane.background", ACTIVITY_BACKGROUND);
        UIManager.put("TextPane.foreground", TEXT);
        UIManager.put("Table.font", UI_FONT);
        UIManager.put("Table.background", PANEL);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", SELECTED_BLUE);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("TableHeader.font", UI_FONT.deriveFont(Font.BOLD));
        UIManager.put("TableHeader.background", STEEL_BLUE);
        UIManager.put("TableHeader.foreground", TEXT);
        UIManager.put("TabbedPane.font", UI_FONT.deriveFont(Font.BOLD, 14f));
        UIManager.put("TabbedPane.background", HEADER);
        UIManager.put("TabbedPane.foreground", TEXT);
        UIManager.put("TabbedPane.selected", SELECTED_BLUE);
        UIManager.put("ScrollPane.background", PANEL);
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(BORDER));
        UIManager.put("Viewport.background", PANEL);
        UIManager.put("OptionPane.background", PANEL);
        UIManager.put("OptionPane.foreground", TEXT);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("ToolTip.background", PANEL_ALT);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(BORDER));
    }

    public static <T extends JComponent> T panel(T component) {
        component.setBackground(PANEL);
        component.setForeground(TEXT);
        component.setBorder(BorderFactory.createLineBorder(BORDER));
        return component;
    }

    public static void styleButton(JButton button, boolean primary) {
        Color background = primary ? FORGE_GOLD : STEEL_BLUE;
        Color foreground = primary ? BACKGROUND : TEXT;
        Color hover = primary ? FORGE_AMBER : HOVER_BLUE;
        applyButtonStyle(button, background, foreground, hover);
    }

    public static void styleDestructiveButton(JButton button) {
        applyButtonStyle(button, DESTRUCTIVE, TEXT, DESTRUCTIVE_HOVER);
    }

    private static void applyButtonStyle(JButton button, Color background, Color foreground, Color hover) {
        button.setUI(new BasicButtonUI());
        button.setFont(UI_FONT.deriveFont(Font.BOLD));
        button.setForeground(foreground);
        button.setBackground(background);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(background.brighter()),
                BorderFactory.createEmptyBorder(6, 11, 6, 11)));
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                if (button.isEnabled()) {
                    button.setBackground(hover);
                }
            }

            @Override
            public void mouseExited(MouseEvent event) {
                button.setBackground(background);
            }
        });
    }

    public static void styleInput(JTextField field) {
        field.setFont(UI_FONT);
        field.setBackground(INPUT);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setSelectionColor(SELECTED_BLUE);
        field.setSelectedTextColor(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void styleCombo(JComboBox<?> comboBox) {
        comboBox.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                BasicArrowButton arrow = new BasicArrowButton(
                        BasicArrowButton.SOUTH, STEEL_BLUE, BORDER, TEXT, HOVER_BLUE);
                arrow.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return arrow;
            }
        });
        comboBox.setFont(UI_FONT);
        comboBox.setBackground(INPUT);
        comboBox.setForeground(TEXT);
        comboBox.setBorder(BorderFactory.createLineBorder(BORDER));
        JComboBox rawCombo = comboBox;
        rawCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list,
                    Object value,
                    int index,
                    boolean isSelected,
                    boolean cellHasFocus
            ) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setBackground(isSelected ? SELECTED_BLUE : INPUT);
                setForeground(TEXT);
                setBorder(BorderFactory.createEmptyBorder(4, 7, 4, 7));
                return this;
            }
        });
    }

    public static void styleCheckBox(JCheckBox checkBox) {
        checkBox.setFont(UI_FONT);
        checkBox.setOpaque(false);
        checkBox.setForeground(TEXT);
        checkBox.setFocusPainted(false);
    }

    public static void styleToggleButton(JToggleButton button) {
        button.setUI(new BasicToggleButtonUI());
        button.setFont(UI_FONT.deriveFont(Font.BOLD, 11f));
        button.setForeground(TEXT);
        button.setBackground(STEEL_BLUE);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setMargin(new Insets(4, 6, 4, 6));
        button.setBorder(BorderFactory.createLineBorder(BORDER));
        button.addItemListener(event -> {
            boolean selected = button.isSelected();
            button.setBackground(selected ? FORGE_GOLD : STEEL_BLUE);
            button.setForeground(selected ? BACKGROUND : TEXT);
            button.setBorder(BorderFactory.createLineBorder(selected ? FORGE_AMBER : BORDER));
        });
    }

    /** Centralized ForgeMS/in-game chat identity colors for observation views. */
    public static Color chatCategoryColor(String category) {
        if (category == null) return TEXT;
        return switch (category.toUpperCase(java.util.Locale.ROOT)) {
            case "PARTY" -> new Color(0xC8A2FF);
            case "BUDDY" -> new Color(0xF59E42);
            case "WHISPER" -> new Color(0x9BE564);
            case "SPOUSE" -> new Color(0xC9899B);
            case "GUILD" -> new Color(0xFF5CA8);
            case "PRIVATE_CHAT", "PRIVATE" -> new Color(0x52D6E8);
            case "ALLIANCE" -> new Color(0x78A9D1);
            case "GENERAL", "GLOBAL", "CHANNEL" -> TEXT;
            default -> TEXT;
        };
    }

    public static void styleTable(JTable table) {
        table.setFont(UI_FONT);
        table.setBackground(PANEL);
        table.setForeground(TEXT);
        table.setSelectionBackground(SELECTED_BLUE);
        table.setSelectionForeground(TEXT);
        table.setGridColor(BORDER);
        table.setRowHeight(28);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.getTableHeader().setFont(UI_FONT.deriveFont(Font.BOLD));
        table.getTableHeader().setBackground(STEEL_BLUE);
        table.getTableHeader().setForeground(TEXT);
        table.getTableHeader().setOpaque(true);
        table.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
        headerRenderer.setBackground(STEEL_BLUE);
        headerRenderer.setForeground(TEXT);
        headerRenderer.setFont(UI_FONT.deriveFont(Font.BOLD));
        headerRenderer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 1, BORDER),
                BorderFactory.createEmptyBorder(6, 7, 6, 7)));
        table.getTableHeader().setDefaultRenderer(headerRenderer);
    }

    public static void styleTabs(JTabbedPane tabs) {
        tabs.setUI(new ForgeTabbedPaneUI());
        tabs.setFont(UI_FONT.deriveFont(Font.BOLD, 14f));
        tabs.setBackground(HEADER);
        tabs.setForeground(TEXT);
        tabs.setOpaque(true);
        tabs.setBorder(BorderFactory.createLineBorder(BORDER));
    }

    public static void styleSplitPane(JSplitPane splitPane) {
        BasicSplitPaneUI splitPaneUi = new BasicSplitPaneUI();
        splitPane.setUI(splitPaneUi);
        splitPane.setBackground(BACKGROUND);
        splitPane.setBorder(BorderFactory.createEmptyBorder());
        BasicSplitPaneDivider divider = splitPaneUi.getDivider();
        divider.setBackground(BORDER);
        divider.setBorder(BorderFactory.createEmptyBorder());
    }

    public static Border titledBorder(String title) {
        return BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER),
                title,
                0,
                0,
                UI_FONT.deriveFont(Font.BOLD),
                FORGE_GOLD);
    }

    private static final class ForgeTabbedPaneUI extends BasicTabbedPaneUI {
        @Override
        protected void installDefaults() {
            super.installDefaults();
            tabInsets = new Insets(9, 13, 9, 13);
            selectedTabPadInsets = new Insets(0, 0, 0, 0);
            contentBorderInsets = new Insets(1, 0, 0, 0);
            tabAreaInsets = new Insets(4, 5, 0, 5);
        }

        @Override
        protected void paintTabBackground(
                Graphics graphics,
                int tabPlacement,
                int tabIndex,
                int x,
                int y,
                int width,
                int height,
                boolean isSelected
        ) {
            Color color = isSelected
                    ? SELECTED_BLUE
                    : tabIndex == getRolloverTab() ? HOVER_BLUE : STEEL_BLUE;
            graphics.setColor(color);
            graphics.fillRect(x, y, width, height);
        }

        @Override
        protected void paintTabBorder(
                Graphics graphics,
                int tabPlacement,
                int tabIndex,
                int x,
                int y,
                int width,
                int height,
                boolean isSelected
        ) {
            graphics.setColor(isSelected ? FORGE_GOLD : BORDER);
            graphics.drawRect(x, y, width - 1, height - 1);
            if (isSelected) {
                graphics.fillRect(x + 1, y + height - 3, width - 2, 3);
            }
        }

        @Override
        protected void paintText(
                Graphics graphics,
                int tabPlacement,
                Font font,
                java.awt.FontMetrics metrics,
                int tabIndex,
                String title,
                Rectangle textRect,
                boolean isSelected
        ) {
            graphics.setFont(font);
            graphics.setColor(isSelected ? FORGE_GOLD : TEXT);
            graphics.drawString(title, textRect.x, textRect.y + metrics.getAscent());
        }

        @Override
        protected void paintFocusIndicator(
                Graphics graphics,
                int tabPlacement,
                Rectangle[] rectangles,
                int tabIndex,
                Rectangle iconRect,
                Rectangle textRect,
                boolean isSelected
        ) {
            if (tabPane.hasFocus() && isSelected) {
                graphics.setColor(FORGE_AMBER);
                Rectangle bounds = rectangles[tabIndex];
                graphics.drawRect(bounds.x + 3, bounds.y + 3, bounds.width - 7, bounds.height - 7);
            }
        }

        @Override
        protected void paintContentBorder(Graphics graphics, int tabPlacement, int selectedIndex) {
            int tabAreaHeight = calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight);
            graphics.setColor(BORDER);
            graphics.drawRect(0, tabAreaHeight, tabPane.getWidth() - 1,
                    tabPane.getHeight() - tabAreaHeight - 1);
        }
    }
}

package server.console.panels;

import server.console.ConsoleTheme;
import service.ForgeHealthService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class DashboardPanel extends JPanel {
    private final Map<String, JLabel> values = new LinkedHashMap<>();

    public DashboardPanel() {
        super(new BorderLayout(12, 12));
        setBackground(ConsoleTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Dashboard");
        title.setForeground(ConsoleTheme.TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        JLabel subtitle = new JLabel("Live ForgeMS health, rates, and service availability");
        subtitle.setForeground(ConsoleTheme.MUTED_TEXT);
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(subtitle);
        add(heading, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        addCategory(grid, "SERVER INFO", 0, 1);
        addCategory(grid, "SPECIAL INFO", 1, 1);
        addCategory(grid, "FORGEMS SERVICES", 2, 2);

        String[] serverInfo = {"Server Status", "Player Count", "Effective EXP Rate", "Effective Meso Rate"};
        String[] specialInfo = {"Server Uptime", "X2 Event Status", "Ranking Service", "Database Status"};
        String[] forgeServicesLeft = {"AutoRB", "AutoGL", "Rebirth Tracking", "Gold Leaf Progression"};
        String[] forgeServicesRight = {"Belt Progression", "MSI Progression", "Boss Service", "Boss Spawner Service"};
        for (int row = 0; row < 4; row++) {
            addVerticalMetric(grid, serverInfo[row], ConsoleTheme.MOLTEN_CORE, 0, row + 1);
            addVerticalMetric(grid, specialInfo[row], ConsoleTheme.ANVIL_GLOW, 1, row + 1);
            addVerticalMetric(grid, forgeServicesLeft[row], ConsoleTheme.FROSTFORGE, 2, row + 1);
            addVerticalMetric(grid, forgeServicesRight[row], ConsoleTheme.RUNEFIRE, 3, row + 1);
        }

        JScrollPane scrollPane = new JScrollPane(grid);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setOpaque(false);
        add(scrollPane, BorderLayout.CENTER);
    }

    public void update(ForgeHealthService.ForgeHealthSnapshot status) {
        setValue("Server Status", status.serverOnline() ? "ONLINE" : "OFFLINE",
                status.serverOnline() ? ConsoleTheme.GOOD : ConsoleTheme.BAD, "");
        setValue("Player Count", Integer.toString(status.playersOnline()), ConsoleTheme.TEXT, "");
        setValue("Server Uptime", ForgeHealthService.formatUptime(status.uptimeMillis()), ConsoleTheme.TEXT, "");
        setStatus("Database Status", status.database());
        setValue("Effective EXP Rate", status.effectiveExpRate() + "x", ConsoleTheme.TEXT, "Current world-0 runtime rate");
        setValue("Effective Meso Rate", status.effectiveMesoRate() + "x", ConsoleTheme.TEXT, "Current world-0 runtime rate");
        setValue("X2 Event Status", status.x2Event().detail(),
                "ENABLED".equals(status.x2Event().detail()) ? ConsoleTheme.GOOD : ConsoleTheme.WARNING,
                "Runtime multiplier; configured base rates are unchanged");
        setStatus("Ranking Service", status.rankingService());
        setStatus("Gold Leaf Progression", status.goldLeafTracking());
        setStatus("Rebirth Tracking", status.rebirthTracking());
        setStatus("Belt Progression", status.beltProgression());
        setStatus("MSI Progression", status.msiProgression());
        setStatus("AutoRB", status.autoRebirth());
        setStatus("AutoGL", status.autoGoldLeaf());
        setStatus("Boss Service", status.bossService());
        setStatus("Boss Spawner Service", status.fmBossSpawnerService());
    }

    private void addCategory(JPanel panel, String name, int column, int columnSpan) {
        JLabel label = new JLabel(name);
        label.setForeground(ConsoleTheme.COALITION_BANNER);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 15f));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = 0;
        constraints.gridwidth = columnSpan;
        constraints.weightx = 0.25 * columnSpan;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 7, 3, 7);
        panel.add(label, constraints);
    }

    private void addVerticalMetric(JPanel panel, String name, Color accent, int column, int row) {
        JPanel card = metricCard(name, accent);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = row;
        constraints.weightx = 0.25;
        constraints.weighty = 0.25;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.insets = new Insets(6, 6, 6, 6);
        panel.add(card, constraints);
    }

    private JPanel metricCard(String name, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 9));
        card.setBackground(ConsoleTheme.PANEL);
        card.setMinimumSize(new Dimension(210, 112));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ConsoleTheme.BORDER),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 5, 0, 0, accent),
                        BorderFactory.createEmptyBorder(15, 16, 15, 16))));

        JLabel label = new JLabel(name);
        label.setForeground(accent);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        card.add(label, BorderLayout.NORTH);

        JLabel value = new JLabel("UNAVAILABLE");
        value.setForeground(ConsoleTheme.MUTED_TEXT);
        value.setFont(value.getFont().deriveFont(Font.BOLD, 18f));
        values.put(name, value);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private void setStatus(String name, ForgeHealthService.ComponentStatus status) {
        Color color = switch (status.state()) {
            case OK -> ConsoleTheme.GOOD;
            case DISABLED, NOT_IMPLEMENTED, UNAVAILABLE -> ConsoleTheme.WARNING;
            case ERROR -> ConsoleTheme.BAD;
        };
        setValue(name, status.displayValue(), color, status.detail());
    }

    private void setValue(String name, String text, Color color, String tooltip) {
        JLabel value = values.get(name);
        value.setText(text);
        value.setForeground(color);
        value.setToolTipText(tooltip == null || tooltip.isBlank() ? null : tooltip);
    }
}

package server.console.panels;

import server.console.ConsoleTheme;
import server.console.ConsolePermissions;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;
import server.console.model.ConsolePlayerSummary;
import server.console.service.ConsoleServerControlService;
import service.ForgeHealthService;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

/** High-impact controls for the ForgeMS server lifecycle. */
public final class ServerPanel extends JPanel {
    private final Actions actions;
    private final DefaultComboBoxModel<ConsolePlayerSummary> actorModel = new DefaultComboBoxModel<>();
    private final JComboBox<ConsolePlayerSummary> actorBox = new JComboBox<>(actorModel);
    private final JLabel serverStatus = valueLabel("STARTING");
    private final JLabel playersOnline = valueLabel("—");
    private final JLabel uptime = valueLabel("—");
    private final JLabel scheduledAction = valueLabel("None");
    private final JLabel automaticRestart = valueLabel("NO — External process restart required");
    private final JLabel permissionNotice = new JLabel("Select an online GM6 administrator to enable server controls.");
    private final JButton shutdownNow = destructiveButton("Shutdown Now", this::confirmShutdownNow);
    private final JButton shutdownFive = destructiveButton("Shutdown 5 Min", () -> confirmShutdown(5));
    private final JButton shutdownTen = destructiveButton("Shutdown 10 Min", () -> confirmShutdown(10));
    private final JButton restartTwo = destructiveButton("Restart 2 Min", () -> confirmRestart(2));
    private final JButton restartFive = destructiveButton("Restart 5 Min", () -> confirmRestart(5));
    private final JButton cancel = standardButton("Cancel Scheduled Action", this::confirmCancel);

    private ConsoleServerControlService.ScheduledActionSnapshot schedule =
            ConsoleServerControlService.ScheduledActionSnapshot.none();
    private boolean updatingActors;

    /** Kept for construction tests; live actions are deliberately unavailable. */
    public ServerPanel() {
        this(Actions.disabled());
    }

    public ServerPanel(Actions actions) {
        super(new BorderLayout(14, 14));
        this.actions = actions;
        setBackground(ConsoleTheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        add(createHeading(), BorderLayout.NORTH);
        JScrollPane controlsScroll = new JScrollPane(
                createControlArea(),
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        controlsScroll.setBorder(null);
        controlsScroll.getViewport().setBackground(ConsoleTheme.BACKGROUND);
        controlsScroll.getVerticalScrollBar().setUnitIncrement(18);
        add(controlsScroll, BorderLayout.CENTER);
        updatePermissions();
    }

    public void update(
            ForgeHealthService.ForgeHealthSnapshot health,
            List<ConsolePlayerSummary> players,
            ConsoleServerControlService.ScheduledActionSnapshot schedule
    ) {
        updatePlayers(players);
        updateLiveState(health, schedule);
    }

    public void updatePlayers(List<ConsolePlayerSummary> players) {
        int previousActor = actorId();
        updatingActors = true;
        try {
            actorModel.removeAllElements();
            players.stream().filter(ConsolePlayerSummary::isStaff).forEach(actorModel::addElement);
            selectActor(previousActor);
        } finally {
            updatingActors = false;
        }
        updatePermissions();
    }

    public void updateLiveState(
            ForgeHealthService.ForgeHealthSnapshot health,
            ConsoleServerControlService.ScheduledActionSnapshot schedule
    ) {
        serverStatus.setText(health.serverOnline() ? "ONLINE" : "OFFLINE");
        serverStatus.setForeground(health.serverOnline() ? ConsoleTheme.GOOD : ConsoleTheme.BAD);
        playersOnline.setText(Integer.toString(health.playersOnline()));
        uptime.setText(ForgeHealthService.formatUptime(health.uptimeMillis()));
        automaticRestart.setText(actions.automaticRestartSupported()
                ? "YES"
                : "NO — External process restart required");
        automaticRestart.setForeground(actions.automaticRestartSupported()
                ? ConsoleTheme.GOOD
                : ConsoleTheme.WARNING);
        updateSchedule(schedule);
        updatePermissions();
    }

    public void updateSchedule(ConsoleServerControlService.ScheduledActionSnapshot schedule) {
        this.schedule = schedule == null
                ? ConsoleServerControlService.ScheduledActionSnapshot.none()
                : schedule;
        if (!this.schedule.scheduled()) {
            scheduledAction.setText("None");
            scheduledAction.setForeground(ConsoleTheme.MUTED_TEXT);
        } else if (this.schedule.finalizing()) {
            scheduledAction.setText(this.schedule.type().displayName().toUpperCase()
                    + " — controlled shutdown in progress");
            scheduledAction.setForeground(ConsoleTheme.BAD);
        } else {
            scheduledAction.setText(this.schedule.type().displayName().toUpperCase()
                    + " in " + formatCountdown(this.schedule.remainingSeconds())
                    + " — scheduled by " + this.schedule.actorName());
            scheduledAction.setForeground(ConsoleTheme.WARNING);
        }
        updatePermissions();
    }

    public void showResult(ConsoleActionResult result) {
        JOptionPane.showMessageDialog(
                this,
                result.message(),
                result.success() ? "ForgeMS Server Control" : "Server Action Rejected",
                result.success() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
    }

    private JPanel createHeading() {
        JPanel panel = new JPanel(new BorderLayout(16, 6));
        panel.setOpaque(false);

        JPanel text = new JPanel(new BorderLayout(0, 3));
        text.setOpaque(false);
        JLabel title = new JLabel("Server Controls");
        title.setForeground(ConsoleTheme.TEXT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        text.add(title, BorderLayout.NORTH);
        JLabel subtitle = new JLabel("Controlled shutdown scheduling for the dedicated ForgeMS host.");
        subtitle.setForeground(ConsoleTheme.MUTED_TEXT);
        text.add(subtitle, BorderLayout.SOUTH);
        panel.add(text, BorderLayout.WEST);

        JPanel actor = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actor.setOpaque(false);
        JLabel actingStaff = new JLabel("Acting staff");
        actingStaff.setForeground(ConsoleTheme.MUTED_TEXT);
        actor.add(actingStaff);
        actorBox.setPrototypeDisplayValue(new ConsolePlayerSummary(
                0, "LongAdministrator", 0, 0, "", 0, 0, 0, "", 6));
        ConsoleTheme.styleCombo(actorBox);
        actorBox.addActionListener(event -> {
            if (!updatingActors) {
                updatePermissions();
                ConsolePlayerSummary selected = actor();
                if (selected != null) {
                    actions.actingStaffChanged(selected);
                }
            }
        });
        actor.add(actorBox);
        panel.add(actor, BorderLayout.EAST);
        return panel;
    }

    private JPanel createControlArea() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.NORTH;
        constraints.insets = new Insets(0, 0, 14, 0);

        constraints.gridy = 0;
        content.add(createStatusPanel(), constraints);
        constraints.gridy = 1;
        content.add(createShutdownPanel(), constraints);
        constraints.gridy = 2;
        content.add(createRestartPanel(), constraints);
        constraints.gridy = 3;
        content.add(createSafetyPanel(), constraints);
        constraints.gridy = 4;
        constraints.weighty = 1;
        constraints.fill = GridBagConstraints.BOTH;
        JPanel filler = new JPanel();
        filler.setOpaque(false);
        content.add(filler, constraints);
        return content;
    }

    private JPanel createStatusPanel() {
        JPanel panel = card("Live Server State");
        addStatusRow(panel, 0, "Status", serverStatus);
        addStatusRow(panel, 1, "Players Online", playersOnline);
        addStatusRow(panel, 2, "Uptime", uptime);
        addStatusRow(panel, 3, "Scheduled Action", scheduledAction);
        addStatusRow(panel, 4, "Automatic Process Restart", automaticRestart);
        return panel;
    }

    private JPanel createShutdownPanel() {
        JPanel panel = card("Shutdown");
        addFullWidthLabel(panel, 0,
                "All shutdowns use ForgeMS's controlled save-and-stop sequence.", ConsoleTheme.MUTED_TEXT);
        addButtonRow(panel, 1, shutdownNow, shutdownFive, shutdownTen);
        return panel;
    }

    private JPanel createRestartPanel() {
        JPanel panel = card("Restart");
        addFullWidthLabel(panel, 0,
                "Restart schedules a controlled shutdown. The dedicated host process manager must relaunch Java.",
                ConsoleTheme.WARNING);
        addButtonRow(panel, 1, restartTwo, restartFive);
        return panel;
    }

    private JPanel createSafetyPanel() {
        JPanel panel = card("Schedule Safety");
        addFullWidthLabel(panel, 0,
                "Only one shutdown or restart may be scheduled at a time. All actions are announced and audited.",
                ConsoleTheme.MUTED_TEXT);
        GridBagConstraints button = rowConstraints(0, 1);
        panel.add(cancel, button);

        permissionNotice.setForeground(ConsoleTheme.WARNING);
        GridBagConstraints notice = rowConstraints(1, 1);
        notice.weightx = 1;
        panel.add(permissionNotice, notice);
        return panel;
    }

    private void confirmShutdownNow() {
        if (!canRunServerAction()) {
            return;
        }
        String message = "Shutdown ForgeMS now?\n\nOnline characters will be saved and the server will stop.";
        if (confirm("Confirm Immediate Shutdown", message)) {
            actions.shutdownNow(actorId());
        }
    }

    private void confirmShutdown(int minutes) {
        if (!canRunServerAction()) {
            return;
        }
        String message = "Schedule a ForgeMS shutdown in " + minutes + " minutes?\n\n"
                + "Players will receive countdown warnings before the controlled shutdown.";
        if (confirm("Confirm Scheduled Shutdown", message)) {
            actions.scheduleShutdown(actorId(), minutes);
        }
    }

    private void confirmRestart(int minutes) {
        if (!canRunServerAction()) {
            return;
        }
        String message = "Schedule a ForgeMS restart in " + minutes + " minutes?\n\n"
                + "ForgeMS will save and stop safely. The dedicated host must be configured to relaunch it.";
        if (confirm("Confirm Scheduled Restart", message)) {
            actions.scheduleRestart(actorId(), minutes);
        }
    }

    private void confirmCancel() {
        if (!canRunServerAction() || !schedule.scheduled()) {
            return;
        }
        if (confirm("Cancel Scheduled Action", "Cancel the scheduled server shutdown/restart?")) {
            actions.cancelScheduledAction(actorId());
        }
    }

    private boolean canRunServerAction() {
        ConsolePlayerSummary actor = actor();
        if (hasServerPermission(actor)) {
            return true;
        }
        JOptionPane.showMessageDialog(this,
                "Select an online GM6 administrator.",
                "Permission Required",
                JOptionPane.WARNING_MESSAGE);
        return false;
    }

    private boolean confirm(String title, String message) {
        return JOptionPane.showConfirmDialog(
                this, message, title, JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                == JOptionPane.YES_OPTION;
    }

    private void updatePermissions() {
        ConsolePlayerSummary actor = actor();
        boolean allowed = hasServerPermission(actor);
        shutdownNow.setEnabled(allowed && !schedule.scheduled());
        shutdownFive.setEnabled(allowed && !schedule.scheduled());
        shutdownTen.setEnabled(allowed && !schedule.scheduled());
        restartTwo.setEnabled(allowed && !schedule.scheduled());
        restartFive.setEnabled(allowed && !schedule.scheduled());
        cancel.setEnabled(allowed && schedule.scheduled() && !schedule.finalizing());
        permissionNotice.setText(allowed
                ? "GM6 authorization active for " + actor.name() + "."
                : "Select an online GM6 administrator to enable server controls.");
        permissionNotice.setForeground(allowed ? ConsoleTheme.GOOD : ConsoleTheme.WARNING);
    }

    private static boolean hasServerPermission(ConsolePlayerSummary actor) {
        return actor != null && ConsolePermissions.canManageServer(
                new ConsoleActor(actor.characterId(), actor.name(), actor.gmLevel()));
    }

    private ConsolePlayerSummary actor() {
        return (ConsolePlayerSummary) actorBox.getSelectedItem();
    }

    private int actorId() {
        ConsolePlayerSummary selected = actor();
        return selected == null ? -1 : selected.characterId();
    }

    private void selectActor(int characterId) {
        for (int index = 0; index < actorModel.getSize(); index++) {
            if (actorModel.getElementAt(index).characterId() == characterId) {
                actorBox.setSelectedIndex(index);
                return;
            }
        }
        if (actorModel.getSize() > 0) {
            actorBox.setSelectedIndex(0);
        }
    }

    private static JPanel card(String title) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(ConsoleTheme.PANEL);
        panel.setBorder(ConsoleTheme.titledBorder(title));
        return panel;
    }

    private static void addStatusRow(JPanel panel, int row, String name, JLabel value) {
        JLabel label = new JLabel(name + ":");
        label.setForeground(ConsoleTheme.MUTED_TEXT);
        panel.add(label, rowConstraints(0, row));
        GridBagConstraints valueConstraints = rowConstraints(1, row);
        valueConstraints.weightx = 1;
        panel.add(value, valueConstraints);
    }

    private static void addFullWidthLabel(JPanel panel, int row, String text, java.awt.Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        GridBagConstraints constraints = rowConstraints(0, row);
        constraints.gridwidth = 3;
        constraints.weightx = 1;
        panel.add(label, constraints);
    }

    private static void addButtonRow(JPanel panel, int row, JButton... buttons) {
        for (int index = 0; index < buttons.length; index++) {
            GridBagConstraints constraints = rowConstraints(index, row);
            constraints.fill = GridBagConstraints.NONE;
            panel.add(buttons[index], constraints);
        }
        GridBagConstraints fillerConstraints = rowConstraints(buttons.length, row);
        fillerConstraints.weightx = 1;
        JPanel filler = new JPanel();
        filler.setOpaque(false);
        panel.add(filler, fillerConstraints);
    }

    private static GridBagConstraints rowConstraints(int column, int row) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = row;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(7, 8, 7, 8);
        return constraints;
    }

    private static JLabel valueLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(ConsoleTheme.TEXT);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    private static JButton destructiveButton(String text, Runnable action) {
        JButton button = new JButton(text);
        ConsoleTheme.styleDestructiveButton(button);
        button.addActionListener(event -> action.run());
        return button;
    }

    private static JButton standardButton(String text, Runnable action) {
        JButton button = new JButton(text);
        ConsoleTheme.styleButton(button, false);
        button.addActionListener(event -> action.run());
        return button;
    }

    private static String formatCountdown(long seconds) {
        long safeSeconds = Math.max(0, seconds);
        return "%02d:%02d".formatted(safeSeconds / 60, safeSeconds % 60);
    }

    public interface Actions {
        void shutdownNow(int actorId);

        void scheduleShutdown(int actorId, int minutes);

        void scheduleRestart(int actorId, int minutes);

        void cancelScheduledAction(int actorId);

        default void actingStaffChanged(ConsolePlayerSummary actor) {
        }

        default boolean automaticRestartSupported() {
            return false;
        }

        static Actions disabled() {
            return new Actions() {
                @Override public void shutdownNow(int actorId) {}
                @Override public void scheduleShutdown(int actorId, int minutes) {}
                @Override public void scheduleRestart(int actorId, int minutes) {}
                @Override public void cancelScheduledAction(int actorId) {}
            };
        }
    }
}

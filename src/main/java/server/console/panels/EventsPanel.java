package server.console.panels;

import server.console.ConsoleTheme;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsolePlayerSummary;
import server.console.service.EventRateService.RateSnapshot;
import service.GmEventService;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;

/** Runtime event-rate controls; configured YAML base values remain untouched. */
public final class EventsPanel extends JPanel {
    private final Actions actions;
    private final JComboBox<ConsolePlayerSummary> actor = new JComboBox<>();
    private final JComboBox<GmEventService.HostedEvent> hostedEvent =
            new JComboBox<>(GmEventService.HostedEvent.values());
    private final JSpinner playerLimit = new JSpinner(new SpinnerNumberModel(
            GmEventService.DEFAULT_PLAYER_LIMIT, 1, GmEventService.MAX_PLAYER_LIMIT, 1));
    private final JLabel state = new JLabel("OFF");
    private final JLabel exp = new JLabel("—");
    private final JLabel meso = new JLabel("—");
    private final JLabel status = PanelSupport.status();

    public EventsPanel() { this(Actions.NO_OP); }
    public EventsPanel(Actions actions) {
        super(new BorderLayout());
        this.actions = actions;
        JPanel root = PanelSupport.root("Events",
                "Host official ForgeMS events on the acting staff member's current map and control runtime X2 rates.");
        JPanel controls = PanelSupport.controls();
        ConsoleTheme.styleCombo(actor);
        ConsoleTheme.styleCombo(hostedEvent);
        controls.add(new JLabel("Acting staff")); controls.add(actor);
        controls.add(new JLabel("Event")); controls.add(hostedEvent);
        controls.add(new JLabel("Player limit")); controls.add(playerLimit);
        var startEvent = PanelSupport.button("Start Event", true);
        var stopEvent = PanelSupport.destructiveButton("Stop Event");
        startEvent.addActionListener(e -> startHostedEvent());
        stopEvent.addActionListener(e -> stopHostedEvent());
        controls.add(startEvent); controls.add(stopEvent);
        var enable = PanelSupport.button("Enable X2", true);
        var disable = PanelSupport.destructiveButton("Disable X2");
        enable.addActionListener(e -> set(true)); disable.addActionListener(e -> set(false));
        controls.add(enable); controls.add(disable);
        root.add(controls, BorderLayout.CENTER);
        JPanel cards = new JPanel(new GridLayout(1, 3, 12, 0)); cards.setOpaque(false);
        cards.add(card("X2 Event", state)); cards.add(card("EXP Rate", exp)); cards.add(card("Meso Rate", meso));
        JPanel bottom = new JPanel(new BorderLayout(0, 8)); bottom.setOpaque(false);
        bottom.add(cards, BorderLayout.CENTER); bottom.add(status, BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH); add(root);
    }
    private JPanel card(String title, JLabel value) {
        JPanel panel = new JPanel(new BorderLayout()); panel.setBackground(ConsoleTheme.PANEL);
        panel.setBorder(ConsoleTheme.titledBorder(title)); value.setHorizontalAlignment(JLabel.CENTER);
        value.setFont(ConsoleTheme.UI_FONT.deriveFont(18f)); panel.add(value); return panel;
    }
    private void set(boolean enabled) {
        if (actor.getSelectedItem() instanceof ConsolePlayerSummary staff) actions.setX2(staff.characterId(), enabled);
        else showResult(ConsoleActionResult.failure("Select an online staff member."));
    }
    private void startHostedEvent() {
        if (actor.getSelectedItem() instanceof ConsolePlayerSummary staff
                && hostedEvent.getSelectedItem() instanceof GmEventService.HostedEvent event) {
            actions.startHostedEvent(staff.characterId(), event, (Integer) playerLimit.getValue());
        } else {
            showResult(ConsoleActionResult.failure("Select an online staff member and event."));
        }
    }
    private void stopHostedEvent() {
        if (actor.getSelectedItem() instanceof ConsolePlayerSummary staff) {
            actions.stopHostedEvent(staff.characterId());
        } else {
            showResult(ConsoleActionResult.failure("Select an online staff member."));
        }
    }
    public void updatePlayers(List<ConsolePlayerSummary> players) { PanelModels.replaceStaff(actor, players); }
    public void updateRates(RateSnapshot rates) {
        state.setText(rates.x2Enabled() ? "ENABLED" : "OFF");
        state.setForeground(rates.x2Enabled() ? ConsoleTheme.GOOD : ConsoleTheme.WARNING);
        exp.setText(rates.baseExpRate() + "x base  →  " + rates.effectiveExpRate() + "x effective");
        meso.setText(rates.baseMesoRate() + "x base  →  " + rates.effectiveMesoRate() + "x effective");
    }
    public void showResult(ConsoleActionResult result) { status.setText(result.message()); status.setForeground(result.success() ? ConsoleTheme.GOOD : ConsoleTheme.WARNING); }
    public interface Actions {
        Actions NO_OP = new Actions() {};
        default void setX2(int actorId, boolean enabled) {}
        default void startHostedEvent(int actorId, GmEventService.HostedEvent event, int playerLimit) {}
        default void stopHostedEvent(int actorId) {}
    }
}

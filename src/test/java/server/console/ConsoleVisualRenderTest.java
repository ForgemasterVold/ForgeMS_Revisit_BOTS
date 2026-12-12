package server.console;

import org.junit.jupiter.api.Test;
import server.console.model.ConsolePlayerSummary;
import server.console.panels.AdminLogPanel;
import server.console.panels.BossesPanel;
import server.console.panels.ChatObservationPanel;
import server.console.panels.DashboardPanel;
import server.console.panels.EventsPanel;
import server.console.panels.ExchangeLogPanel;
import server.console.panels.ItemForgePanel;
import server.console.panels.MapsPanel;
import server.console.panels.ModerationPanel;
import server.console.panels.PlayersPanel;
import server.console.panels.ServerPanel;
import server.console.panels.WinnersLogPanel;
import server.console.service.ConsoleServerControlService;
import server.console.service.ChatObservationService.ChatCategory;
import server.console.service.ChatObservationService.ObservedChat;
import server.console.service.ChatObservationService.ObservationSnapshot;
import server.console.service.ChatObservationService.ObservationTarget;
import server.console.service.ChatObservationService.TargetType;
import server.console.service.ConsoleStaticDataService.MapReference;
import service.ForgeHealthService;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Headless visual smoke artifacts for reviewing the three implemented console views. */
class ConsoleVisualRenderTest {
    @Test
    void rendersDashboardPlayersAndServerWithTheSharedActivityPanel() throws Exception {
        Path output = Path.of("target", "console-visual-smoke");
        Files.createDirectories(output);

        SwingUtilities.invokeAndWait(() -> {
            try {
                renderViews(output);
            } catch (IOException exception) {
                throw new RuntimeException(exception);
            }
        });

        assertTrue(Files.size(output.resolve("dashboard.png")) > 10_000);
        assertTrue(Files.size(output.resolve("players.png")) > 10_000);
        assertTrue(Files.size(output.resolve("chat-observation.png")) > 10_000);
        assertTrue(Files.size(output.resolve("maps.png")) > 10_000);
        assertTrue(Files.size(output.resolve("moderation.png")) > 10_000);
        assertTrue(Files.size(output.resolve("server.png")) > 10_000);
        assertTrue(Files.size(output.resolve("players-narrow.png")) > 10_000);
        assertTrue(Files.size(output.resolve("chat-observation-narrow.png")) > 10_000);
        assertTrue(Files.size(output.resolve("events-narrow.png")) > 10_000);
        assertTrue(Files.size(output.resolve("maps-narrow.png")) > 10_000);
        assertTrue(Files.size(output.resolve("moderation-narrow.png")) > 10_000);
        assertTrue(Files.size(output.resolve("server-narrow.png")) > 10_000);
    }

    private static void renderViews(Path output) throws IOException {
        ConsoleTheme.install();
        ForgeHealthService.ForgeHealthSnapshot health = health();
        List<ConsolePlayerSummary> players = players();

        DashboardPanel dashboard = new DashboardPanel();
        dashboard.update(health);
        PlayersPanel playersPanel = new PlayersPanel(new NoOpPlayerActions());
        playersPanel.updatePlayers(players);
        ChatObservationPanel chatPanel = new ChatObservationPanel();
        chatPanel.updatePlayers(players);
        chatPanel.updateObservation(new ObservationSnapshot(
                true,
                new ObservationTarget(TargetType.PLAYER, 0, "TestChar"),
                Set.of(ChatCategory.WHISPER),
                List.of(new ObservedChat(Instant.now(), ChatCategory.WHISPER,
                        "TestChar", "Casey", 1, 100000000,
                        "A representative observed chat message for responsive-layout QA."))));
        MapsPanel mapsPanel = new MapsPanel();
        mapsPanel.updatePlayers(players);
        mapsPanel.updateReferenceData(List.of(
                        new MapReference(100000000, "Map/Map0/100000000.img", "Henesys"),
                        new MapReference(910000000, "Map/Map9/910000000.img", "Free Market Entrance")),
                IntStream.rangeClosed(1, 8).boxed().toList());
        ServerPanel serverPanel = new ServerPanel();
        serverPanel.update(health, players, ConsoleServerControlService.ScheduledActionSnapshot.none());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", dashboard);
        tabs.addTab("Players", playersPanel);
        tabs.addTab("Chat Observation", chatPanel);
        tabs.addTab("GM Scroller", new ItemForgePanel());
        EventsPanel eventsPanel = new EventsPanel();
        eventsPanel.updatePlayers(players);
        tabs.addTab("Events", eventsPanel);
        tabs.addTab("Bosses", new BossesPanel());
        tabs.addTab("Maps", mapsPanel);
        tabs.addTab("Moderation", new ModerationPanel());
        tabs.addTab("Admin Log", new AdminLogPanel());
        tabs.addTab("Winners Log", new WinnersLogPanel());
        tabs.addTab("Exchange Log", new ExchangeLogPanel());
        tabs.addTab("Server", serverPanel);
        ConsoleTheme.styleTabs(tabs);

        ConsoleActivityService activity = new ConsoleActivityService(2_000);
        activity.info("ForgeMS Admin Console started.");
        activity.success("Database connected.");
        activity.action("Casey", "selected player TestChar.");
        activity.warn("Server restart requires the dedicated host process manager.");
        ConsoleActivityPanel activityPanel = new ConsoleActivityPanel(activity);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ConsoleTheme.BACKGROUND);
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(ConsoleTheme.HEADER);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, ConsoleTheme.FORGE_GOLD),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)));
        JLabel title = new JLabel("ForgeMS Admin Console");
        title.setForeground(ConsoleTheme.FORGE_GOLD);
        title.setFont(ConsoleTheme.UI_FONT.deriveFont(Font.BOLD, 20f));
        header.add(title, BorderLayout.WEST);
        JLabel status = new JLabel("Server: ONLINE  |  Players: 2  |  Uptime: 04:12:31  |  Database: OK");
        status.setForeground(ConsoleTheme.MUTED_TEXT);
        header.add(status, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tabs, activityPanel);
        split.setDividerLocation(650);
        split.setDividerSize(6);
        ConsoleTheme.styleSplitPane(split);
        root.add(split, BorderLayout.CENTER);
        root.setSize(1500, 900);

        for (int index : new int[]{0, 1, 2, 6, 7, 11}) {
            tabs.setSelectedIndex(index);
            layoutTree(root);
            BufferedImage image = new BufferedImage(1500, 900, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            root.printAll(graphics);
            graphics.dispose();
            String name = switch (index) {
                case 0 -> "dashboard.png";
                case 1 -> "players.png";
                case 2 -> "chat-observation.png";
                case 6 -> "maps.png";
                case 7 -> "moderation.png";
                default -> "server.png";
            };
            ImageIO.write(image, "png", output.resolve(name).toFile());
        }

        root.setSize(960, 640);
        split.setDividerLocation(430);
        for (int index : new int[]{1, 2, 4, 6, 7, 11}) {
            tabs.setSelectedIndex(index);
            layoutTree(root);
            BufferedImage image = new BufferedImage(960, 640, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            root.printAll(graphics);
            graphics.dispose();
            String name = switch (index) {
                case 1 -> "players-narrow.png";
                case 2 -> "chat-observation-narrow.png";
                case 4 -> "events-narrow.png";
                case 6 -> "maps-narrow.png";
                case 7 -> "moderation-narrow.png";
                default -> "server-narrow.png";
            };
            ImageIO.write(image, "png", output.resolve(name).toFile());
        }
        activityPanel.close();
    }

    private static void layoutTree(Component component) {
        if (component instanceof Container container) {
            container.doLayout();
            for (Component child : container.getComponents()) {
                layoutTree(child);
            }
        }
    }

    private static ForgeHealthService.ForgeHealthSnapshot health() {
        ForgeHealthService.ComponentStatus ok = ForgeHealthService.ComponentStatus.ok();
        return new ForgeHealthService.ForgeHealthSnapshot(
                true, 2, 15_151_000, 10, 10, 10, 10,
                ok, ok, ok, ok, ok, ok, ok, ok, ok, ok,
                ForgeHealthService.ComponentStatus.notImplemented("Runtime multiplier is not implemented"));
    }

    private static List<ConsolePlayerSummary> players() {
        return List.of(
                new ConsolePlayerSummary(1, "Casey", 200, 900, "GM", 0, 1,
                        910000016, "Free Market Room 16", 6),
                new ConsolePlayerSummary(2, "TestChar", 147, 112, "Hero", 0, 1,
                        100000000, "Henesys", 0));
    }

    private static final class NoOpPlayerActions implements PlayersPanel.Actions {
        @Override public void refresh() {}
        @Override public void loadDetails(int actorId, int targetId) {}
        @Override public void sendMessage(int actorId, int targetId, String message) {}
        @Override public void warpStaffToPlayer(int actorId, int targetId) {}
        @Override public void warpPlayerToStaff(int actorId, int targetId) {}
        @Override public void warpPlayerToMap(int actorId, int targetId, int mapId) {}
        @Override public void healPlayer(int actorId, int targetId) {}
        @Override public void savePlayer(int actorId, int targetId) {}
        @Override public void viewInventory(int actorId, int targetId) {}
        @Override public void disconnectPlayer(int actorId, int targetId) {}
    }
}

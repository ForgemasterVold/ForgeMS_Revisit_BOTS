package server.console;

import config.YamlConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.ThreadManager;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleInventorySnapshot;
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
import server.console.service.ChatObservationService;
import server.console.service.ConsoleMapService;
import server.console.service.ConsoleModerationService;
import server.console.service.ConsoleClientLaunchService;
import server.console.service.EventRateService;
import server.console.service.EventWinnerService;
import server.console.service.ItemForgeService;
import service.ForgeHealthService;
import service.GmEventService;

import javax.swing.BorderFactory;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class ForgeAdminConsole extends JFrame {
    private static final Logger log = LoggerFactory.getLogger(ForgeAdminConsole.class);
    private static final AtomicReference<ForgeAdminConsole> INSTANCE = new AtomicReference<>();
    private static final AtomicBoolean LAUNCH_SCHEDULED = new AtomicBoolean();
    private static final long REFRESH_INTERVAL_SECONDS = 5;

    private final ConsoleController controller = new ConsoleController();
    private final ConsoleRefreshService refreshService = new ConsoleRefreshService();
    private final ConsoleActivityService activityService = ConsoleActivityService.getInstance();
    private final ConsoleClientLaunchService clientLaunchService = new ConsoleClientLaunchService();
    private final ConsoleActivityPanel activityPanel = new ConsoleActivityPanel();
    private final DashboardPanel dashboardPanel = new DashboardPanel();
    private final PlayersPanel playersPanel = new PlayersPanel(new PlayerActions());
    private final ChatObservationPanel chatObservationPanel = new ChatObservationPanel(new ChatActions());
    private final ItemForgePanel itemForgePanel = new ItemForgePanel(new ItemForgeActions());
    private final EventsPanel eventsPanel = new EventsPanel(new EventActions());
    private final BossesPanel bossesPanel = new BossesPanel(new BossActions());
    private final MapsPanel mapsPanel = new MapsPanel(new MapActions());
    private final ModerationPanel moderationPanel = new ModerationPanel(new ModerationActions());
    private final AdminLogPanel adminLogPanel = new AdminLogPanel(new AdminLogActions());
    private final WinnersLogPanel winnersLogPanel = new WinnersLogPanel(new WinnerActions());
    private final ExchangeLogPanel exchangeLogPanel = new ExchangeLogPanel(new ExchangeLogActions());
    private final ServerPanel serverPanel = new ServerPanel(new ServerActions());
    private final JLabel headerStatus = new JLabel("Server: STARTING  |  Players: —  |  Uptime: —  |  Database: —");
    private final JButton forgeButton = new JButton("FORGE");
    private final Map<String, ForgeHealthService.HealthState> observedHealthStates = new LinkedHashMap<>();
    private final Timer uiPulse = new Timer(1_000, event -> refreshScheduleCountdown());
    private final IntConsumer chatObservationListener = this::chatObservationChanged;
    private JSplitPane workspaceSplit;
    private JTabbedPane tabs;
    private ForgeHealthService.ForgeHealthSnapshot latestHealth;
    private List<ConsolePlayerSummary> latestPlayers = List.of();

    private ForgeAdminConsole() {
        super("ForgeMS Admin Console");
        initializeWindow();
        activityService.info("ForgeMS Admin Console started.");
        ChatObservationService.getInstance().addListener(chatObservationListener);
        uiPulse.start();
        refreshService.submit("initial console load", this::refreshInitialState);
        refreshService.start(this::refreshLiveStatus, REFRESH_INTERVAL_SECONDS);
    }

    public static void start() {
        if (!YamlConfig.config.server.USE_ADMIN_CONSOLE) {
            log.info("ForgeMS admin console is disabled in config");
            return;
        }
        if (GraphicsEnvironment.isHeadless()) {
            log.warn("ForgeMS admin console cannot start in a headless graphics environment");
            return;
        }

        ForgeAdminConsole existing = INSTANCE.get();
        if (existing != null) {
            SwingUtilities.invokeLater(existing::restoreWindow);
            return;
        }
        if (!LAUNCH_SCHEDULED.compareAndSet(false, true)) {
            return;
        }

        SwingUtilities.invokeLater(() -> {
            try {
                try {
                    UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
                } catch (Exception exception) {
                    log.debug("Could not apply the cross-platform Swing look and feel", exception);
                }
                ConsoleTheme.install();

                ForgeAdminConsole console = new ForgeAdminConsole();
                if (INSTANCE.compareAndSet(null, console)) {
                    console.setVisible(true);
                    log.info("ForgeMS admin console started");
                } else {
                    console.disposeConsole();
                }
            } catch (RuntimeException exception) {
                LAUNCH_SCHEDULED.set(false);
                log.error("ForgeMS admin console failed to initialize; the game server will continue", exception);
            }
        });
    }

    public static void stop() {
        ForgeAdminConsole console = INSTANCE.getAndSet(null);
        LAUNCH_SCHEDULED.set(false);
        if (console != null) {
            SwingUtilities.invokeLater(console::disposeConsole);
        }
    }

    private void initializeWindow() {
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        applyApplicationIcon();
        setMinimumSize(new Dimension(960, 640));
        setSize(1320, 820);
        setLocationByPlatform(true);
        setLayout(new BorderLayout());
        getContentPane().setBackground(ConsoleTheme.BACKGROUND);

        add(createHeader(), BorderLayout.NORTH);
        add(createWorkspace(), BorderLayout.CENTER);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                setState(Frame.ICONIFIED);
            }
        });
    }

    private void applyApplicationIcon() {
        try (InputStream input = ForgeAdminConsole.class.getResourceAsStream(
                "/forgems/forgems-app-icon.png")) {
            if (input == null) {
                log.warn("ForgeMS Admin Console icon resource is unavailable");
                return;
            }
            Image image = ImageIO.read(input);
            if (image == null) {
                log.warn("ForgeMS Admin Console icon resource could not be decoded");
                return;
            }
            setIconImage(image);
        } catch (IOException exception) {
            log.warn("ForgeMS Admin Console icon resource failed to load", exception);
        }
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(20, 0));
        header.setBackground(ConsoleTheme.HEADER);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, ConsoleTheme.FORGE_GOLD),
                BorderFactory.createEmptyBorder(14, 18, 14, 18)));

        JLabel title = new JLabel("ForgeMS Admin Console");
        title.setForeground(ConsoleTheme.FORGE_GOLD);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        header.add(title, BorderLayout.WEST);

        headerStatus.setForeground(ConsoleTheme.MUTED_TEXT);
        headerStatus.setHorizontalAlignment(SwingConstants.RIGHT);
        ConsoleTheme.styleButton(forgeButton, true);
        forgeButton.setToolTipText("Launch the configured local Kaentake client");
        forgeButton.addActionListener(event -> launchForge());
        JPanel statusActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        statusActions.setOpaque(false);
        statusActions.add(headerStatus);
        statusActions.add(forgeButton);
        header.add(statusActions, BorderLayout.EAST);
        return header;
    }

    private void launchForge() {
        activityService.action("Local Console", "FORGE launch requested.");
        refreshService.submit("FORGE client launch", () -> {
            ConsoleClientLaunchService.LaunchResult result = clientLaunchService.launch();
            SwingUtilities.invokeLater(() -> {
                if (result.success()) {
                    activityService.success(result.message());
                } else {
                    activityService.error(result.message());
                }
            });
        });
    }

    private JTabbedPane createTabs() {
        tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.addTab("Dashboard", dashboardPanel);
        tabs.addTab("Players", playersPanel);
        tabs.addTab("Chat Observation", chatObservationPanel);
        tabs.addTab("GM Scroller", itemForgePanel);
        tabs.addTab("Events", eventsPanel);
        tabs.addTab("Bosses", bossesPanel);
        tabs.addTab("Maps", mapsPanel);
        tabs.addTab("Moderation", moderationPanel);
        tabs.addTab("Admin Log", adminLogPanel);
        tabs.addTab("Winners Log", winnersLogPanel);
        tabs.addTab("Exchange Log", exchangeLogPanel);
        tabs.addTab("Server", serverPanel);
        ConsoleTheme.styleTabs(tabs);
        tabs.addChangeListener(event -> refreshSelectedTab());
        return tabs;
    }

    private JSplitPane createWorkspace() {
        JTabbedPane navigation = createTabs();
        workspaceSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, navigation, activityPanel);
        workspaceSplit.setResizeWeight(1.0);
        workspaceSplit.setContinuousLayout(true);
        workspaceSplit.setOneTouchExpandable(false);
        workspaceSplit.setDividerSize(6);
        ConsoleTheme.styleSplitPane(workspaceSplit);
        workspaceSplit.setDividerLocation(520);
        activityPanel.setCollapseListener(collapsed -> SwingUtilities.invokeLater(() ->
                workspaceSplit.setDividerLocation(collapsed
                        ? workspaceSplit.getMaximumDividerLocation()
                        : Math.max(300, workspaceSplit.getHeight() - 260))));
        return workspaceSplit;
    }

    /** Periodic lane: only genuinely live server/dashboard state is polled. */
    private void refreshLiveStatus() {
        try {
            ForgeHealthService.ForgeHealthSnapshot health = controller.dashboard();
            SwingUtilities.invokeLater(() -> {
                latestHealth = health;
                dashboardPanel.update(health);
                updateHeader(health);
                recordHealthTransitions(health);
                serverPanel.updateLiveState(health, controller.scheduledServerAction());
            });
        } catch (RuntimeException exception) {
            log.error("ForgeMS console dashboard refresh failed", exception);
            activityService.error("Dashboard refresh failed. See the server log.");
        }
    }

    /** One-time/on-demand lane: selectors and non-live tabs never rebuild on the timer. */
    private void refreshInitialState() {
        refreshStaticData();
        refreshPlayers();
        refreshRates();
        refreshBossStatuses();
    }

    private void refreshStaticData() {
        try {
            var staticData = controller.staticData();
            SwingUtilities.invokeLater(() -> mapsPanel.updateReferenceData(
                    staticData.maps(), staticData.channelIds()));
            activityService.success("Static console data ready: " + staticData.maps().size()
                    + " maps and channels " + staticData.channelIds() + " cached in memory.");
        } catch (RuntimeException exception) {
            log.error("ForgeMS console static data preload failed", exception);
            activityService.error("Static map catalog could not be loaded. See the server log.");
        }
    }

    private void refreshPlayers() {
        try {
            List<ConsolePlayerSummary> players = controller.onlinePlayers();
            SwingUtilities.invokeLater(() -> {
                latestPlayers = players;
                playersPanel.updatePlayers(players);
                chatObservationPanel.updatePlayers(players);
                itemForgePanel.updatePlayers(players);
                eventsPanel.updatePlayers(players);
                mapsPanel.updatePlayers(players);
                moderationPanel.updatePlayers(players);
                adminLogPanel.updatePlayers(players);
                winnersLogPanel.updatePlayers(players);
                exchangeLogPanel.updatePlayers(players);
                serverPanel.updatePlayers(players);
            });
        } catch (RuntimeException exception) {
            log.error("ForgeMS console player-list refresh failed", exception);
            activityService.error("Online player refresh failed. See the server log.");
        }
    }

    private void refreshRates() {
        try {
            EventRateService.RateSnapshot rates = controller.getCurrentRates();
            SwingUtilities.invokeLater(() -> eventsPanel.updateRates(rates));
        } catch (RuntimeException exception) {
            log.error("ForgeMS console event refresh failed", exception);
        }
    }

    private void refreshBossStatuses() {
        try {
            var permanent = controller.permanentBossStatuses();
            var fm = controller.fmBossRoomStatuses();
            SwingUtilities.invokeLater(() -> bossesPanel.updateStatuses(permanent, fm));
        } catch (RuntimeException exception) {
            log.error("ForgeMS console boss refresh failed", exception);
        }
    }

    private void refreshScheduleCountdown() {
        serverPanel.updateSchedule(controller.scheduledServerAction());
    }

    private void recordHealthTransitions(ForgeHealthService.ForgeHealthSnapshot health) {
        observeHealth("Database", health.database(), true);
        observeHealth("Ranking Service", health.rankingService(), false);
        observeHealth("Gold Leaf Progress Service", health.goldLeafTracking(), false);
        observeHealth("Rebirth System", health.rebirthTracking(), false);
        observeHealth("Belt Progression", health.beltProgression(), false);
        observeHealth("MSI Progression", health.msiProgression(), false);
        observeHealth("AutoRB", health.autoRebirth(), false);
        observeHealth("AutoGL", health.autoGoldLeaf(), false);
        observeHealth("Boss Service", health.bossService(), false);
        observeHealth("FM Boss-Spawner Service", health.fmBossSpawnerService(), false);
        observeHealth("X2 Event", health.x2Event(), false);
    }

    private void observeHealth(
            String name,
            ForgeHealthService.ComponentStatus status,
            boolean reportInitialSuccess
    ) {
        ForgeHealthService.HealthState previous = observedHealthStates.put(name, status.state());
        if (previous == status.state()) {
            return;
        }
        if (status.state() == ForgeHealthService.HealthState.OK) {
            if (previous != null || reportInitialSuccess) {
                activityService.success(name + (previous == null ? " connected." : " recovered."));
            }
        } else if (status.state() == ForgeHealthService.HealthState.ERROR) {
            activityService.error(name + " reported ERROR"
                    + (status.detail().isBlank() ? "." : ": " + status.detail()));
        } else if (previous != null) {
            activityService.warn(name + " is " + status.displayValue() + ".");
        }
    }

    private void updateHeader(ForgeHealthService.ForgeHealthSnapshot health) {
        headerStatus.setText("Server: " + (health.serverOnline() ? "ONLINE" : "OFFLINE")
                + "  |  Players: " + health.playersOnline()
                + "  |  Uptime: " + ForgeHealthService.formatUptime(health.uptimeMillis())
                + "  |  Database: " + health.database().displayValue());
        headerStatus.setForeground(health.database().state() == ForgeHealthService.HealthState.ERROR
                ? ConsoleTheme.BAD
                : ConsoleTheme.MUTED_TEXT);
    }

    private void refreshSelectedTab() {
        if (tabs == null) return;
        java.awt.Component selected = tabs.getSelectedComponent();
        if (selected == null || selected == dashboardPanel) return;

        int actorId = selected == playersPanel ? playersPanel.selectedActorId()
                : selected == chatObservationPanel ? chatObservationPanel.selectedActorId()
                : selected == adminLogPanel ? adminLogPanel.selectedActorId()
                : selected == exchangeLogPanel ? exchangeLogPanel.selectedActorId()
                : selected == moderationPanel ? moderationPanel.selectedActorId()
                : 0;
        int targetId = selected == playersPanel ? playersPanel.selectedTargetId() : 0;

        refreshService.submit("selected console tab refresh", () -> {
            if (selected == playersPanel) {
                refreshPlayers();
                if (actorId > 0 && targetId > 0) {
                    var details = controller.playerDetails(actorId, targetId);
                    var history = controller.playerActionHistory(actorId, targetId, 100);
                    SwingUtilities.invokeLater(() -> {
                        playersPanel.updateDetails(details);
                        playersPanel.updateActionHistory(history);
                    });
                }
            } else if (selected == chatObservationPanel) {
                refreshPlayers();
                if (actorId > 0) {
                    var snapshot = controller.chatObservationSnapshot(actorId);
                    SwingUtilities.invokeLater(() -> chatObservationPanel.updateObservation(snapshot));
                }
            } else if (selected == itemForgePanel) {
                refreshPlayers();
            } else if (selected == eventsPanel) {
                refreshPlayers();
                refreshRates();
            } else if (selected == bossesPanel) {
                refreshBossStatuses();
            } else if (selected == mapsPanel) {
                refreshPlayers();
            } else if (selected == moderationPanel) {
                refreshPlayers();
                if (actorId > 0) {
                    var history = controller.moderationActionHistory(actorId, 100);
                    SwingUtilities.invokeLater(() -> moderationPanel.updateActionHistory(history));
                }
            } else if (selected == adminLogPanel && actorId > 0) {
                var entries = controller.recentAdminActions(actorId, 500);
                SwingUtilities.invokeLater(() -> adminLogPanel.updateEntries(entries));
            } else if (selected == winnersLogPanel) {
                var winners = controller.recentEventWinners(250);
                SwingUtilities.invokeLater(() -> winnersLogPanel.updateEntries(winners));
            } else if (selected == exchangeLogPanel && actorId > 0) {
                var entries = controller.recentExchangeLogs(actorId, 500);
                SwingUtilities.invokeLater(() -> exchangeLogPanel.updateEntries(entries));
            } else if (selected == serverPanel) {
                refreshPlayers();
                refreshLiveStatus();
            }
        });
    }

    private void chatObservationChanged(int actorId) {
        var snapshot = controller.chatObservationSnapshot(actorId);
        SwingUtilities.invokeLater(() -> {
            if (chatObservationPanel.selectedActorId() == actorId) {
                chatObservationPanel.updateObservation(snapshot);
            }
        });
    }

    private void loadDetails(int actorId, int targetId) {
        refreshService.submit("player detail load", () -> {
            var details = controller.playerDetails(actorId, targetId);
            SwingUtilities.invokeLater(() -> playersPanel.updateDetails(details));
        });
    }

    private void loadPlayerActionHistory(int actorId, int targetId) {
        if (actorId < 1 || targetId < 1) {
            playersPanel.updateActionHistory(List.of());
            return;
        }
        refreshService.submit("player action history", () -> {
            var entries = controller.playerActionHistory(actorId, targetId, 100);
            SwingUtilities.invokeLater(() -> playersPanel.updateActionHistory(entries));
        });
    }

    private void loadModerationActionHistory(int actorId) {
        if (actorId < 1) {
            moderationPanel.updateActionHistory(List.of());
            return;
        }
        refreshService.submit("moderation action history", () -> {
            var entries = controller.moderationActionHistory(actorId, 100);
            SwingUtilities.invokeLater(() -> moderationPanel.updateActionHistory(entries));
        });
    }

    private void submitAction(String name, Supplier<ConsoleActionResult> action) {
        ThreadManager.getInstance().newTask(() -> {
            ConsoleActionResult result;
            try {
                result = action.get();
            } catch (RuntimeException exception) {
                log.error("ForgeMS console action {} failed", name, exception);
                activityService.error("Player action failed: " + name + ". See the server log.");
                result = ConsoleActionResult.failure("The action failed. See the server log for details.");
            }
            if (!result.success()) {
                activityService.warn("Player action rejected: " + result.message());
            }
            ConsoleActionResult finalResult = result;
            SwingUtilities.invokeLater(() -> playersPanel.showResult(finalResult));
        });
    }

    private void submitPanelAction(
            String name,
            Supplier<ConsoleActionResult> action,
            Consumer<ConsoleActionResult> resultConsumer
    ) {
        refreshService.submit(name, () -> {
            ConsoleActionResult result;
            try {
                result = action.get();
            } catch (RuntimeException exception) {
                log.error("ForgeMS console action {} failed", name, exception);
                activityService.error("Console action failed: " + name + ". See the server log.");
                result = ConsoleActionResult.failure("The action failed. See the server log for details.");
            }
            ConsoleActionResult finalResult = result;
            SwingUtilities.invokeLater(() -> resultConsumer.accept(finalResult));
        });
    }

    private void submitServerAction(String name, Supplier<ConsoleActionResult> action) {
        refreshService.submit(name, () -> {
            ConsoleActionResult result;
            try {
                result = action.get();
            } catch (RuntimeException exception) {
                log.error("ForgeMS console server action {} failed", name, exception);
                activityService.error("Server action failed: " + name + ". See the server log.");
                result = ConsoleActionResult.failure("The action failed. See the server log for details.");
            }
            ConsoleActionResult finalResult = result;
            SwingUtilities.invokeLater(() -> {
                serverPanel.updateSchedule(controller.scheduledServerAction());
                serverPanel.showResult(finalResult);
            });
        });
    }

    private void loadInventory(int actorId, int targetId) {
        refreshService.submit("inventory load", () -> {
            ConsoleInventorySnapshot snapshot = controller.inventory(actorId, targetId);
            SwingUtilities.invokeLater(() -> {
                if (snapshot.available()) {
                    playersPanel.showInventory(
                            this,
                            snapshot.playerName(),
                            snapshot.items(),
                            () -> loadInventory(actorId, targetId));
                } else {
                    playersPanel.showResult(ConsoleActionResult.failure(snapshot.message()));
                }
            });
        });
    }

    private void loadItemForgeInventory(int actorId) {
        refreshService.submit("Item Forge inventory load", () -> {
            ConsoleInventorySnapshot snapshot = controller.inventory(actorId, actorId);
            SwingUtilities.invokeLater(() -> itemForgePanel.updateInventory(snapshot));
        });
    }

    private void restoreWindow() {
        setState(Frame.NORMAL);
        setVisible(true);
        toFront();
        requestFocus();
    }

    private void disposeConsole() {
        uiPulse.stop();
        ChatObservationService.getInstance().removeListener(chatObservationListener);
        activityPanel.close();
        refreshService.close();
        dispose();
        log.info("ForgeMS admin console stopped");
    }

    private final class PlayerActions implements PlayersPanel.Actions {
        @Override
        public void refresh() {
            refreshService.submit("player refresh", ForgeAdminConsole.this::refreshPlayers);
        }

        @Override
        public void loadDetails(int actorId, int targetId) {
            ForgeAdminConsole.this.loadDetails(actorId, targetId);
        }

        @Override
        public void sendMessage(int actorId, int targetId, String message) {
            submitAction("send player message", () -> controller.sendMessage(actorId, targetId, message));
        }

        @Override
        public void warpStaffToPlayer(int actorId, int targetId) {
            submitAction("warp staff to player", () -> controller.warpStaffToPlayer(actorId, targetId));
        }

        @Override
        public void warpPlayerToStaff(int actorId, int targetId) {
            submitAction("warp player to staff", () -> controller.warpPlayerToStaff(actorId, targetId));
        }

        @Override
        public void warpPlayerToMap(int actorId, int targetId, int mapId) {
            submitAction("warp player to map", () -> controller.warpPlayerToMap(actorId, targetId, mapId));
        }

        @Override
        public void healPlayer(int actorId, int targetId) {
            submitAction("heal player", () -> controller.healPlayer(actorId, targetId));
        }

        @Override
        public void savePlayer(int actorId, int targetId) {
            submitAction("save player", () -> controller.savePlayer(actorId, targetId));
        }

        @Override
        public void viewInventory(int actorId, int targetId) {
            loadInventory(actorId, targetId);
        }

        @Override
        public void disconnectPlayer(int actorId, int targetId) {
            submitAction("disconnect stuck player", () -> controller.disconnectPlayer(actorId, targetId));
        }

        @Override
        public void actingStaffChanged(ConsolePlayerSummary actor) {
            activityService.info("Acting staff changed to " + actor.name() + ".");
            loadPlayerActionHistory(actor.characterId(), playersPanel.selectedTargetId());
        }

        @Override
        public void playerSelected(ConsolePlayerSummary actor, ConsolePlayerSummary target) {
            activityService.action(actor == null ? "Staff" : actor.name(),
                    "selected player " + target.name() + ".");
            loadPlayerActionHistory(actor == null ? -1 : actor.characterId(), target.characterId());
        }
    }

    private final class ChatActions implements ChatObservationPanel.Actions {
        @Override public void start(int actorId, ChatObservationService.ObservationTarget target,
                                    Set<ChatObservationService.ChatCategory> filters) {
            submitPanelAction("start chat observation",
                    () -> controller.startChatObservation(actorId, target, filters), result -> {
                        chatObservationPanel.showResult(result);
                        chatObservationPanel.updateObservation(controller.chatObservationSnapshot(actorId));
                    });
        }
        @Override public void stop(int actorId) {
            submitPanelAction("stop chat observation", () -> controller.stopChatObservation(actorId), result -> {
                chatObservationPanel.showResult(result);
                chatObservationPanel.updateObservation(controller.chatObservationSnapshot(actorId));
            });
        }
    }

    private final class ItemForgeActions implements ItemForgePanel.Actions {
        @Override public void loadInventory(int actorId) { loadItemForgeInventory(actorId); }
        @Override public void forge(int actorId, ItemForgeService.ForgeRequest request) {
            submitPanelAction("Item Forge", () -> controller.forgeItem(actorId, request), result -> {
                itemForgePanel.showResult(result);
                loadItemForgeInventory(actorId);
            });
        }
    }

    private final class EventActions implements EventsPanel.Actions {
        @Override public void setX2(int actorId, boolean enabled) {
            submitPanelAction("X2 event control", () -> controller.setX2Enabled(actorId, enabled), result -> {
                eventsPanel.showResult(result);
                eventsPanel.updateRates(controller.getCurrentRates());
            });
        }
        @Override public void startHostedEvent(
                int actorId,
                GmEventService.HostedEvent event,
                int playerLimit
        ) {
            submitPanelAction("start " + event.displayName(),
                    () -> controller.startHostedEvent(actorId, event, playerLimit),
                    eventsPanel::showResult);
        }
        @Override public void stopHostedEvent(int actorId) {
            submitPanelAction("stop hosted event",
                    () -> controller.stopHostedEvent(actorId),
                    eventsPanel::showResult);
        }
    }

    private final class MapActions implements MapsPanel.Actions {
        @Override public void execute(int actorId, int world, int channel, int mapId,
                                      ConsoleMapService.MapAction action) {
            submitPanelAction("map " + action, () -> controller.executeMapAction(
                    actorId, world, channel, mapId, action), result -> {
                mapsPanel.showResult(result);
                refreshService.submit("map actor refresh", ForgeAdminConsole.this::refreshPlayers);
            });
        }

        @Override public void refreshPlayers() {
            refreshService.submit("map staff refresh", ForgeAdminConsole.this::refreshPlayers);
        }
    }

    private final class BossActions implements BossesPanel.Actions {
        @Override public void refresh() {
            refreshService.submit("boss status refresh", ForgeAdminConsole.this::refreshBossStatuses);
        }
    }

    private final class ModerationActions implements ModerationPanel.Actions {
        @Override public void execute(int actorId, int targetId,
                                      ConsoleModerationService.ModerationAction action,
                                      String reason, int jailMinutes) {
            submitPanelAction("moderation " + action, () -> controller.executeModerationAction(
                    actorId, targetId, action, reason, jailMinutes), result -> {
                moderationPanel.showResult(result);
                loadModerationActionHistory(actorId);
                refreshService.submit("moderation player refresh", ForgeAdminConsole.this::refreshPlayers);
            });
        }

        @Override public void selectionChanged(int actorId, int targetId) {
            loadModerationActionHistory(actorId);
        }
    }

    private final class AdminLogActions implements AdminLogPanel.Actions {
        @Override public void refresh(int actorId) {
            refreshService.submit("Admin Log refresh", () -> {
                var entries = controller.recentAdminActions(actorId, 500);
                SwingUtilities.invokeLater(() -> adminLogPanel.updateEntries(entries));
            });
        }
    }

    private final class WinnerActions implements WinnersLogPanel.Actions {
        @Override public void record(int actorId, String eventType, List<String> winners, List<String> rewards) {
            EventWinnerService.EventWinnerDraft draft = new EventWinnerService.EventWinnerDraft(
                    eventType, winners, rewards);
            submitPanelAction("record event winners", () -> controller.recordEventWinners(actorId, draft), result -> {
                winnersLogPanel.showResult(result);
                refreshService.submit("Winners Log refresh", () -> {
                    var entries = controller.recentEventWinners(250);
                    SwingUtilities.invokeLater(() -> winnersLogPanel.updateEntries(entries));
                });
            });
        }
    }

    private final class ExchangeLogActions implements ExchangeLogPanel.Actions {
        @Override public void refresh(int actorId) {
            refreshService.submit("Exchange Log refresh", () -> {
                var entries = controller.recentExchangeLogs(actorId, 500);
                SwingUtilities.invokeLater(() -> exchangeLogPanel.updateEntries(entries));
            });
        }
    }

    private final class ServerActions implements ServerPanel.Actions {
        @Override
        public void shutdownNow(int actorId) {
            submitServerAction("immediate shutdown", () -> controller.shutdownNow(actorId));
        }

        @Override
        public void scheduleShutdown(int actorId, int minutes) {
            submitServerAction("scheduled shutdown", () -> controller.scheduleShutdown(actorId, minutes));
        }

        @Override
        public void scheduleRestart(int actorId, int minutes) {
            submitServerAction("scheduled restart", () -> controller.scheduleRestart(actorId, minutes));
        }

        @Override
        public void cancelScheduledAction(int actorId) {
            submitServerAction("cancel scheduled server action",
                    () -> controller.cancelScheduledServerAction(actorId));
        }

        @Override
        public void actingStaffChanged(ConsolePlayerSummary actor) {
            activityService.info("Server controls acting staff changed to " + actor.name() + ".");
        }

        @Override
        public boolean automaticRestartSupported() {
            return controller.automaticProcessRestartSupported();
        }
    }
}

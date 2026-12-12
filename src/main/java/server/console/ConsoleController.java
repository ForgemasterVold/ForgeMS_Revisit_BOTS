package server.console;

import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;
import server.console.model.ConsoleInventorySnapshot;
import server.console.model.ConsolePlayerDetails;
import server.console.model.ConsolePlayerSummary;
import server.console.model.ConsoleInventoryItem;
import server.console.service.ChatObservationService;
import server.console.service.ConsolePlayerService;
import server.console.service.ConsoleBossService;
import server.console.service.ConsoleMapService;
import server.console.service.ConsoleModerationService;
import server.console.service.ConsoleServerControlService;
import server.console.service.ConsoleStaticDataService;
import server.console.service.EventRateService;
import server.console.service.EventWinnerService;
import server.console.service.ExchangeLogService;
import server.console.service.ItemForgeService;
import database.exchange.ExchangeLogDao.ExchangeRow;
import service.ForgeHealthService;
import service.GmEventService;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.time.Duration;

/** Thin controller boundary between Swing panels and authoritative ForgeMS services. */
public final class ConsoleController {
    private final ForgeHealthService healthService;
    private final ConsolePlayerService playerService;
    private final ConsoleAuditService auditService = ConsoleAuditService.getInstance();
    private final ChatObservationService chatObservationService = ChatObservationService.getInstance();
    private final EventRateService eventRateService = EventRateService.getInstance();
    private final ItemForgeService itemForgeService = ItemForgeService.getInstance();
    private final EventWinnerService eventWinnerService = EventWinnerService.getInstance();
    private final ExchangeLogService exchangeLogService = ExchangeLogService.getInstance();
    private final ConsoleBossService bossService = ConsoleBossService.getInstance();
    private final ConsoleMapService mapService = ConsoleMapService.getInstance();
    private final ConsoleModerationService moderationService = ConsoleModerationService.getInstance();
    private final ConsoleServerControlService serverControlService = ConsoleServerControlService.getInstance();
    private final ConsoleStaticDataService staticDataService = ConsoleStaticDataService.getInstance();

    public ConsoleController() {
        this(ForgeHealthService.getInstance(), new ConsolePlayerService());
    }

    ConsoleController(ForgeHealthService healthService, ConsolePlayerService playerService) {
        this.healthService = healthService;
        this.playerService = playerService;
    }

    public ForgeHealthService.ForgeHealthSnapshot dashboard() {
        return healthService.snapshot();
    }

    public ForgeHealthService.ForgeHealthSnapshot getServerHealth() {
        return dashboard();
    }

    public List<ConsolePlayerSummary> onlinePlayers() {
        return playerService.listOnlinePlayers();
    }

    public List<ConsolePlayerSummary> getOnlinePlayers() {
        return onlinePlayers();
    }

    public Optional<ConsolePlayerDetails> playerDetails(int actorId, int targetId) {
        return playerService.loadDetails(actorId, targetId);
    }

    public Optional<ConsolePlayerDetails> getPlayerSnapshot(int actorId, int targetId) {
        return playerDetails(actorId, targetId);
    }

    public Optional<ConsolePlayerDetails> getPlayerSnapshot(ConsoleActor actor, int targetId) {
        return playerService.loadDetails(actor, targetId);
    }

    public ConsoleInventorySnapshot inventory(int actorId, int targetId) {
        return playerService.loadInventory(actorId, targetId);
    }

    public ConsoleInventorySnapshot inventory(ConsoleActor actor, int targetId) {
        return playerService.loadInventory(actor, targetId);
    }

    public ConsoleActionResult sendMessage(int actorId, int targetId, String message) {
        return playerService.sendMessage(actorId, targetId, message);
    }

    public ConsoleActionResult sendMessage(ConsoleActor actor, int targetId, String message) {
        return playerService.sendMessage(actor, targetId, message);
    }

    public ConsoleActionResult warpStaffToPlayer(int actorId, int targetId) {
        return playerService.warpStaffToPlayer(actorId, targetId);
    }

    public ConsoleActionResult warpStaffToPlayer(ConsoleActor actor, int targetId) {
        return playerService.warpStaffToPlayer(actor, targetId);
    }

    public ConsoleActionResult warpPlayerToMap(int actorId, int targetId, int mapId) {
        return playerService.warpPlayerToMap(actorId, targetId, mapId);
    }

    public ConsoleActionResult warpPlayerToMap(ConsoleActor actor, int targetId, int mapId) {
        return playerService.warpPlayerToMap(actor, targetId, mapId);
    }

    public ConsoleActionResult warpPlayerToStaff(ConsoleActor actor, int targetId) {
        return playerService.warpPlayerToStaff(actor, targetId);
    }

    public ConsoleActionResult warpPlayerToStaff(int actorId, int targetId) {
        return actor(actorId)
                .map(actor -> playerService.warpPlayerToStaff(actor, targetId))
                .orElseGet(ConsoleController::offlineActor);
    }

    public ConsoleActionResult healPlayer(int actorId, int targetId) {
        return playerService.healPlayer(actorId, targetId);
    }

    public ConsoleActionResult healPlayer(ConsoleActor actor, int targetId) {
        return playerService.healPlayer(actor, targetId);
    }

    public ConsoleActionResult savePlayer(int actorId, int targetId) {
        return playerService.savePlayer(actorId, targetId);
    }

    public ConsoleActionResult savePlayer(ConsoleActor actor, int targetId) {
        return playerService.savePlayer(actor, targetId);
    }

    public ConsoleActionResult disconnectPlayer(int actorId, int targetId) {
        return playerService.disconnectPlayer(actorId, targetId);
    }

    public ConsoleActionResult startChatObservation(
            int actorId,
            ChatObservationService.ObservationTarget target,
            Set<ChatObservationService.ChatCategory> categories
    ) {
        return actor(actorId)
                .map(actor -> chatObservationService.startObservation(actor, target, categories))
                .orElseGet(ConsoleController::offlineActor);
    }

    public ConsoleActionResult stopChatObservation(int actorId) {
        return actor(actorId)
                .map(chatObservationService::stopObservation)
                .orElseGet(ConsoleController::offlineActor);
    }

    public ChatObservationService.ObservationSnapshot chatObservationSnapshot(int actorId) {
        return chatObservationService.snapshot(actorId);
    }

    public ConsoleActionResult setX2Enabled(int actorId, boolean enabled) {
        return actor(actorId)
                .map(actor -> eventRateService.setX2Enabled(actor, enabled))
                .orElseGet(ConsoleController::offlineActor);
    }

    public ConsoleActionResult startHostedEvent(
            int actorId,
            GmEventService.HostedEvent event,
            int playerLimit
    ) {
        return actor(actorId)
                .map(actor -> eventRateService.startHostedEvent(actor, event, playerLimit))
                .orElseGet(ConsoleController::offlineActor);
    }

    public ConsoleActionResult stopHostedEvent(int actorId) {
        return actor(actorId)
                .map(eventRateService::stopHostedEvent)
                .orElseGet(ConsoleController::offlineActor);
    }

    public ConsoleActionResult forgeItem(int actorId, ItemForgeService.ForgeRequest request) {
        return actor(actorId)
                .map(actor -> itemForgeService.forge(actor, request))
                .orElseGet(ConsoleController::offlineActor);
    }

    public List<ConsoleInventoryItem> compatibleForgeScrolls(
            ConsoleActor actor, int targetId, short equipmentSlot
    ) {
        return itemForgeService.compatibleScrolls(actor, targetId, equipmentSlot);
    }

    public ConsoleActionResult recordEventWinners(int actorId, EventWinnerService.EventWinnerDraft draft) {
        return actor(actorId)
                .map(actor -> eventWinnerService.recordEvent(actor, draft))
                .orElseGet(ConsoleController::offlineActor);
    }

    public List<EventWinnerService.EventWinnerRecord> recentEventWinners(int limit) {
        return eventWinnerService.recentEvents(limit);
    }

    public List<ConsoleBossService.BossChannelStatus> permanentBossStatuses() {
        return bossService.permanentBossStatuses();
    }

    public List<ConsoleBossService.FmBossRoomStatus> fmBossRoomStatuses() {
        return bossService.fmBossRoomStatuses();
    }

    public List<ConsoleMapService.MapChoice> loadedMaps() {
        return mapService.loadedMaps();
    }

    public List<ConsoleStaticDataService.MapReference> mapCatalog() {
        return staticDataService.maps();
    }

    public ConsoleStaticDataService.StaticDataSnapshot staticData() {
        return staticDataService.loadOnce();
    }

    public ConsoleActionResult executeMapAction(
            int actorId, int worldId, int channelId, int mapId, ConsoleMapService.MapAction action
    ) {
        return actor(actorId)
                .map(actor -> mapService.execute(actor, worldId, channelId, mapId, action))
                .orElseGet(ConsoleController::offlineActor);
    }

    public ConsoleActionResult executeModerationAction(
            int actorId, int targetId, ConsoleModerationService.ModerationAction action,
            String reason, int jailMinutes
    ) {
        return actor(actorId)
                .map(actor -> moderationService.execute(actor, targetId, action, reason, jailMinutes))
                .orElseGet(ConsoleController::offlineActor);
    }

    public List<ConsoleModerationService.ModerationHistoryEntry> moderationHistory(int actorId, int targetId, int limit) {
        Optional<ConsoleActor> actor = actor(actorId);
        if (actor.isEmpty() || !ConsolePermissions.canViewModeration(actor.get())) {
            return List.of();
        }
        return moderationService.recentHistory(targetId, limit);
    }

    public List<ConsoleAuditService.AuditEntry> playerActionHistory(
            int actorId, int targetId, int limit
    ) {
        Optional<ConsoleActor> actor = actor(actorId);
        if (actor.isEmpty() || !ConsolePermissions.canViewPlayers(actor.get()) || targetId < 1) {
            return List.of();
        }
        return recentAuditWindow(limit).stream()
                .filter(entry -> entry.targetId() == targetId)
                .limit(safeHistoryLimit(limit))
                .toList();
    }

    public List<ConsoleAuditService.AuditEntry> moderationActionHistory(int actorId, int limit) {
        Optional<ConsoleActor> actor = actor(actorId);
        if (actor.isEmpty() || !ConsolePermissions.canViewModeration(actor.get())) {
            return List.of();
        }
        return recentAuditWindow(limit).stream()
                .filter(ConsoleController::isModerationAudit)
                .limit(safeHistoryLimit(limit))
                .toList();
    }

    public List<ExchangeRow> recentExchangeLogs(int actorId, int limit) {
        Optional<ConsoleActor> actor = actor(actorId);
        if (actor.isEmpty() || !ConsolePermissions.canViewExchangeLogs(actor.get())) {
            return List.of();
        }
        return exchangeLogService.recent(limit);
    }

    public List<ConsoleAuditService.AuditEntry> recentAdminActions(int actorId, int limit) {
        Optional<ConsoleActor> actor = actor(actorId);
        if (actor.isEmpty() || !ConsolePermissions.canViewAdminLogs(actor.get())) {
            return List.of();
        }
        return auditService.recentEntries(limit);
    }

    public EventRateService.RateSnapshot getCurrentRates() {
        return eventRateService.snapshot();
    }

    public ChatObservationService.Availability getChatObservationAvailability() {
        return chatObservationService.availability();
    }

    public ItemForgeService.Availability getItemForgeAvailability() {
        return itemForgeService.availability();
    }

    public EventWinnerService.PersistenceStatus getWinnerPersistenceStatus() {
        return eventWinnerService.persistenceStatus();
    }

    public ConsoleAuditService.PersistenceStatus getAuditPersistenceStatus() {
        return auditService.persistenceStatus();
    }

    public List<ConsoleAuditService.AuditEntry> getRecentAdminActions(int limit) {
        return auditService.recentEntries(limit);
    }

    public ConsoleActionResult shutdownNow(int actorId) {
        return actor(actorId)
                .map(serverControlService::shutdownNow)
                .orElseGet(ConsoleController::offlineActor);
    }

    public ConsoleActionResult scheduleShutdown(int actorId, int minutes) {
        return actor(actorId)
                .map(actor -> serverControlService.scheduleShutdown(actor, Duration.ofMinutes(minutes)))
                .orElseGet(ConsoleController::offlineActor);
    }

    public ConsoleActionResult scheduleRestart(int actorId, int minutes) {
        return actor(actorId)
                .map(actor -> serverControlService.scheduleRestart(actor, Duration.ofMinutes(minutes)))
                .orElseGet(ConsoleController::offlineActor);
    }

    public ConsoleActionResult cancelScheduledServerAction(int actorId) {
        return actor(actorId)
                .map(serverControlService::cancelScheduledAction)
                .orElseGet(ConsoleController::offlineActor);
    }

    public ConsoleServerControlService.ScheduledActionSnapshot scheduledServerAction() {
        return serverControlService.snapshot();
    }

    public boolean automaticProcessRestartSupported() {
        return serverControlService.automaticProcessRestartSupported();
    }

    private Optional<ConsoleActor> actor(int actorId) {
        return playerService.resolveOnlineActor(actorId);
    }

    private List<ConsoleAuditService.AuditEntry> recentAuditWindow(int requestedLimit) {
        int limit = safeHistoryLimit(requestedLimit);
        int searchWindow = Math.min(1_000, Math.max(limit, limit * 5));
        return auditService.recentEntries(searchWindow);
    }

    private static int safeHistoryLimit(int requestedLimit) {
        return Math.max(1, Math.min(200, requestedLimit));
    }

    private static boolean isModerationAudit(ConsoleAuditService.AuditEntry entry) {
        String action = entry.actionType();
        return action.startsWith("CONSOLE_MODERATION_")
                || action.equals("CONSOLE_DISCONNECT_PLAYER")
                || action.startsWith("CONSOLE_CHAT_OBSERVATION_");
    }

    private static ConsoleActionResult offlineActor() {
        return ConsoleActionResult.failure("The selected acting staff member is no longer online.");
    }
}

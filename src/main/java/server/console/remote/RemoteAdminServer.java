package server.console.remote;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import config.YamlConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.ThreadManager;
import server.console.ConsoleController;
import server.console.ConsolePermissions;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;
import server.console.service.ChatObservationService;
import server.console.service.ConsoleMapService;
import server.console.service.ConsoleModerationService;
import server.console.model.ConsolePlayerDetails;
import server.console.service.EventWinnerService;
import server.console.service.ItemForgeService;
import client.inventory.InventoryType;
import service.ForgeHealthService;
import service.GmEventService;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.List;
import java.util.Set;
import java.util.EnumSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** Authenticated HTTP(S) transport into the existing ForgeMS console controller. */
public final class RemoteAdminServer implements AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(RemoteAdminServer.class);
    private static final AtomicReference<RemoteAdminServer> INSTANCE = new AtomicReference<>();
    private static final String API_PREFIX = "/api/v1/";
    private static final int MAX_REQUEST_BYTES = 16 * 1024;
    private static final int MAX_AUTH_FAILURES = 5;
    private static final long AUTH_WINDOW_MILLIS = Duration.ofMinutes(1).toMillis();
    private static final long AUTH_BLOCK_MILLIS = Duration.ofMinutes(5).toMillis();

    private final HttpServer httpServer;
    private final ExecutorService executor;
    private final RemoteAdminAuthenticator authenticator;
    private final RemoteAdminSessionVerifier sessionVerifier;
    private final ConsoleController controller;
    private final Gson gson = new GsonBuilder().disableHtmlEscaping().create();
    private final Map<String, AuthFailureWindow> authFailures = new ConcurrentHashMap<>();

    private RemoteAdminServer(
            HttpServer httpServer,
            RemoteAdminAuthenticator authenticator,
            RemoteAdminSessionVerifier sessionVerifier,
            ConsoleController controller
    ) {
        this.httpServer = httpServer;
        this.authenticator = authenticator;
        this.sessionVerifier = sessionVerifier;
        this.controller = controller;
        this.executor = Executors.newFixedThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable, "forgems-remote-admin-api");
            thread.setDaemon(true);
            return thread;
        });
        httpServer.setExecutor(executor);
        httpServer.createContext(API_PREFIX, this::handle);
    }

    public static void startIfEnabled() {
        if (!YamlConfig.config.server.USE_REMOTE_ADMIN_API) {
            log.info("ForgeMS remote admin API is disabled");
            return;
        }
        if (INSTANCE.get() != null) {
            return;
        }
        try {
            Configuration configuration = Configuration.fromCurrentEnvironment();
            RemoteAdminAuthenticator authenticator = RemoteAdminAuthenticator.fromEnvironment();
            RemoteAdminServer server = create(configuration, authenticator, new ConsoleController());
            if (INSTANCE.compareAndSet(null, server)) {
                server.httpServer.start();
                log.info("ForgeMS remote admin API listening on {}://{}:{} for {} configured staff identities",
                        configuration.requireTls() ? "https" : "http",
                        configuration.bindAddress(),
                        server.port(),
                        authenticator.configuredUserCount());
            } else {
                server.close();
            }
        } catch (Exception exception) {
            log.error("ForgeMS remote admin API failed to start; the game server will continue", exception);
        }
    }

    public static void stopIfRunning() {
        RemoteAdminServer server = INSTANCE.getAndSet(null);
        if (server != null) {
            server.close();
        }
    }

    static RemoteAdminServer createForTest(
            RemoteAdminAuthenticator authenticator,
            ConsoleController controller
    ) throws IOException {
        return createForTest(authenticator, controller,
                (actor, ignored) -> RemoteAdminSessionVerifier.Verification.approved(actor, "Test GM session verified."));
    }

    static RemoteAdminServer createForTest(
            RemoteAdminAuthenticator authenticator,
            ConsoleController controller,
            RemoteAdminSessionVerifier sessionVerifier
    ) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        return new RemoteAdminServer(server, authenticator, sessionVerifier, controller);
    }

    static RemoteAdminServer create(
            Configuration configuration,
            RemoteAdminAuthenticator authenticator,
            ConsoleController controller
    ) throws Exception {
        InetAddress address = InetAddress.getByName(configuration.bindAddress());
        InetSocketAddress socketAddress = new InetSocketAddress(address, configuration.port());
        HttpServer server;
        if (configuration.requireTls()) {
            HttpsServer httpsServer = HttpsServer.create(socketAddress, 0);
            httpsServer.setHttpsConfigurator(new HttpsConfigurator(createSslContext(configuration)));
            server = httpsServer;
        } else {
            if (!address.isLoopbackAddress()) {
                throw new IllegalArgumentException("Plain HTTP remote admin API may only bind to loopback");
            }
            server = HttpServer.create(socketAddress, 0);
        }
        return new RemoteAdminServer(server, authenticator, RemoteAdminSessionVerifier.liveServer(), controller);
    }

    void startForTest() {
        httpServer.start();
    }

    int port() {
        return httpServer.getAddress().getPort();
    }

    private void handle(HttpExchange exchange) throws IOException {
        addSecurityHeaders(exchange);
        String remoteAddress = exchange.getRemoteAddress().getAddress().getHostAddress();
        if (isBlocked(remoteAddress)) {
            send(exchange, 429, new ErrorResponse("Too many failed authentication attempts. Try again later."));
            return;
        }

        Optional<ConsoleActor> authenticated = authenticate(exchange);
        if (authenticated.isEmpty()) {
            registerAuthFailure(remoteAddress);
            exchange.getResponseHeaders().set("WWW-Authenticate", "Bearer realm=\"ForgeMS Admin Console\"");
            send(exchange, 401, new ErrorResponse("Authentication failed."));
            return;
        }
        authFailures.remove(remoteAddress);

        try {
            RemoteAdminSessionVerifier.Verification verification =
                    sessionVerifier.verify(authenticated.get(), remoteAddress);
            route(exchange, authenticated.get(), verification);
        } catch (ForbiddenException exception) {
            send(exchange, 403, new ErrorResponse(exception.getMessage()));
        } catch (BadRequestException exception) {
            send(exchange, 400, new ErrorResponse(exception.getMessage()));
        } catch (Exception exception) {
            log.error("Remote admin request failed: {} {}", exchange.getRequestMethod(), exchange.getRequestURI(), exception);
            send(exchange, 500, new ErrorResponse("The server could not complete the request."));
        } finally {
            exchange.close();
        }
    }

    private void route(
            HttpExchange exchange,
            ConsoleActor configuredActor,
            RemoteAdminSessionVerifier.Verification verification
    ) throws Exception {
        String method = exchange.getRequestMethod();
        String relative = exchange.getRequestURI().getPath().substring(API_PREFIX.length());
        String[] segments = relative.isBlank() ? new String[0] : relative.split("/");

        if (method.equals("GET") && Arrays.equals(segments, new String[]{"session"})) {
            send(exchange, 200, session(configuredActor, verification));
            return;
        }
        if (!verification.verified()) {
            throw new ForbiddenException("Console locked: " + verification.detail());
        }
        ConsoleActor actor = verification.actor();
        if (method.equals("GET") && Arrays.equals(segments, new String[]{"dashboard"})) {
            require(ConsolePermissions.canViewConsole(actor));
            send(exchange, 200, dashboard());
            return;
        }
        if (method.equals("GET") && Arrays.equals(segments, new String[]{"players"})) {
            require(ConsolePermissions.canViewPlayers(actor));
            send(exchange, 200, controller.getOnlinePlayers());
            return;
        }
        if (segments.length >= 2 && segments[0].equals("players")) {
            int targetId = parsePositive(segments[1], "player ID");
            if (method.equals("GET") && segments.length == 2) {
                require(ConsolePermissions.canViewPlayerInfo(actor));
                var details = controller.getPlayerSnapshot(actor, targetId);
                if (details.isEmpty()) {
                    send(exchange, 404, new ErrorResponse("The player is no longer online."));
                } else {
                    send(exchange, 200, details.get());
                }
                return;
            }
            if (method.equals("GET") && segments.length == 3 && segments[2].equals("inventory")) {
                require(ConsolePermissions.canViewPlayerInfo(actor));
                send(exchange, 200, controller.inventory(actor, targetId));
                return;
            }
            if (method.equals("POST") && segments.length == 3) {
                ConsoleActionResult result = switch (segments[2]) {
                    case "message" -> {
                        MessageRequest request = readBody(exchange, MessageRequest.class);
                        yield runServerAction(() -> controller.sendMessage(actor, targetId, request.message()));
                    }
                    case "warp" -> {
                        WarpRequest request = readBody(exchange, WarpRequest.class);
                        yield runServerAction(() -> controller.warpPlayerToMap(actor, targetId, request.mapId()));
                    }
                    case "warp-staff" -> runServerAction(() -> controller.warpStaffToPlayer(actor, targetId));
                    case "warp-to-staff" -> runServerAction(() -> controller.warpPlayerToStaff(actor, targetId));
                    case "heal" -> runServerAction(() -> controller.healPlayer(actor, targetId));
                    case "save" -> runServerAction(() -> controller.savePlayer(actor, targetId));
                    case "disconnect" -> runServerAction(() -> controller.disconnectPlayer(
                            actor.characterId(), targetId));
                    default -> null;
                };
                if (result != null) {
                    send(exchange, 200, result);
                    return;
                }
            }
        }
        if (method.equals("GET") && Arrays.equals(segments, new String[]{"chat"})) {
            require(ConsolePermissions.canObserveChat(actor));
            var snapshot = controller.chatObservationSnapshot(actor.characterId());
            ChatTargetResponse target = snapshot.target() == null ? null : new ChatTargetResponse(
                    snapshot.target().type().name(), snapshot.target().numericId(),
                    snapshot.target().playerName());
            List<ChatMessageResponse> messages = snapshot.messages().stream()
                    .map(message -> new ChatMessageResponse(message.timestamp().toString(),
                            message.category().name(), message.senderName(), message.recipientName(),
                            message.channel(), message.mapId(), message.message())).toList();
            send(exchange, 200, new ChatSnapshotResponse(snapshot.active(), target,
                    snapshot.categories().stream().map(Enum::name).toList(), messages));
            return;
        }
        if (method.equals("POST") && Arrays.equals(segments, new String[]{"chat", "start"})) {
            require(ConsolePermissions.canObserveChat(actor));
            ChatObservationRequest request = readBody(exchange, ChatObservationRequest.class);
            ChatObservationService.TargetType type = enumValue(
                    ChatObservationService.TargetType.class, request.targetType(), "chat target type");
            ChatObservationService.ObservationTarget target = type == ChatObservationService.TargetType.PLAYER
                    ? new ChatObservationService.ObservationTarget(type, 0, request.target())
                    : new ChatObservationService.ObservationTarget(type,
                    parsePositiveOrZero(request.target(), "chat target ID"), "");
            Set<ChatObservationService.ChatCategory> categories = EnumSet.noneOf(
                    ChatObservationService.ChatCategory.class);
            if (request.categories() != null) request.categories().forEach(category -> categories.add(
                    enumValue(ChatObservationService.ChatCategory.class, category, "chat category")));
            send(exchange, 200, runServerAction(() -> controller.startChatObservation(
                    actor.characterId(), target, categories)));
            return;
        }
        if (method.equals("POST") && Arrays.equals(segments, new String[]{"chat", "stop"})) {
            require(ConsolePermissions.canObserveChat(actor));
            send(exchange, 200, runServerAction(() -> controller.stopChatObservation(actor.characterId())));
            return;
        }
        if (method.equals("POST") && Arrays.equals(segments, new String[]{"events", "x2"})) {
            require(ConsolePermissions.canControlEvents(actor));
            ToggleRequest request = readBody(exchange, ToggleRequest.class);
            send(exchange, 200, runServerAction(() -> controller.setX2Enabled(
                    actor.characterId(), request.enabled())));
            return;
        }
        if (method.equals("POST") && Arrays.equals(segments, new String[]{"events", "start"})) {
            require(ConsolePermissions.canControlEvents(actor));
            HostedEventRequest request = readBody(exchange, HostedEventRequest.class);
            GmEventService.HostedEvent event = enumValue(
                    GmEventService.HostedEvent.class, request.event(), "hosted event");
            send(exchange, 200, runServerAction(() -> controller.startHostedEvent(
                    actor.characterId(), event, request.playerLimit())));
            return;
        }
        if (method.equals("POST") && Arrays.equals(segments, new String[]{"events", "stop"})) {
            require(ConsolePermissions.canControlEvents(actor));
            send(exchange, 200, runServerAction(() -> controller.stopHostedEvent(actor.characterId())));
            return;
        }
        if (method.equals("POST") && Arrays.equals(segments, new String[]{"item-forge"})) {
            require(ConsolePermissions.canUseItemForge(actor));
            ItemForgeRequest request = readBody(exchange, ItemForgeRequest.class);
            ItemForgeService.ForgeRequest forgeRequest = new ItemForgeService.ForgeRequest(
                    request.targetCharacterId(), InventoryType.EQUIP, request.equipmentSlot(),
                    InventoryType.USE, request.scrollSlot(), request.applications());
            send(exchange, 200, runServerAction(() -> controller.forgeItem(actor.characterId(), forgeRequest)));
            return;
        }
        if (method.equals("GET") && segments.length == 4
                && segments[0].equals("scrolling-forge") && segments[3].equals("scrolls")) {
            require(ConsolePermissions.canUseItemForge(actor));
            int targetId = parsePositive(segments[1], "target player ID");
            int rawSlot = parsePositive(segments[2], "equipment slot");
            if (rawSlot > Short.MAX_VALUE) {
                throw new BadRequestException("Equipment slot is invalid.");
            }
            send(exchange, 200, controller.compatibleForgeScrolls(actor, targetId, (short) rawSlot));
            return;
        }
        if (method.equals("GET") && Arrays.equals(segments, new String[]{"bosses"})) {
            require(ConsolePermissions.canViewConsole(actor));
            send(exchange, 200, new BossesResponse(
                    controller.permanentBossStatuses(), controller.fmBossRoomStatuses()));
            return;
        }
        if (method.equals("GET") && Arrays.equals(segments, new String[]{"maps"})) {
            require(ConsolePermissions.canViewConsole(actor));
            send(exchange, 200, controller.loadedMaps());
            return;
        }
        if (method.equals("GET") && Arrays.equals(segments, new String[]{"map-catalog"})) {
            require(ConsolePermissions.canViewConsole(actor));
            send(exchange, 200, controller.mapCatalog());
            return;
        }
        if (method.equals("POST") && Arrays.equals(segments, new String[]{"maps", "action"})) {
            require(ConsolePermissions.canManageMaps(actor));
            MapActionRequest request = readBody(exchange, MapActionRequest.class);
            ConsoleMapService.MapAction action = enumValue(
                    ConsoleMapService.MapAction.class, request.action(), "map action");
            send(exchange, 200, runServerAction(() -> controller.executeMapAction(
                    actor.characterId(), request.world(), request.channel(), request.mapId(), action)));
            return;
        }
        if (method.equals("POST") && Arrays.equals(segments, new String[]{"moderation"})) {
            require(ConsolePermissions.canViewModeration(actor));
            ModerationRequest request = readBody(exchange, ModerationRequest.class);
            ConsoleModerationService.ModerationAction action = enumValue(
                    ConsoleModerationService.ModerationAction.class, request.action(), "moderation action");
            send(exchange, 200, runServerAction(() -> controller.executeModerationAction(
                    actor.characterId(), request.targetId(), action, request.reason(), request.jailMinutes())));
            return;
        }
        if (method.equals("GET") && segments.length == 2 && segments[0].equals("moderation")) {
            require(ConsolePermissions.canViewModeration(actor));
            int targetId = parsePositive(segments[1], "moderation target ID");
            List<ConsoleModerationService.ModerationHistoryEntry> rows =
                    controller.moderationHistory(actor.characterId(), targetId, 200);
            send(exchange, 200, rows.stream().map(row -> new ModerationHistoryResponse(
                    row.timestamp().toString(), row.actorName(), row.actorGmLevel(), row.targetName(),
                    row.category(), row.actionType(), row.reason(), row.result(), row.durationMinutes())).toList());
            return;
        }
        if (method.equals("GET") && Arrays.equals(segments, new String[]{"admin-log"})) {
            require(ConsolePermissions.canViewAdminLogs(actor));
            List<AdminLogResponse> rows = controller.recentAdminActions(actor.characterId(), 500).stream()
                    .map(row -> new AdminLogResponse(row.timestamp().toString(), row.actorName(),
                            row.actorGmLevel(), row.actionType(), row.targetName(), row.details())).toList();
            send(exchange, 200, rows);
            return;
        }
        if (method.equals("GET") && Arrays.equals(segments, new String[]{"winners"})) {
            require(ConsolePermissions.canViewConsole(actor));
            List<WinnerResponse> rows = controller.recentEventWinners(500).stream()
                    .map(row -> new WinnerResponse(row.timestamp().toString(), row.hostingGmName(),
                            row.eventType(), row.winners(), row.rewards())).toList();
            send(exchange, 200, rows);
            return;
        }
        if (method.equals("POST") && Arrays.equals(segments, new String[]{"winners"})) {
            require(ConsolePermissions.canControlEvents(actor));
            WinnerRequest request = readBody(exchange, WinnerRequest.class);
            EventWinnerService.EventWinnerDraft draft = new EventWinnerService.EventWinnerDraft(
                    request.eventType(), request.winners(), request.rewards());
            send(exchange, 200, runServerAction(() -> controller.recordEventWinners(
                    actor.characterId(), draft)));
            return;
        }
        if (method.equals("GET") && Arrays.equals(segments, new String[]{"exchange-log"})) {
            require(ConsolePermissions.canViewExchangeLogs(actor));
            List<ExchangeResponse> rows = controller.recentExchangeLogs(actor.characterId(), 500).stream()
                    .map(row -> new ExchangeResponse(row.timestamp().toString(), row.type(), row.actorAName(),
                            row.actorBName(), row.actorAMesos(), row.actorBMesos(), row.summary(),
                            row.items().stream().map(item -> new ExchangeItemResponse(item.direction(),
                                    item.itemId(), item.itemName(), item.quantity(), item.details())).toList()))
                    .toList();
            send(exchange, 200, rows);
            return;
        }
        if (method.equals("GET") && Arrays.equals(segments, new String[]{"server", "schedule"})) {
            require(ConsolePermissions.canManageServer(actor));
            var schedule = controller.scheduledServerAction();
            send(exchange, 200, new ServerScheduleResponse(schedule.scheduled(),
                    schedule.type() == null ? "" : schedule.type().name(), schedule.actorName(),
                    schedule.executeAt() == null ? "" : schedule.executeAt().toString(),
                    schedule.remainingSeconds(), schedule.finalizing()));
            return;
        }
        if (method.equals("POST") && segments.length == 2 && segments[0].equals("server")) {
            require(ConsolePermissions.canManageServer(actor));
            DelayRequest request = segments[1].equals("shutdown-now")
                    ? new DelayRequest(0) : readBody(exchange, DelayRequest.class);
            ConsoleActionResult result = switch (segments[1]) {
                case "shutdown-now" -> runServerAction(() -> controller.shutdownNow(actor.characterId()));
                case "shutdown" -> runServerAction(() -> controller.scheduleShutdown(
                        actor.characterId(), request.minutes()));
                case "restart" -> runServerAction(() -> controller.scheduleRestart(
                        actor.characterId(), request.minutes()));
                case "cancel" -> runServerAction(() -> controller.cancelScheduledServerAction(
                        actor.characterId()));
                default -> null;
            };
            if (result != null) { send(exchange, 200, result); return; }
        }
        send(exchange, 404, new ErrorResponse("Endpoint not found."));
    }

    private SessionResponse session(
            ConsoleActor configuredActor,
            RemoteAdminSessionVerifier.Verification verification
    ) {
        ConsoleActor actor = verification.verified() ? verification.actor() : configuredActor;
        Optional<ConsolePlayerDetails> actorDetails = verification.verified()
                ? controller.getPlayerSnapshot(actor, actor.characterId())
                : Optional.empty();
        Map<String, Boolean> capabilities = new LinkedHashMap<>();
        capabilities.put("viewPlayers", verification.verified() && ConsolePermissions.canViewPlayers(actor));
        capabilities.put("observeChat", verification.verified() && ConsolePermissions.canObserveChat(actor));
        capabilities.put("warp", verification.verified() && ConsolePermissions.canWarp(actor));
        capabilities.put("heal", verification.verified() && ConsolePermissions.canHealPlayers(actor));
        capabilities.put("savePlayers", verification.verified() && ConsolePermissions.canSavePlayers(actor));
        capabilities.put("itemForge", verification.verified() && ConsolePermissions.canUseItemForge(actor));
        capabilities.put("events", verification.verified() && ConsolePermissions.canControlEvents(actor));
        capabilities.put("bosses", verification.verified() && ConsolePermissions.canControlBosses(actor));
        capabilities.put("maps", verification.verified() && ConsolePermissions.canManageMaps(actor));
        capabilities.put("moderation", verification.verified() && ConsolePermissions.canViewModeration(actor));
        capabilities.put("adminLogs", verification.verified() && ConsolePermissions.canViewAdminLogs(actor));
        capabilities.put("exchangeLogs", verification.verified() && ConsolePermissions.canViewExchangeLogs(actor));
        capabilities.put("server", verification.verified() && ConsolePermissions.canManageServer(actor));
        return new SessionResponse(
                actor.name(),
                actor.characterId(),
                verification.verified() ? actor.gmLevel() : 0,
                verification.verified(),
                verification.detail(),
                actorDetails.map(ConsolePlayerDetails::channel).orElse(0),
                actorDetails.map(ConsolePlayerDetails::mapId).orElse(-1),
                actorDetails.map(ConsolePlayerDetails::mapName).orElse("Unavailable"),
                capabilities);
    }

    private DashboardResponse dashboard() {
        ForgeHealthService.ForgeHealthSnapshot health = controller.getServerHealth();
        Map<String, StatusResponse> services = new LinkedHashMap<>();
        services.put("database", status(health.database()));
        services.put("ranking", status(health.rankingService()));
        services.put("goldLeaf", status(health.goldLeafTracking()));
        services.put("rebirth", status(health.rebirthTracking()));
        services.put("beltProgression", status(health.beltProgression()));
        services.put("msiProgression", status(health.msiProgression()));
        services.put("autoRebirth", status(health.autoRebirth()));
        services.put("autoGoldLeaf", status(health.autoGoldLeaf()));
        services.put("bosses", status(health.bossService()));
        services.put("fmBossSpawner", status(health.fmBossSpawnerService()));
        services.put("x2Event", status(health.x2Event()));
        return new DashboardResponse(
                health.serverOnline(),
                health.playersOnline(),
                ForgeHealthService.formatUptime(health.uptimeMillis()),
                health.baseExpRate(),
                health.effectiveExpRate(),
                health.baseMesoRate(),
                health.effectiveMesoRate(),
                services);
    }

    private static StatusResponse status(ForgeHealthService.ComponentStatus status) {
        return new StatusResponse(status.displayValue(), status.detail());
    }

    private Optional<ConsoleActor> authenticate(HttpExchange exchange) {
        String authorization = exchange.getRequestHeaders().getFirst("Authorization");
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return Optional.empty();
        }
        return authenticator.authenticate(authorization.substring(7).trim());
    }

    private boolean isBlocked(String address) {
        AuthFailureWindow window = authFailures.get(address);
        if (window == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (window.blockedUntilMillis() > now) {
            return true;
        }
        if (now - window.startedAtMillis() > AUTH_WINDOW_MILLIS) {
            authFailures.remove(address, window);
        }
        return false;
    }

    private void registerAuthFailure(String address) {
        long now = System.currentTimeMillis();
        authFailures.compute(address, (ignored, existing) -> {
            int failures = existing == null || now - existing.startedAtMillis() > AUTH_WINDOW_MILLIS
                    ? 1
                    : existing.failures() + 1;
            long started = existing == null || now - existing.startedAtMillis() > AUTH_WINDOW_MILLIS
                    ? now
                    : existing.startedAtMillis();
            long blockedUntil = failures >= MAX_AUTH_FAILURES ? now + AUTH_BLOCK_MILLIS : 0;
            return new AuthFailureWindow(started, failures, blockedUntil);
        });
    }

    private <T> T readBody(HttpExchange exchange, Class<T> type) throws IOException {
        int declaredLength = parseContentLength(exchange.getRequestHeaders().getFirst("Content-Length"));
        if (declaredLength > MAX_REQUEST_BYTES) {
            throw new BadRequestException("Request body is too large.");
        }
        byte[] bytes;
        try (InputStream input = exchange.getRequestBody()) {
            bytes = input.readNBytes(MAX_REQUEST_BYTES + 1);
        }
        if (bytes.length > MAX_REQUEST_BYTES) {
            throw new BadRequestException("Request body is too large.");
        }
        try {
            T value = gson.fromJson(new String(bytes, StandardCharsets.UTF_8), type);
            if (value == null) {
                throw new BadRequestException("A JSON request body is required.");
            }
            return value;
        } catch (JsonParseException exception) {
            throw new BadRequestException("The JSON request body is invalid.");
        }
    }

    private ConsoleActionResult runServerAction(Supplier<ConsoleActionResult> action) throws Exception {
        CompletableFuture<ConsoleActionResult> result = new CompletableFuture<>();
        ThreadManager.getInstance().newTask(() -> {
            try {
                result.complete(action.get());
            } catch (RuntimeException exception) {
                result.completeExceptionally(exception);
            }
        });
        return result.get(10, TimeUnit.SECONDS);
    }

    private void send(HttpExchange exchange, int statusCode, Object value) throws IOException {
        byte[] body = gson.toJson(value).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }

    private static void addSecurityHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("Pragma", "no-cache");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
    }

    private static void require(boolean allowed) {
        if (!allowed) {
            throw new ForbiddenException("This staff identity does not have permission for that operation.");
        }
    }

    private static int parsePositive(String value, String field) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 1) {
                throw new NumberFormatException();
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new BadRequestException("Invalid " + field + ".");
        }
    }

    private static int parsePositiveOrZero(String value, String field) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 0) throw new NumberFormatException();
            return parsed;
        } catch (NumberFormatException exception) {
            throw new BadRequestException("Invalid " + field + ".");
        }
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String value, String field) {
        try {
            return Enum.valueOf(type, value == null ? "" : value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Invalid " + field + ".");
        }
    }

    private static int parseContentLength(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new BadRequestException("Invalid Content-Length header.");
        }
    }

    private static SSLContext createSslContext(Configuration configuration) throws Exception {
        char[] password = configuration.keyStorePassword();
        try (InputStream input = Files.newInputStream(Path.of(configuration.keyStorePath()))) {
            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            keyStore.load(input, password);
            KeyManagerFactory keyManagers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            keyManagers.init(keyStore, password);
            TrustManagerFactory trustManagers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trustManagers.init(keyStore);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(keyManagers.getKeyManagers(), trustManagers.getTrustManagers(), new SecureRandom());
            return context;
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    @Override
    public void close() {
        httpServer.stop(1);
        executor.shutdownNow();
        log.info("ForgeMS remote admin API stopped");
    }

    record Configuration(
            String bindAddress,
            int port,
            boolean requireTls,
            String keyStorePath,
            char[] keyStorePassword
    ) {
        private static final String KEYSTORE_PATH_ENV = "FORGEMS_ADMIN_API_KEYSTORE";
        private static final String KEYSTORE_PASSWORD_ENV = "FORGEMS_ADMIN_API_KEYSTORE_PASSWORD";

        Configuration {
            bindAddress = bindAddress == null || bindAddress.isBlank() ? "127.0.0.1" : bindAddress.trim();
            if (port < 1 || port > 65_535) {
                throw new IllegalArgumentException("Remote admin API port is invalid");
            }
            keyStorePath = keyStorePath == null ? "" : keyStorePath.trim();
            keyStorePassword = keyStorePassword == null ? new char[0] : keyStorePassword.clone();
            if (requireTls && (keyStorePath.isBlank() || keyStorePassword.length == 0)) {
                throw new IllegalArgumentException(
                        "TLS requires " + KEYSTORE_PATH_ENV + " and " + KEYSTORE_PASSWORD_ENV);
            }
        }

        static Configuration fromCurrentEnvironment() {
            return new Configuration(
                    YamlConfig.config.server.REMOTE_ADMIN_API_BIND,
                    YamlConfig.config.server.REMOTE_ADMIN_API_PORT,
                    YamlConfig.config.server.REMOTE_ADMIN_API_REQUIRE_TLS,
                    System.getenv(KEYSTORE_PATH_ENV),
                    Optional.ofNullable(System.getenv(KEYSTORE_PASSWORD_ENV)).orElse("").toCharArray());
        }

        @Override
        public char[] keyStorePassword() {
            return keyStorePassword.clone();
        }
    }

    private record AuthFailureWindow(long startedAtMillis, int failures, long blockedUntilMillis) {
    }

    private record MessageRequest(String message) {
    }

    private record WarpRequest(int mapId) {
    }

    private record ChatObservationRequest(String targetType, String target, List<String> categories) {}
    private record ChatTargetResponse(String type, int numericId, String playerName) {}
    private record ChatMessageResponse(String timestamp, String category, String senderName,
                                       String recipientName, int channel, int mapId, String message) {}
    private record ChatSnapshotResponse(boolean active, ChatTargetResponse target,
                                        List<String> categories, List<ChatMessageResponse> messages) {}
    private record ToggleRequest(boolean enabled) {}
    private record HostedEventRequest(String event, int playerLimit) {}
    private record ItemForgeRequest(int targetCharacterId, short equipmentSlot,
                                    short scrollSlot, int applications) {}
    private record MapActionRequest(int world, int channel, int mapId, String action) {}
    private record ModerationRequest(int targetId, String action, String reason, int jailMinutes) {}
    private record ModerationHistoryResponse(String timestamp, String actorName, int actorGmLevel,
                                             String targetName, String category, String actionType,
                                             String reason, String result, int durationMinutes) {}
    private record WinnerRequest(String eventType, List<String> winners, List<String> rewards) {}
    private record DelayRequest(int minutes) {}

    private record BossesResponse(
            List<server.console.service.ConsoleBossService.BossChannelStatus> permanent,
            List<server.console.service.ConsoleBossService.FmBossRoomStatus> fmRooms) {}
    private record AdminLogResponse(String timestamp, String actorName, int actorGmLevel,
                                    String actionType, String targetName, String details) {}
    private record WinnerResponse(String timestamp, String hostingGmName, String eventType,
                                  List<String> winners, List<String> rewards) {}
    private record ExchangeItemResponse(String direction, int itemId, String itemName,
                                        int quantity, String details) {}
    private record ExchangeResponse(String timestamp, String type, String actorAName,
                                    String actorBName, long actorAMesos, long actorBMesos,
                                    String summary, List<ExchangeItemResponse> items) {}
    private record ServerScheduleResponse(boolean scheduled, String type, String actorName,
                                          String executeAt, long remainingSeconds, boolean finalizing) {}

    private record ErrorResponse(String error) {
    }

    private record StatusResponse(String state, String detail) {
    }

    private record DashboardResponse(
            boolean serverOnline,
            int playersOnline,
            String uptime,
            int baseExpRate,
            int effectiveExpRate,
            int baseMesoRate,
            int effectiveMesoRate,
            Map<String, StatusResponse> services
    ) {
    }

    private record SessionResponse(
            String name,
            int characterId,
            int gmLevel,
            boolean gameSessionVerified,
            String verificationDetail,
            int channel,
            int mapId,
            String mapName,
            Map<String, Boolean> capabilities
    ) {
    }

    private static final class BadRequestException extends RuntimeException {
        private BadRequestException(String message) {
            super(message);
        }
    }

    private static final class ForbiddenException extends RuntimeException {
        private ForbiddenException(String message) {
            super(message);
        }
    }
}

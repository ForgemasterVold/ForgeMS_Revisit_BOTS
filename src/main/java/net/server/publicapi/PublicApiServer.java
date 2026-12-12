package net.server.publicapi;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import config.YamlConfig;
import model.publicapi.PublicCharacterProfile;
import model.publicapi.PublicCharacterSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/** GET-only player-facing API. This server has no route into the Admin Console. */
public final class PublicApiServer implements AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(PublicApiServer.class);
    private static final AtomicReference<PublicApiServer> INSTANCE = new AtomicReference<>();
    private static final Set<String> RANKING_TYPES = Set.of("rebirths", "goldleaves", "level", "fame");
    private static final int DEFAULT_RANKING_LIMIT = 50;
    private static final int MAX_RANKING_LIMIT = 100;
    private static final int DEFAULT_CHARACTER_BROWSE_LIMIT = 100;
    private static final int MAX_CHARACTER_BROWSE_LIMIT = 100;
    private static final int MAX_REQUESTS_PER_MINUTE = 180;
    private static final long RATE_WINDOW_MILLIS = Duration.ofMinutes(1).toMillis();

    private final HttpServer httpServer;
    private final ExecutorService executor;
    private final PublicApiDataProvider dataProvider;
    private final Gson gson = new GsonBuilder().disableHtmlEscaping().create();
    private final Map<String, RequestWindow> requestWindows = new ConcurrentHashMap<>();
    private final String allowedOrigin;

    private PublicApiServer(HttpServer httpServer, PublicApiDataProvider dataProvider, String allowedOrigin) {
        this.httpServer = httpServer;
        this.dataProvider = dataProvider;
        this.allowedOrigin = allowedOrigin == null || allowedOrigin.isBlank() ? "*" : allowedOrigin.trim();
        this.executor = Executors.newFixedThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable, "forgems-public-api");
            thread.setDaemon(true);
            return thread;
        });
        httpServer.setExecutor(executor);
        httpServer.createContext("/", this::handle);
    }

    public static void startIfEnabled() {
        if (!YamlConfig.config.server.USE_PUBLIC_API) {
            log.info("ForgeMS public API is disabled");
            return;
        }
        if (INSTANCE.get() != null) {
            return;
        }
        try {
            Configuration configuration = Configuration.fromCurrentConfig();
            PublicApiServer server = create(configuration, new ForgePublicDataProvider());
            if (INSTANCE.compareAndSet(null, server)) {
                server.httpServer.start();
                log.info("ForgeMS read-only public API listening on http://{}:{}",
                        configuration.bindAddress(), server.port());
            } else {
                server.close();
            }
        } catch (Exception exception) {
            log.error("ForgeMS public API failed to start; the game server will continue", exception);
        }
    }

    public static void stopIfRunning() {
        PublicApiServer server = INSTANCE.getAndSet(null);
        if (server != null) {
            server.close();
        }
    }

    static PublicApiServer createForTest(PublicApiDataProvider dataProvider) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        return new PublicApiServer(server, dataProvider, "*");
    }

    private static PublicApiServer create(Configuration configuration, PublicApiDataProvider provider)
            throws IOException {
        InetAddress address = InetAddress.getByName(configuration.bindAddress());
        HttpServer server = HttpServer.create(new InetSocketAddress(address, configuration.port()), 0);
        return new PublicApiServer(server, provider, configuration.allowedOrigin());
    }

    void startForTest() {
        httpServer.start();
    }

    int port() {
        return httpServer.getAddress().getPort();
    }

    private void handle(HttpExchange exchange) throws IOException {
        addHeaders(exchange);
        if (exchange.getRequestMethod().equals("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }
        if (!exchange.getRequestMethod().equals("GET")) {
            exchange.getResponseHeaders().set("Allow", "GET, OPTIONS");
            send(exchange, 405, new ErrorResponse("Only GET requests are supported."));
            return;
        }

        String remoteAddress = exchange.getRemoteAddress().getAddress().getHostAddress();
        if (!allowRequest(remoteAddress)) {
            send(exchange, 429, new ErrorResponse("Too many requests. Try again shortly."));
            return;
        }

        try {
            route(exchange);
        } catch (BadRequestException exception) {
            send(exchange, 400, new ErrorResponse(exception.getMessage()));
        } catch (IllegalArgumentException exception) {
            send(exchange, 404, new ErrorResponse("Public resource not found."));
        } catch (Exception exception) {
            log.error("Public API request failed: {} {}", exchange.getRequestMethod(), exchange.getRequestURI(), exception);
            send(exchange, 503, new ErrorResponse("ForgeMS public data is temporarily unavailable."));
        } finally {
            exchange.close();
        }
    }

    private void route(HttpExchange exchange) throws IOException {
        String path = normalizePath(exchange.getRequestURI().getPath());
        String[] segments = path.equals("/") ? new String[0] : path.substring(1).split("/");

        if (Arrays.equals(segments, new String[]{"status"})) {
            setCache(exchange, 5);
            send(exchange, 200, dataProvider.status());
            return;
        }
        if (segments.length == 2 && segments[0].equals("rankings") && RANKING_TYPES.contains(segments[1])) {
            int limit = rankingLimit(parseQuery(exchange.getRequestURI().getRawQuery()).get("limit"));
            setCache(exchange, 30);
            send(exchange, 200, new RankingsResponse(segments[1], dataProvider.rankings(segments[1], limit)));
            return;
        }
        if (Arrays.equals(segments, new String[]{"characters", "search"})) {
            String name = Optional.ofNullable(parseQuery(exchange.getRequestURI().getRawQuery()).get("name"))
                    .orElse("").trim();
            validateCharacterName(name);
            Optional<PublicCharacterProfile> character = dataProvider.findCharacter(name);
            if (character.isEmpty()) {
                send(exchange, 404, new ErrorResponse("Character not found."));
                return;
            }
            setCache(exchange, 15);
            send(exchange, 200, character.orElseThrow());
            return;
        }
        if (Arrays.equals(segments, new String[]{"characters", "browse"})) {
            Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());
            String group = characterGroup(query.get("group"));
            int limit = characterBrowseLimit(query.get("limit"));
            setCache(exchange, 15);
            send(exchange, 200,
                    new CharacterBrowseResponse(group, dataProvider.browseCharacters(group, limit)));
            return;
        }
        if (segments.length == 3 && segments[0].equals("items") && segments[2].equals("drops")) {
            int itemId = itemId(segments[1]);
            setCache(exchange, 30);
            send(exchange, 200, new ItemDropsResponse(itemId, dataProvider.itemDropSources(itemId)));
            return;
        }
        if (Arrays.equals(segments, new String[]{"patch", "manifest"})) {
            setCache(exchange, 30);
            send(exchange, 200, dataProvider.patchManifest());
            return;
        }
        if (Arrays.equals(segments, new String[]{"downloads", "client"})) {
            setCache(exchange, 60);
            send(exchange, 200, dataProvider.clientDownload());
            return;
        }
        send(exchange, 404, new ErrorResponse("Public resource not found."));
    }

    private static String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return "/";
        }
        return path.length() > 1 && path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }

    private static int rankingLimit(String rawLimit) {
        if (rawLimit == null || rawLimit.isBlank()) {
            return DEFAULT_RANKING_LIMIT;
        }
        try {
            int parsed = Integer.parseInt(rawLimit);
            if (parsed < 1 || parsed > MAX_RANKING_LIMIT) {
                throw new BadRequestException("Ranking limit must be between 1 and " + MAX_RANKING_LIMIT + ".");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new BadRequestException("Ranking limit must be a number.");
        }
    }

    private static void validateCharacterName(String name) {
        if (name.isBlank() || name.length() > 13 || name.chars().anyMatch(Character::isISOControl)) {
            throw new BadRequestException("Character name must contain 1 to 13 visible characters.");
        }
    }

    private static String characterGroup(String rawGroup) {
        String group = Optional.ofNullable(rawGroup).orElse("").trim().toUpperCase(java.util.Locale.ROOT);
        if (group.equals("OTHER")) {
            return group;
        }
        if (group.length() == 1 && group.charAt(0) >= 'A' && group.charAt(0) <= 'Z') {
            return group;
        }
        throw new BadRequestException("Character group must be A-Z or OTHER.");
    }

    private static int characterBrowseLimit(String rawLimit) {
        if (rawLimit == null || rawLimit.isBlank()) {
            return DEFAULT_CHARACTER_BROWSE_LIMIT;
        }
        try {
            int parsed = Integer.parseInt(rawLimit);
            if (parsed < 1 || parsed > MAX_CHARACTER_BROWSE_LIMIT) {
                throw new BadRequestException(
                        "Character browse limit must be between 1 and " + MAX_CHARACTER_BROWSE_LIMIT + ".");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new BadRequestException("Character browse limit must be a number.");
        }
    }

    private static int itemId(String rawItemId) {
        try {
            int parsed = Integer.parseInt(rawItemId);
            if (parsed < 1 || parsed > 99_999_999) {
                throw new BadRequestException("Item ID is outside the supported range.");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new BadRequestException("Item ID must be a number.");
        }
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> values = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return values;
        }
        for (String part : rawQuery.split("&")) {
            String[] pair = part.split("=", 2);
            String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
            String value = pair.length == 2 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "";
            values.putIfAbsent(key, value);
        }
        return values;
    }

    private boolean allowRequest(String address) {
        long now = System.currentTimeMillis();
        RequestWindow updated = requestWindows.compute(address, (ignored, current) -> {
            if (current == null || now - current.startedAtMillis() >= RATE_WINDOW_MILLIS) {
                return new RequestWindow(now, 1);
            }
            return new RequestWindow(current.startedAtMillis(), current.requests() + 1);
        });
        return updated.requests() <= MAX_REQUESTS_PER_MINUTE;
    }

    private void addHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", allowedOrigin);
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Referrer-Policy", "no-referrer");
    }

    private static void setCache(HttpExchange exchange, int seconds) {
        exchange.getResponseHeaders().set("Cache-Control", "public, max-age=" + seconds);
    }

    private void send(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] payload = gson.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, payload.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(payload);
        }
    }

    @Override
    public void close() {
        httpServer.stop(1);
        executor.shutdownNow();
        log.info("ForgeMS public API stopped");
    }

    record Configuration(String bindAddress, int port, String allowedOrigin) {
        Configuration {
            bindAddress = bindAddress == null || bindAddress.isBlank() ? "127.0.0.1" : bindAddress.trim();
            if (port < 1 || port > 65_535) {
                throw new IllegalArgumentException("Public API port is invalid");
            }
            allowedOrigin = allowedOrigin == null || allowedOrigin.isBlank() ? "*" : allowedOrigin.trim();
        }

        static Configuration fromCurrentConfig() {
            return new Configuration(
                    YamlConfig.config.server.PUBLIC_API_BIND,
                    YamlConfig.config.server.PUBLIC_API_PORT,
                    YamlConfig.config.server.PUBLIC_API_ALLOWED_ORIGIN);
        }
    }

    private record RankingsResponse(String type, java.util.List<model.publicapi.PublicRankingEntry> entries) {
    }

    private record CharacterBrowseResponse(String group, java.util.List<PublicCharacterSummary> characters) {
    }

    private record ItemDropsResponse(
            int itemId,
            java.util.List<model.publicapi.PublicItemDropSource> sources
    ) {
    }

    private record ErrorResponse(String error) {
    }

    private record RequestWindow(long startedAtMillis, int requests) {
    }

    private static final class BadRequestException extends RuntimeException {
        private BadRequestException(String message) {
            super(message);
        }
    }
}

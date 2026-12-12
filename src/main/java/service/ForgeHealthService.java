package service;

import config.YamlConfig;
import net.server.Server;
import net.server.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.maps.boss.ForgeBossEncounter;
import server.maps.fmboss.ForgeFmBossSpawnerService;
import server.maps.fm.ForgeMainFmServiceNpc;
import server.console.service.EventRateService;
import tools.DatabaseConnection;

import java.sql.Connection;
import java.time.Duration;
import java.nio.file.Files;
import java.nio.file.Path;

/** Shared ForgeMS health/status provider for !forgecheck and administrative UIs. */
public final class ForgeHealthService {
    private static final Logger log = LoggerFactory.getLogger(ForgeHealthService.class);
    private static final ForgeHealthService INSTANCE = new ForgeHealthService();
    private static final long DEPENDENCY_CHECK_CACHE_MILLIS = 30_000;

    private volatile DependencyHealth cachedDependencyHealth;

    private ForgeHealthService() {
    }

    public static ForgeHealthService getInstance() {
        return INSTANCE;
    }

    public ForgeHealthSnapshot snapshot() {
        Server server = Server.getInstance();
        DependencyHealth dependencies = dependencyHealth();
        EventRateService.RateSnapshot rates = EventRateService.getInstance().snapshot();

        return new ForgeHealthSnapshot(
                server.isOnline(),
                countOnlinePlayers(server),
                Math.max(0, System.currentTimeMillis() - Server.uptime),
                rates.baseExpRate(),
                rates.effectiveExpRate(),
                rates.baseMesoRate(),
                rates.effectiveMesoRate(),
                dependencies.database(),
                dependencies.rankingService(),
                dependencies.goldLeafTracking(),
                dependencies.rebirthTracking(),
                dependencies.beltProgression(),
                dependencies.msiProgression(),
                autoRebirthStatus(dependencies.rebirthTracking()),
                autoGoldLeafStatus(dependencies.goldLeafTracking()),
                dependencies.bossService(),
                dependencies.fmBossSpawnerService(),
                new ComponentStatus(HealthState.OK,
                        rates.x2Enabled() ? "ENABLED" : "DISABLED"));
    }

    public static String formatUptime(long uptimeMillis) {
        Duration uptime = Duration.ofMillis(Math.max(0, uptimeMillis));
        String clock = "%02d:%02d:%02d".formatted(
                uptime.toHoursPart(), uptime.toMinutesPart(), uptime.toSecondsPart());
        return uptime.toDays() == 0 ? clock : uptime.toDays() + "d " + clock;
    }

    private DependencyHealth dependencyHealth() {
        long now = System.currentTimeMillis();
        DependencyHealth current = cachedDependencyHealth;
        if (current != null && now - current.checkedAtMillis() < DEPENDENCY_CHECK_CACHE_MILLIS) {
            return current;
        }

        synchronized (this) {
            current = cachedDependencyHealth;
            if (current != null && now - current.checkedAtMillis() < DEPENDENCY_CHECK_CACHE_MILLIS) {
                return current;
            }

            ComponentStatus database = check("database", () -> {
                try (Connection connection = DatabaseConnection.getConnection()) {
                    return connection.isValid(2)
                            ? ComponentStatus.ok()
                            : ComponentStatus.error("Connection validation failed");
                }
            });
            boolean databaseAvailable = database.state() == HealthState.OK;
            ComponentStatus ranking = databaseAvailable
                    ? check("ranking service", () -> {
                        RankingService.getInstance().getTopByLevel(1);
                        return ComponentStatus.ok();
                    })
                    : ComponentStatus.unavailable("Database unavailable");
            ComponentStatus goldLeaf = databaseAvailable
                    ? check("Gold Leaf tracking", () -> {
                        GoldLeafProgressService.getInstance();
                        RankingService.getInstance().getTopByLifetimeGoldLeavesEarned(1);
                        return ComponentStatus.ok();
                    })
                    : ComponentStatus.unavailable("Database unavailable");
            ComponentStatus rebirth = !YamlConfig.config.server.USE_REBIRTH_SYSTEM
                    ? ComponentStatus.disabled("Rebirth system disabled in config")
                    : databaseAvailable
                    ? check("rebirth tracking", () -> {
                        RankingService.getInstance().getTopByRebirths(1);
                        return ComponentStatus.ok();
                    })
                    : ComponentStatus.unavailable("Database unavailable");
            ComponentStatus belt = progressionScriptStatus(ForgeMainFmServiceNpc.BELT_EXCHANGE);
            ComponentStatus msi = progressionScriptStatus(ForgeMainFmServiceNpc.MSI_EXCHANGE);
            ComponentStatus boss = check("boss service", () -> ForgeBossEncounter.values().length == 0
                    ? ComponentStatus.unavailable("No permanent boss encounters are configured")
                    : ComponentStatus.ok());
            ComponentStatus fmBossSpawner = check("FM boss-spawner service", () ->
                    ForgeFmBossSpawnerService.bossRoomIds().isEmpty()
                            || ForgeFmBossSpawnerService.bosses().isEmpty()
                            ? ComponentStatus.unavailable("No FM boss rooms or bosses are configured")
                            : ComponentStatus.ok());

            current = new DependencyHealth(
                    now, database, ranking, goldLeaf, rebirth, belt, msi, boss, fmBossSpawner);
            cachedDependencyHealth = current;
            return current;
        }
    }

    private static ComponentStatus check(String name, CheckedStatusSupplier supplier) {
        try {
            return supplier.get();
        } catch (Exception exception) {
            log.error("ForgeMS {} check failed", name, exception);
            return ComponentStatus.error(exception.getClass().getSimpleName());
        }
    }

    private static int countOnlinePlayers(Server server) {
        int count = 0;
        for (World world : server.getWorlds()) {
            count += world.getPlayerStorage().getSize();
        }
        return count;
    }

    private static ComponentStatus progressionScriptStatus(ForgeMainFmServiceNpc serviceNpc) {
        return check(serviceNpc.serviceName(), () -> {
            Path script = Path.of("scripts", "npc", serviceNpc.scriptName() + ".js");
            return Files.isRegularFile(script)
                    ? ComponentStatus.ok()
                    : ComponentStatus.unavailable("Missing NPC script " + script);
        });
    }

    private static ComponentStatus autoRebirthStatus(ComponentStatus rebirthTracking) {
        if (!YamlConfig.config.server.USE_REBIRTH_SYSTEM || !YamlConfig.config.server.USE_AUTO_REBIRTH) {
            return ComponentStatus.disabled("AutoRB disabled in config");
        }
        return rebirthTracking.state() == HealthState.OK
                ? ComponentStatus.ok()
                : ComponentStatus.unavailable("Rebirth tracking unavailable");
    }

    private static ComponentStatus autoGoldLeafStatus(ComponentStatus goldLeafTracking) {
        if (!YamlConfig.config.server.USE_AUTO_GOLD_LEAF) {
            return ComponentStatus.disabled("AutoGL disabled in config");
        }
        return goldLeafTracking.state() == HealthState.OK
                ? ComponentStatus.ok()
                : ComponentStatus.unavailable("Gold Leaf tracking unavailable");
    }

    public enum HealthState {
        OK,
        DISABLED,
        NOT_IMPLEMENTED,
        UNAVAILABLE,
        ERROR
    }

    public record ComponentStatus(HealthState state, String detail) {
        public ComponentStatus {
            if (state == null) {
                throw new IllegalArgumentException("Health state is required");
            }
            detail = detail == null ? "" : detail;
        }

        public static ComponentStatus ok() {
            return new ComponentStatus(HealthState.OK, "");
        }

        public static ComponentStatus disabled(String detail) {
            return new ComponentStatus(HealthState.DISABLED, detail);
        }

        public static ComponentStatus notImplemented(String detail) {
            return new ComponentStatus(HealthState.NOT_IMPLEMENTED, detail);
        }

        public static ComponentStatus unavailable(String detail) {
            return new ComponentStatus(HealthState.UNAVAILABLE, detail);
        }

        public static ComponentStatus error(String detail) {
            return new ComponentStatus(HealthState.ERROR, detail);
        }

        public String displayValue() {
            return state.name().replace('_', ' ');
        }
    }

    public record ForgeHealthSnapshot(
            boolean serverOnline,
            int playersOnline,
            long uptimeMillis,
            int baseExpRate,
            int effectiveExpRate,
            int baseMesoRate,
            int effectiveMesoRate,
            ComponentStatus database,
            ComponentStatus rankingService,
            ComponentStatus goldLeafTracking,
            ComponentStatus rebirthTracking,
            ComponentStatus beltProgression,
            ComponentStatus msiProgression,
            ComponentStatus autoRebirth,
            ComponentStatus autoGoldLeaf,
            ComponentStatus bossService,
            ComponentStatus fmBossSpawnerService,
            ComponentStatus x2Event
    ) {
    }

    private record DependencyHealth(
            long checkedAtMillis,
            ComponentStatus database,
            ComponentStatus rankingService,
            ComponentStatus goldLeafTracking,
            ComponentStatus rebirthTracking,
            ComponentStatus beltProgression,
            ComponentStatus msiProgression,
            ComponentStatus bossService,
            ComponentStatus fmBossSpawnerService
    ) {
    }

    @FunctionalInterface
    private interface CheckedStatusSupplier {
        ComponentStatus get() throws Exception;
    }
}

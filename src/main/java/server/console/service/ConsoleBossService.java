package server.console.service;

import net.server.Server;
import net.server.channel.Channel;
import net.server.world.World;
import server.life.Monster;
import server.maps.MapleMap;
import server.maps.boss.ForgeBossEncounter;
import server.maps.boss.ForgeBossStatus;
import server.maps.fmboss.ForgeFmBossDefinition;
import server.maps.fmboss.ForgeFmBossSpawnerService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Read-only console adapter over the authoritative permanent and FM boss state. */
public final class ConsoleBossService {
    private static final ConsoleBossService INSTANCE = new ConsoleBossService();

    private ConsoleBossService() {}

    public static ConsoleBossService getInstance() { return INSTANCE; }

    public List<BossChannelStatus> permanentBossStatuses() {
        List<BossChannelStatus> statuses = new ArrayList<>();
        for (ForgeBossEncounter encounter : ForgeBossEncounter.values()) {
            for (World world : Server.getInstance().getWorlds()) {
                for (Channel channel : world.getChannels()) {
                    try {
                        MapleMap map = channel.getMapFactory().getMap(encounter.mapId());
                        ForgeBossStatus status = (ForgeBossStatus) map.getForgeBossStatus().orElse(null);
                        statuses.add(new BossChannelStatus(
                                encounter.displayName(), encounter.mapId(), world.getId(), channel.getId(),
                                format(status), status == null ? 0 : status.remainingMillis()));
                    } catch (RuntimeException exception) {
                        statuses.add(new BossChannelStatus(
                                encounter.displayName(), encounter.mapId(), world.getId(), channel.getId(),
                                "ERROR", 0));
                    }
                }
            }
        }
        return List.copyOf(statuses);
    }

    public List<FmBossRoomStatus> fmBossRoomStatuses() {
        List<FmBossRoomStatus> statuses = new ArrayList<>();
        for (World world : Server.getInstance().getWorlds()) {
            for (Channel channel : world.getChannels()) {
                ForgeFmBossSpawnerService.bossRoomIds().stream().sorted().forEach(mapId -> {
                    MapleMap map = channel.getMapFactory().getMap(mapId);
                    Monster active = map.getAllMonsters().stream()
                            .filter(monster -> ForgeFmBossDefinition.containsMobId(monster.getId()))
                            .findFirst().orElse(null);
                    String bossName = active == null ? "" : ForgeFmBossSpawnerService.bosses().stream()
                            .filter(boss -> boss.mobId() == active.getId())
                            .map(ForgeFmBossDefinition::displayName)
                            .findFirst().orElse("Mob " + active.getId());
                    statuses.add(new FmBossRoomStatus(mapId, world.getId(), channel.getId(),
                            active == null ? "AVAILABLE" : "ALIVE — " + bossName));
                });
            }
        }
        statuses.sort(Comparator.comparingInt(FmBossRoomStatus::mapId)
                .thenComparingInt(FmBossRoomStatus::channel));
        return List.copyOf(statuses);
    }

    private static String format(ForgeBossStatus status) {
        if (status == null) return "UNAVAILABLE";
        return switch (status.state()) {
            case ALIVE -> "Alive";
            case COOLDOWN -> "Spawning in " + countdown(status.remainingMillis());
            case INITIALIZING -> "Spawning now";
            case DISPOSED -> "UNAVAILABLE";
        };
    }

    private static String countdown(long millis) {
        long seconds = Math.max(0, (millis + 999) / 1_000);
        return "%02d:%02d".formatted(seconds / 60, seconds % 60);
    }

    public record BossChannelStatus(String bossName, int mapId, int world, int channel,
                                    String status, long remainingMillis) {}
    public record FmBossRoomStatus(int mapId, int world, int channel, String status) {}
}

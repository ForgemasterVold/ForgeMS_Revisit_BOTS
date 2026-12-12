package server.maps.fmboss;

import client.Character;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.life.LifeFactory;
import server.life.Monster;
import server.life.NPC;
import server.maps.Foothold;
import server.maps.MapleMap;
import tools.PacketCreator;

import java.awt.Point;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;

/** Server-authoritative Natalie spawner. The NPC's current map and foothold are authoritative. */
public final class ForgeFmBossSpawnerService {
    /**
     * The client-backed NPC asset used by the spawner.  This ID is also the
     * canonical Natalie asset in v83. ForgeMS uses her as the boss spawner
     * in the El Nath FM rooms and the repurposed Henesys salon.
     */
    public static final int HROTHGAR_NPC_ID = 1012103;
    public static final int NATALIE_MAP_ID = 100000104;

    public static final int FM18 = 910000018;
    public static final int FM19 = 910000019;
    public static final int FM20 = 910000020;
    public static final int FM21 = 910000021;
    public static final int FM22 = 910000022;

    public static final int MAX_ACTIVE_PER_BOSS = 15;

    static final int BOSS_RX0 = -220;
    static final int BOSS_RX1 = 1390;

    // Verified in each current FM18-FM22 Map.wz file: bottom-layer foothold 20
    // spans x=360..450 at y=94, away from every portal and player spawn.
    static final Point HROTHGAR_POSITION = new Point(420, 94);
    static final int HROTHGAR_FOOTHOLD = 20;

    private static final Set<Integer> BOSS_ROOMS = Set.of(FM18, FM19, FM20, FM21, FM22, NATALIE_MAP_ID);
    private static final Logger log = LoggerFactory.getLogger(ForgeFmBossSpawnerService.class);

    private ForgeFmBossSpawnerService() {
    }

    public static boolean isBossRoom(int mapId) {
        return BOSS_ROOMS.contains(mapId);
    }

    /**
     * Returns whether Hrothgar can operate in this map. FM18-FM22 receive the
     * ForgeMS NPC automatically, as does the Henesys salon; every other map must contain Natalie in its
     * loaded WZ life data (or have had him placed dynamically).
     */
    public static boolean isCompatibleMap(MapleMap map) {
        if (map == null) {
            return false;
        }
        installNpcIfConfigured(map);
        return map.getNPCById(HROTHGAR_NPC_ID) != null
                && map.getFootholds() != null;
    }

    public static Set<Integer> bossRoomIds() {
        return BOSS_ROOMS;
    }

    public static List<ForgeFmBossDefinition> bosses() {
        return ForgeFmBossDefinition.menuOrder();
    }

    public static String menuText() {
        StringBuilder menu = new StringBuilder("Choose your challenger. Up to 15 of each boss may be active in this room.\r\n");
        for (ForgeFmBossDefinition boss : bosses()) {
            menu.append("#L")
                    .append(boss.ordinal())
                    .append("#")
                    .append(boss.displayName())
                    .append("#l\r\n");
        }
        return menu.toString();
    }

    public static int menuPageCount() { return (bosses().size() + 19) / 20; }

    public static String menuPageText(MapleMap map, int requestedPage) {
        int page = Math.max(0, Math.min(menuPageCount()-1, requestedPage));
        List<ForgeFmBossDefinition> choices = bosses();
        StringBuilder menu = new StringBuilder("Natalie's Boss Arena - page " + (page+1) + "/" + menuPageCount()
                + "\r\nRecommended: 200+ rebirths. Up to 15 living copies of each boss per room.\r\n");
        for(int i=page*20; i<Math.min(choices.size(),(page+1)*20);i++) {
            ForgeFmBossDefinition boss=choices.get(i);
            menu.append("#L").append(boss.ordinal()).append("#").append(boss.displayName())
                    .append(" [").append(activeBossCount(map,boss.mobId())).append("/15]#l\r\n");
        }
        if(page>0)menu.append("#L10001#Previous page#l\r\n");
        if(page+1<menuPageCount())menu.append("#L10000#Next page#l\r\n");
        return menu.toString();
    }

    public static boolean hasActiveBoss(MapleMap map) {
        return map != null && map.getAllMonsters().stream()
                .anyMatch(monster -> ForgeFmBossDefinition.containsMobId(monster.getId()));
    }

    public static int activeBossCount(MapleMap map, int mobId) {
        return map == null ? 0 : (int) map.getAllMonsters().stream()
                .filter(monster -> monster.getId() == mobId && monster.isAlive()).count();
    }

    public static int remainingCapacity(MapleMap map, int selection) {
        ForgeFmBossDefinition boss = ForgeFmBossDefinition.fromSelection(selection).orElse(null);
        if (map == null || boss == null || !boss.menuEnabled()) return 0;
        synchronized (map) {
            return Math.max(0, MAX_ACTIVE_PER_BOSS - activeBossCount(map, boss.mobId()));
        }
    }

    public static String summon(Character player, int selection) {
        return summon(player, selection, 1);
    }

    public static String summon(Character player, int selection, int quantity) {
        if (player != null && player.getClient() instanceof client.BotClient) {
            return "Bots cannot operate the ForgeMS boss spawner.";
        }
        return player == null ? SpawnResult.invalidRoom().message()
                : summon(player.getMap(), selection, quantity).message();
    }

    public static SpawnResult summon(MapleMap map, int selection) {
        return summon(map, selection, 1);
    }

    public static SpawnResult summon(MapleMap map, int selection, int quantity) {
        if (!isCompatibleMap(map)) return SpawnResult.invalidRoom();
        ForgeFmBossDefinition boss = ForgeFmBossDefinition.fromSelection(selection).orElse(null);
        if (boss == null) return SpawnResult.invalidSelection();
        if (!boss.menuEnabled()) return SpawnResult.unavailable(boss);
        if (quantity < 1 || quantity > MAX_ACTIVE_PER_BOSS) {
            return new SpawnResult(SpawnStatus.INVALID_QUANTITY,
                    "Choose between 1 and " + MAX_ACTIVE_PER_BOSS + " spawns.", boss);
        }
        // Counting and insertion share a map lock so simultaneous NPC requests
        // cannot exceed the per-species room limit. Killed mobs free their slots.
        synchronized (map) {
            int remaining = remainingCapacity(map, selection);
            if (quantity > remaining) return SpawnResult.occupied(boss, remaining);
            NPC npc = map.getNPCById(HROTHGAR_NPC_ID);
            if (npc == null) return SpawnResult.failed();
            Point npcPosition = new Point(npc.getPosition());
            Point searchPosition = new Point(npcPosition.x, npcPosition.y - 1);
            Point ground = map.getPointBelow(searchPosition);
            Foothold foothold = map.getFootholds().findBelow(searchPosition);
            if (ground == null || foothold == null || foothold.isWall()
                    || foothold.getX1() == foothold.getX2()) {
                log.error("No valid boss foothold below Natalie at {} in map {}", npcPosition, map.getId());
                return SpawnResult.failed();
            }
            // Resolve a fresh instance for each summon before adding any of them.
            List<Monster> monsters = new java.util.ArrayList<>(quantity);
            for (int i = 0; i < quantity; i++) {
                Monster monster = LifeFactory.getMonster(boss.mobId());
                if (monster == null) {
                    log.error("Natalie could not resolve mob {} ({})", boss.mobId(), boss.displayName());
                    return SpawnResult.failed();
                }
                server.ForgeRebirthAreaBalance.apply(map.getId(),monster);
                monster.setCy(ground.y);
                monster.setFh(foothold.getId());
                monster.setRx0(Math.min(foothold.getX1(), foothold.getX2()));
                monster.setRx1(Math.max(foothold.getX1(), foothold.getX2()));
                monster.setF(0);
                monsters.add(monster);
            }
            int spawned = 0;
            for (Monster monster : monsters) {
                try {
                    map.spawnMonsterOnGroundBelow(monster, npcPosition);
                } catch (RuntimeException e) {
                    log.error("Failed to spawn {} near Natalie in map {} after {} summons",
                            boss.displayName(), map.getId(), spawned, e);
                    // The standard path may throw after inserting the object
                    // (for example during timer registration). Remove only the
                    // failed new instance so failure cannot leave a phantom boss.
                    if (map.getMonsterByOid(monster.getObjectId()) == monster) {
                        try { map.killMonster(monster, null, false, 0, (short)0); }
                        catch (RuntimeException cleanup) { log.error("Failed to clean up partial Natalie summon", cleanup); }
                    }
                    return SpawnResult.failedAfter(spawned);
                }
                if (monster.getMap() != map
                        || map.getMonsterByOid(monster.getObjectId()) != monster || !monster.isAlive()) {
                    return SpawnResult.failedAfter(spawned);
                }
                spawned++;
            }
            log.info("Natalie summoned {} x {} ({}) at {} using foothold {} in map {}",
                    spawned, boss.displayName(), boss.mobId(), npcPosition, foothold.getId(), map.getId());
            return SpawnResult.spawned(boss, spawned);
        }
    }

    public static void installNpcIfConfigured(MapleMap map) {
        installNpcIfConfigured(map, LifeFactory::getNPC);
    }

    static void installNpcIfConfigured(MapleMap map, IntFunction<NPC> factory) {
        if (map == null || !isBossRoom(map.getId())) return;
        synchronized (map) {
            boolean salon = map.getId() == NATALIE_MAP_ID;
            if (salon) {
                // The repurposed salon has exactly one NPC service: Natalie.
                for (var object : map.getMapObjects()) {
                    if (object instanceof NPC other && other.getId() != HROTHGAR_NPC_ID) {
                        map.destroyNPC(other.getId());
                    }
                }
            }
            if (map.containsNPC(HROTHGAR_NPC_ID)) return;
            NPC npc = factory.apply(HROTHGAR_NPC_ID);
            if (npc == null || "MISSINGNO".equals(npc.getName())) {
                throw new IllegalStateException("Missing Natalie NPC data " + HROTHGAR_NPC_ID);
            }
            Point position = salon ? new Point(7, 182) : new Point(HROTHGAR_POSITION);
            npc.setPosition(position);
            npc.setCy(position.y);
            npc.setFh(salon ? 29 : HROTHGAR_FOOTHOLD);
            npc.setRx0(position.x - 50);
            npc.setRx1(position.x + 50);
            npc.setF(0);
            map.addMapObject(npc);
            map.broadcastMessage(PacketCreator.spawnNPC(npc));
            log.info("Installed Natalie ({}) boss spawner in map {}", HROTHGAR_NPC_ID, map.getId());
        }
    }

    public enum SpawnStatus {
        SPAWNED,
        OCCUPIED,
        INVALID_ROOM,
        INVALID_SELECTION,
        INVALID_QUANTITY,
        UNAVAILABLE,
        FAILED
    }

    public record SpawnResult(SpawnStatus status, String message, ForgeFmBossDefinition boss) {
        private static SpawnResult spawned(ForgeFmBossDefinition boss, int quantity) {
            return new SpawnResult(SpawnStatus.SPAWNED,
                    (quantity == 1 ? boss.displayName() + " has entered the arena."
                            : quantity + " x " + boss.displayName() + " have entered the arena."), boss);
        }

        private static SpawnResult occupied(ForgeFmBossDefinition boss, int remaining) {
            return new SpawnResult(SpawnStatus.OCCUPIED,
                    "This room can hold up to " + MAX_ACTIVE_PER_BOSS + " active " + boss.displayName()
                            + ". You can summon " + remaining + " more right now.", boss);
        }

        private static SpawnResult invalidRoom() {
            return new SpawnResult(SpawnStatus.INVALID_ROOM,
                    "I can only summon challengers on a map where Natalie is placed.", null);
        }

        private static SpawnResult invalidSelection() {
            return new SpawnResult(SpawnStatus.INVALID_SELECTION,
                    "That challenger is unavailable.", null);
        }

        private static SpawnResult unavailable(ForgeFmBossDefinition boss) {
            return new SpawnResult(SpawnStatus.UNAVAILABLE,
                    boss.displayName()
                            + " is temporarily unavailable while client compatibility is verified.", boss);
        }

        private static SpawnResult failedAfter(int spawned) {
            return spawned == 0 ? failed() : new SpawnResult(SpawnStatus.FAILED,
                    spawned + " challengers entered before a spawn failed. Check the room before retrying.", null);
        }

        private static SpawnResult failed() {
            return new SpawnResult(SpawnStatus.FAILED,
                    "The challenger could not enter the arena. Please try again.", null);
        }
    }
}

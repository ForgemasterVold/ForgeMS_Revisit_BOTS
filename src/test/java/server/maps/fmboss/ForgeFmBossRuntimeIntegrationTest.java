package server.maps.fmboss;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import server.TimerManager;
import server.life.LifeFactory;
import server.life.Monster;
import server.life.NPC;
import server.maps.MapFactory;
import server.maps.MapleMap;
import server.maps.boss.ForgeBossService;
import tools.DatabaseConnection;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static server.maps.fmboss.ForgeFmBossSpawnerService.SpawnStatus.INVALID_ROOM;
import static server.maps.fmboss.ForgeFmBossSpawnerService.SpawnStatus.OCCUPIED;
import static server.maps.fmboss.ForgeFmBossSpawnerService.SpawnStatus.SPAWNED;
import static server.maps.fmboss.ForgeFmBossSpawnerService.SpawnStatus.UNAVAILABLE;

/** Opt-in production-path test using real WZ maps, NPCs, and monsters. */
@EnabledIfSystemProperty(named = "forgems.fm.boss.runtime.integration", matches = "true")
class ForgeFmBossRuntimeIntegrationTest {
    private static final List<MapleMap> loadedMaps = new ArrayList<>();
    private static net.server.services.task.channel.OverallService isolatedTimers;

    @BeforeAll
    static void startRuntimeDependencies() {
        assertTrue(DatabaseConnection.initializeConnectionPool(), "ForgeMS database must be available");
        TimerManager.getInstance().start();
        isolatedTimers = new net.server.services.task.channel.OverallService();
    }

    @AfterAll
    static void stopRuntimeDependencies() {
        loadedMaps.forEach(MapleMap::dispose);
        isolatedTimers.dispose();
        TimerManager.getInstance().stop();
    }

    @Test
    void allRoomsSpawnFifteenOfEachBossAndRecoverSlotsFromActualMapState() {
        for (int mapId : ForgeFmBossSpawnerService.bossRoomIds().stream().sorted().toList()) {
            MapleMap map = load(mapId, 1);
            assertEquals(0, map.countMonsters(), "Boss room must begin empty after channel start");
            assertHrothgarInstalled(map);

            for (ForgeFmBossDefinition boss : ForgeFmBossSpawnerService.bosses()) {
                var result = ForgeFmBossSpawnerService.summon(map, boss.ordinal());
                assertEquals(SPAWNED, result.status(), "Boss result: " + result);
                assertEquals(boss, result.boss());
                assertEquals(boss.displayName() + " has entered the arena.", result.message());
                assertEquals(1, map.countMonsters());
                assertTrue(ForgeFmBossSpawnerService.hasActiveBoss(map));

                Monster monster = map.getMonsterById(boss.mobId());
                assertSpawnedThroughNormalMapPath(map, monster);

                assertEquals(SPAWNED, ForgeFmBossSpawnerService.summon(map, boss.ordinal(), 14).status());
                assertEquals(15, map.countMonsters());
                assertEquals(OCCUPIED, ForgeFmBossSpawnerService.summon(map, boss.ordinal()).status());
                assertEquals(15, map.countMonsters());
                map.killMonster(monster, null, false, 0, (short) 0);
                assertEquals(SPAWNED, ForgeFmBossSpawnerService.summon(map, boss.ordinal()).status());
                assertEquals(15, map.countMonsters());
                map.killAllMonsters();
                assertEquals(0, map.countMonsters());
                assertFalse(ForgeFmBossSpawnerService.hasActiveBoss(map));
            }
        }
    }

    @Test
    void headlessCanSpawnWithoutRequestingItsMissingClientHpBar() {
        MapleMap fm18 = findOrLoad(ForgeFmBossSpawnerService.FM18, 1);
        fm18.killAllMonsters();

        var result = ForgeFmBossSpawnerService.summon(
                fm18, ForgeFmBossDefinition.HEADLESS_HORSEMAN.ordinal());

        assertEquals(SPAWNED, result.status(), "Boss result: " + result);
        assertEquals(ForgeFmBossDefinition.HEADLESS_HORSEMAN, result.boss());
        assertEquals(1, fm18.countMonsters());
        assertFalse(fm18.getMonsterById(result.boss().mobId()).hasBossHPBar());
        fm18.killAllMonsters();
    }

    @Test
    void headlessUsesTheSameStandardServerSpawnPathInKnownSafeMapAndFm() {
        MapleMap knownSafeMap = load(610010011, 1);
        knownSafeMap.killAllMonsters();
        Monster knownSafeHeadless = spawnHeadlessDirectly(
                knownSafeMap, new Point(789, 223), 238, 17, -1053, 963);
        assertSpawnedThroughNormalMapPath(knownSafeMap, knownSafeHeadless, new Point(789, 237), 17);

        MapleMap fm18 = findOrLoad(ForgeFmBossSpawnerService.FM18, 1);
        fm18.killAllMonsters();
        NPC npc = fm18.getNPCById(ForgeFmBossSpawnerService.HROTHGAR_NPC_ID);
        Monster fmHeadless = spawnHeadlessDirectly(
                fm18, npc.getPosition(), npc.getCy(), npc.getFh(),
                ForgeFmBossSpawnerService.BOSS_RX0, ForgeFmBossSpawnerService.BOSS_RX1);
        assertSpawnedThroughNormalMapPath(fm18, fmHeadless, new Point(420, 93), 20);

        knownSafeMap.killMonster(knownSafeHeadless, null, false, 0, (short) 0);
        fm18.killMonster(fmHeadless, null, false, 0, (short) 0);
    }

    @Test
    void fmPianusNeverCreatesOrAdvancesTheDedicatedPianusController() {
        MapleMap fm19 = findOrLoad(ForgeFmBossSpawnerService.FM19, 1);
        fm19.killAllMonsters();
        assertTrue(ForgeBossService.status(fm19).isEmpty());

        var result = ForgeFmBossSpawnerService.summon(
                fm19, ForgeFmBossDefinition.PIANUS.ordinal());

        assertEquals(SPAWNED, result.status(), "Boss result: " + result);
        assertTrue(ForgeBossService.status(fm19).isEmpty());
        fm19.killAllMonsters();
    }

    @Test
    void roomsAreIndependentAndAChannelReloadStartsEmpty() {
        List<MapleMap> rooms = ForgeFmBossSpawnerService.bossRoomIds().stream()
                .sorted()
                .map(mapId -> findOrLoad(mapId, 1))
                .toList();

        for (MapleMap room : rooms) {
            assertEquals(SPAWNED, ForgeFmBossSpawnerService.summon(room, 0).status());
        }
        rooms.forEach(room -> assertEquals(1, room.countMonsters()));
        rooms.forEach(MapleMap::killAllMonsters);

        for (int mapId : ForgeFmBossSpawnerService.bossRoomIds()) {
            MapleMap restartedChannelMap = load(mapId, 2);
            assertEquals(0, restartedChannelMap.countMonsters());
            assertHrothgarInstalled(restartedChannelMap);
        }
    }

    @Test
    void invocationOutsideTheFiveRoomsIsRejectedServerSide() {
        MapleMap fm17 = load(910000017, 1);
        var result = ForgeFmBossSpawnerService.summon(fm17, 0);
        assertEquals(INVALID_ROOM, result.status());
        assertEquals(0, fm17.countMonsters());
    }

    @Test
    void simultaneousBatchesCannotExceedThePerBossLimit() throws Exception {
        MapleMap fm18 = findOrLoad(ForgeFmBossSpawnerService.FM18, 1);
        fm18.killAllMonsters();

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> ForgeFmBossSpawnerService.summon(fm18, 2, 10));
            var second = executor.submit(() -> ForgeFmBossSpawnerService.summon(fm18, 2, 10));
            List<ForgeFmBossSpawnerService.SpawnStatus> statuses = List.of(
                    first.get().status(), second.get().status());

            assertEquals(1, statuses.stream().filter(status -> status == SPAWNED).count());
            assertEquals(1, statuses.stream().filter(status -> status == OCCUPIED).count());
            assertEquals(10, fm18.countMonsters());
        } finally {
            fm18.killAllMonsters();
        }
    }

    @Test
    void affectedBossesSendNormalSpawnPacketsWithoutTheirMissingClientHpBar() {
        for (ForgeFmBossDefinition boss : List.of(ForgeFmBossDefinition.BLUE_MUSHMOM,
                ForgeFmBossDefinition.BLACK_CROW, ForgeFmBossDefinition.HEADLESS_HORSEMAN,
                ForgeFmBossDefinition.ANEGO)) {
            Monster monster = LifeFactory.getMonster(boss.mobId());
            assertFalse(monster.hasBossHPBar(), boss.displayName());
            client.Client recipient = org.mockito.Mockito.mock(client.Client.class);
            monster.sendSpawnData(recipient);
            org.mockito.Mockito.verify(recipient).sendPacket(org.mockito.ArgumentMatchers.any(net.packet.Packet.class));
            org.mockito.Mockito.verify(recipient, org.mockito.Mockito.never()).announceBossHpBar(
                    org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.any());
        }
        assertTrue(LifeFactory.getMonster(ForgeFmBossDefinition.CRIMSON_BALROG.mobId()).hasBossHPBar(),
                "Keep the existing bar when the client has its icon");
    }

    private static MapleMap findOrLoad(int mapId, int channel) {
        return loadedMaps.stream()
                .filter(map -> map.getId() == mapId)
                .findFirst()
                .orElseGet(() -> load(mapId, channel));
    }

    private static MapleMap load(int mapId, int channel) {
        MapleMap map = org.mockito.Mockito.spy(MapFactory.loadMapFromWz(mapId, 0, channel, null));
        var channelService = org.mockito.Mockito.mock(net.server.channel.Channel.class);
        org.mockito.Mockito.when(channelService.getServiceAccess(net.server.services.type.ChannelServices.OVERALL)).thenReturn(isolatedTimers);
        org.mockito.Mockito.doReturn(channelService).when(map).getChannelServer();
        loadedMaps.add(map);
        return map;
    }

    private static void assertHrothgarInstalled(MapleMap map) {
        NPC npc = map.getNPCById(ForgeFmBossSpawnerService.HROTHGAR_NPC_ID);
        boolean salon = map.getId() == ForgeFmBossSpawnerService.NATALIE_MAP_ID;
        assertEquals(salon ? new Point(7,177) : ForgeFmBossSpawnerService.HROTHGAR_POSITION, npc.getPosition());
        assertEquals(salon ? 29 : ForgeFmBossSpawnerService.HROTHGAR_FOOTHOLD, npc.getFh());

        ForgeFmBossSpawnerService.installNpcIfConfigured(map);
        long matchingNpcs = map.getMapObjects().stream()
                .filter(object -> object instanceof NPC candidate
                        && candidate.getId() == ForgeFmBossSpawnerService.HROTHGAR_NPC_ID)
                .count();
        assertEquals(1, matchingNpcs, "NPC installation must be idempotent");
    }

    private static void assertSpawnedThroughNormalMapPath(MapleMap map, Monster monster) {
        boolean salon = map.getId() == ForgeFmBossSpawnerService.NATALIE_MAP_ID;
        assertSpawnedThroughNormalMapPath(map, monster, salon ? new Point(7,181) : new Point(420,93),
                salon ? 29 : ForgeFmBossSpawnerService.HROTHGAR_FOOTHOLD);
        assertEquals(salon ? 182 : 94, monster.getCy());
        NPC npc = map.getNPCById(ForgeFmBossSpawnerService.HROTHGAR_NPC_ID);
        var foothold = map.getFootholds().findBelow(new Point(npc.getPosition().x, npc.getPosition().y - 1));
        assertEquals(Math.min(foothold.getX1(), foothold.getX2()), monster.getRx0());
        assertEquals(Math.max(foothold.getX1(), foothold.getX2()), monster.getRx1());
        assertFalse(monster.dropsDisabled(), "Hrothgar must preserve normal drops");
    }

    private static void assertSpawnedThroughNormalMapPath(
            MapleMap map,
            Monster monster,
            Point expectedPosition,
            int expectedFoothold
    ) {
        assertTrue(monster.isAlive());
        assertSame(map, monster.getMap());
        assertSame(monster, map.getMonsterByOid(monster.getObjectId()));
        assertEquals(expectedPosition, monster.getPosition());
        assertEquals(expectedFoothold, monster.getFh());
    }

    private static Monster spawnHeadlessDirectly(
            MapleMap map,
            Point position,
            int cy,
            int foothold,
            int rx0,
            int rx1
    ) {
        Monster monster = LifeFactory.getMonster(ForgeFmBossDefinition.HEADLESS_HORSEMAN.mobId());
        monster.setCy(cy);
        monster.setFh(foothold);
        monster.setRx0(rx0);
        monster.setRx1(rx1);
        monster.setF(0);
        map.spawnMonsterOnGroundBelow(monster, position);
        return monster;
    }
}

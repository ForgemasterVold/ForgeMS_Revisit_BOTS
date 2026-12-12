package server.maps.permanent;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import server.TimerManager;
import server.life.Monster;
import server.maps.MapFactory;
import server.maps.MapleMap;
import server.maps.permanent.ForgePermanentSpawnDefinition.SpawnPoint;
import tools.DatabaseConnection;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Opt-in headless production-path test. It reads the configured ForgeMS DB,
 * creates real MapleMap/Monster objects for the enabled FM rooms, and waits
 * through the real 15-35s timers.
 * Enable with -Dforgems.runtime.integration=true.
 */
@EnabledIfSystemProperty(named = "forgems.runtime.integration", matches = "true")
class ForgePermanentSpawnRuntimeIntegrationTest {
    private static final List<MapleMap> loadedMaps = new ArrayList<>();

    @BeforeAll
    static void startRuntimeDependencies() {
        assertTrue(DatabaseConnection.initializeConnectionPool(), "ForgeMS database must be available");
        TimerManager.getInstance().start();
    }

    @AfterAll
    static void stopRuntimeDependencies() {
        loadedMaps.forEach(MapleMap::dispose);
        TimerManager.getInstance().stop();
    }

    @Test
    void realMapsSpawnClearAndRestoreAllEnabledPermanentPopulations() throws InterruptedException {
        for (ForgePermanentSpawnDefinition definition : ForgePermanentSpawnDefinitions.all()) {
            MapleMap map = MapFactory.loadMapFromWz(definition.mapId(), 0, 1, null);
            loadedMaps.add(map);
            assertMapMatchesDefinition(map, definition);
        }

        for (int generation = 1; generation <= 2; generation++) {
            clearAndAwaitFullRespawn(generation);
        }
    }

    @Test
    void fm3LoadsWithTheSilverSlimeTrainingPopulation() {
        MapleMap map = MapFactory.loadMapFromWz(ForgePermanentSpawnDefinitions.FM3, 0, 1, null);
        try {
            assertEquals(60, map.countMonsters(), "FM3 must mirror FM2's Silver Slime population");
        } finally {
            map.dispose();
        }
    }

    private static void clearAndAwaitFullRespawn(int generation) throws InterruptedException {
        long clearStartedNanos = System.nanoTime();
        loadedMaps.forEach(MapleMap::killAllMonsters);
        loadedMaps.forEach(map -> assertEquals(0, map.countMonsters(),
                "Generation " + generation + " must fully clear first"));

        Thread.sleep(Duration.ofSeconds(14).toMillis());
        loadedMaps.forEach(map -> assertEquals(0, map.countMonsters(),
                "No permanent floor may respawn before the configured minimum delay"));

        long deadlineNanos = clearStartedNanos + Duration.ofSeconds(40).toNanos();
        while (System.nanoTime() < deadlineNanos && !allMapsRestored()) {
            Thread.sleep(100);
        }

        for (MapleMap map : loadedMaps) {
            assertMapMatchesDefinition(map,
                    ForgePermanentSpawnDefinitions.find(map.getId()).orElseThrow());
        }
        assertTrue(System.nanoTime() - clearStartedNanos >= Duration.ofSeconds(15).toNanos());
    }

    private static boolean allMapsRestored() {
        for (MapleMap map : loadedMaps) {
            int target = ForgePermanentSpawnDefinitions.find(map.getId()).orElseThrow().population();
            if (map.countMonsters() != target) {
                return false;
            }
        }
        return true;
    }

    private static void assertMapMatchesDefinition(MapleMap map, ForgePermanentSpawnDefinition definition) {
        List<Monster> monsters = map.getAllMonsters();
        assertEquals(definition.population(), monsters.size(), "Wrong hard population in map " + map.getId());

        for (var group : definition.groups()) {
            for (SpawnPoint point : group.spawnPoints()) {
                long matches = monsters.stream().filter(monster ->
                        monster.getId() == point.mobId()
                                && monster.getPosition().x == point.x()
                                && monster.getPosition().y == point.y()
                                && monster.getFh() == point.foothold()
                                && monster.getCy() == point.y()
                                && monster.getRx0() == point.rx0()
                                && monster.getRx1() == point.rx1()
                ).count();
                assertEquals(point.count(), matches,
                        "Wrong mob stack at " + point.x() + "," + point.y() + " in map " + map.getId());
            }
        }
    }
}

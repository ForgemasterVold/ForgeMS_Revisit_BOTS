package server.maps.boss;

import constants.id.MobId;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import server.TimerManager;
import server.life.Monster;
import server.maps.MapFactory;
import server.maps.MapleMap;
import tools.DatabaseConnection;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Opt-in production-path smoke test using real MapleMap and Monster objects. */
@EnabledIfSystemProperty(named = "forgems.boss.runtime.integration", matches = "true")
class ForgeBossRuntimeIntegrationTest {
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
    void headlessSafeSharedMapsInitializeOneCompleteNativeEncounterWithoutLegacyDuplicateSources() {
        Map<ForgeBossEncounter, Set<Integer>> requiredComponents = Map.of(
                ForgeBossEncounter.ZAKUM,
                Set.of(MobId.ZAKUM_1, MobId.ZAKUM_ARM_1, MobId.ZAKUM_ARM_8),
                ForgeBossEncounter.HORNTAIL,
                Set.of(MobId.SUMMON_HORNTAIL, MobId.HORNTAIL, MobId.HORNTAIL_HEAD_A, MobId.HORNTAIL_TAIL),
                ForgeBossEncounter.PAPULATUS,
                Set.of(MobId.PAPULATUS_SPHERE),
                ForgeBossEncounter.PIANUS,
                Set.of(MobId.PIANUS_R),
                ForgeBossEncounter.BALROG,
                Set.of(MobId.BALROG_BODY, MobId.BALROG_RIGHT_CLAW, MobId.BALROG_LEFT_CLAW_TRIGGER),
                ForgeBossEncounter.CRIMSON_BALROG,
                Set.of(MobId.CRIMSON_BALROG)
        );

        for (ForgeBossEncounter encounter : ForgeBossEncounter.all()) {
            if (encounter == ForgeBossEncounter.HORNTAIL) {
                // Horntail's native 8810026 intro registers a channel-owned
                // removeAfter schedule. That production path requires a fully
                // booted World/Channel and is covered by in-server verification;
                // its multipart WZ composition is validated separately.
                continue;
            }
            MapleMap map = MapFactory.loadMapFromWz(encounter.mapId(), 0, 1, null);
            loadedMaps.add(map);

            assertEquals(ForgeBossStatus.State.ALIVE,
                    ForgeBossService.status(map).orElseThrow().state());
            Set<Integer> ids = map.getAllMonsters().stream()
                    .map(monster -> monster.getId())
                    .collect(Collectors.toSet());
            assertTrue(ids.containsAll(requiredComponents.get(encounter)),
                    "Missing native components for " + encounter.displayName());
            if (encounter == ForgeBossEncounter.CRIMSON_BALROG) {
                assertEquals(0, map.getFieldLimit(), "Crimson arena must allow normal client skills");
                assertTrue(map.getAllMonsters().stream().noneMatch(monster -> monster.getId() == 9400582),
                        "Native Crimson Guardians survived in the dedicated shared arena");
                Monster crimson = map.getMonsterById(MobId.CRIMSON_BALROG);
                assertTrue(crimson.isAlive(), "Crimson Balrog must spawn alive");
                assertSame(map, crimson.getMap(), "Crimson Balrog must belong to the shared arena");
                assertEquals(new Point(0, 215), crimson.getPosition(),
                        "Crimson Balrog must stand on the arena foothold");
                assertFalse(crimson.dropsDisabled(), "Crimson Balrog drops must remain enabled");
            }
            if (encounter == ForgeBossEncounter.ZAKUM) {
                Monster zakum = map.getMonsterById(MobId.ZAKUM_1);
                assertEquals(new Point(0, 259), zakum.getPosition(),
                        "Zakum must stand on 240060100's bottom arena floor");
            }
            if (encounter == ForgeBossEncounter.BALROG) {
                Monster balrog = map.getMonsterById(MobId.BALROG_BODY);
                assertEquals(new Point(270, -211), balrog.getPosition(),
                        "Balrog must stand on the combat-capable former Zakum floor");
                assertEquals(balrog.getPosition(), map.getMonsterById(MobId.BALROG_RIGHT_CLAW).getPosition());
                assertEquals(balrog.getPosition(), map.getMonsterById(MobId.BALROG_LEFT_CLAW_TRIGGER).getPosition());
            }
            assertTrue(map.getAllReactors().stream()
                            .noneMatch(reactor -> encounter.summoningReactorIds().contains(reactor.getId())),
                    "Legacy summon reactor survived in " + encounter.displayName());

            int initialPopulation = map.countMonsters();
            ForgeBossService.installIfConfigured(map);
            assertEquals(initialPopulation, map.countMonsters(),
                    "Installing against an initialized map must not duplicate " + encounter.displayName());
        }

        MapleMap pianus = loadedMaps.stream()
                .filter(map -> map.getId() == ForgeBossEncounter.PIANUS.mapId())
                .findFirst().orElseThrow();
        assertEquals(1, pianus.countMonsters());
        assertTrue(pianus.getMonsterById(MobId.PIANUS_L) == null);
    }
}

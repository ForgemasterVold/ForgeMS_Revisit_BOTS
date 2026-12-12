package server.maps.permanent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import server.maps.permanent.ForgePermanentSpawnDefinition.Floor;
import server.maps.permanent.ForgePermanentSpawnDefinition.SpawnPoint;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static server.maps.permanent.ForgePermanentSpawnDefinitions.*;

class ForgePermanentSpawnDefinitionsTest {

    @ParameterizedTest
    @CsvSource({
            "910000001,44,15,20,9",
            "910000002,60,20,20,20",
            "910000003,60,20,20,20",
            "910000004,60,15,25,20",
            "910000005,55,15,20,20",
            "910000006,55,15,20,20"
    })
    void hasLockedRoomAndFloorPopulations(
            int mapId,
            int total,
            int bottom,
            int middle,
            int top
    ) {
        ForgePermanentSpawnDefinition definition = ForgePermanentSpawnDefinitions.find(mapId).orElseThrow();

        assertEquals(total, definition.population());
        assertEquals(3, definition.groups().size());
        assertEquals(bottom, floorPopulation(definition, Floor.BOTTOM));
        assertEquals(middle, floorPopulation(definition, Floor.MIDDLE));
        assertEquals(top, floorPopulation(definition, Floor.TOP));
    }

    @Test
    void preservesLockedMobBreakdowns() {
        assertEquals(Map.of(
                GREEN_SNAIL, 5,
                BLUE_SNAIL, 5,
                RED_SNAIL, 5,
                ORANGE_MUSHROOM, 10,
                SLIME, 10,
                MANO, 9
        ), breakdown(FM1));
        assertEquals(Map.of(SILVER_SLIME, 60), breakdown(FM2));
        assertEquals(Map.of(SILVER_SLIME, 60), breakdown(FM3));
        assertEquals(Map.of(GHOST_PIRATE, 25, DUAL_GHOST_PIRATE, 35), breakdown(FM4));
        assertEquals(Map.of(SKELEGON, 40, ELDER_SKELEGON, 15), breakdown(FM5));
        assertEquals(Map.of(SKELEGON, 40, ELDER_SKELEGON, 15), breakdown(FM6));
    }

    @Test
    void everySpawnUsesAnActualFmPlatformAndFoothold() {
        for (ForgePermanentSpawnDefinition definition : ForgePermanentSpawnDefinitions.all()) {
            if (definition.mapId() > FM6) continue; // Ludi geometry is checked against its actual WZ in the integration test.
            definition.groups().forEach(group -> group.spawnPoints().forEach(point -> {
                Platform platform = platform(group.floor(), point.foothold());
                assertEquals(platform.y(), point.y(), "Unexpected y for " + point);
                assertTrue(point.x() > platform.x1() && point.x() < platform.x2(),
                        "Spawn x is not inside foothold " + point.foothold());
                assertEquals(platform.floorX1(), point.rx0());
                assertEquals(platform.floorX2(), point.rx1());
            }));
        }
    }

    @Test
    void mirrorsTheTrainingPopulationIntoFm7ThroughFm12() {
        for (int room = 7; room <= 12; room++) {
            assertEquals(breakdown(910000000 + room - 6), breakdown(910000000 + room));
        }
    }

    @Test
    void configuresFm3AsTheSecondSilverSlimeRoom() {
        ForgePermanentSpawnDefinition definition = ForgePermanentSpawnDefinitions.find(FM3).orElseThrow();
        assertEquals(60, definition.population());
        assertEquals(Map.of(SILVER_SLIME, 60), breakdown(FM3));
    }

    private static int floorPopulation(ForgePermanentSpawnDefinition definition, Floor floor) {
        return definition.groups().stream()
                .filter(group -> group.floor() == floor)
                .findFirst()
                .orElseThrow()
                .population();
    }

    private static Map<Integer, Integer> breakdown(int mapId) {
        Map<Integer, Integer> breakdown = new HashMap<>();
        ForgePermanentSpawnDefinitions.find(mapId).orElseThrow().groups().stream()
                .flatMap(group -> group.spawnPoints().stream())
                .forEach(point -> breakdown.merge(point.mobId(), point.count(), Integer::sum));
        return breakdown;
    }

    private static Platform platform(Floor floor, int foothold) {
        return switch (floor) {
            case BOTTOM -> switch (foothold) {
                case 65 -> new Platform(-270, -180, 34, -398, 938);
                case 64 -> new Platform(180, 270, 34, -398, 938);
                case 49 -> new Platform(720, 810, 34, -398, 938);
                case 61 -> new Platform(0, 90, 34, -398, 938);
                case 63 -> new Platform(270, 360, 34, -398, 938);
                default -> throw new AssertionError("Unexpected bottom foothold " + foothold);
            };
            case MIDDLE -> switch (foothold) {
                case 17 -> new Platform(-308, -232, -206, -308, 488);
                case 18 -> new Platform(-180, -90, -206, -308, 488);
                case 21 -> new Platform(-90, 0, -206, -308, 488);
                case 25 -> new Platform(0, 90, -206, -308, 488);
                case 27 -> new Platform(90, 180, -206, -308, 488);
                case 24 -> new Platform(180, 270, -206, -308, 488);
                case 19 -> new Platform(412, 488, -206, -308, 488);
                default -> throw new AssertionError("Unexpected middle foothold " + foothold);
            };
            case TOP -> switch (foothold) {
                case 9 -> new Platform(-263, -187, -416, -263, 803);
                case 6 -> new Platform(45, 135, -416, -263, 803);
                case 7 -> new Platform(225, 315, -416, -263, 803);
                case 15 -> new Platform(315, 405, -416, -263, 803);
                case 12 -> new Platform(727, 803, -416, -263, 803);
                default -> throw new AssertionError("Unexpected top foothold " + foothold);
            };
        };
    }

    private record Platform(int x1, int x2, int y, int floorX1, int floorX2) {
    }
}

package server.maps.permanent;

import server.maps.permanent.ForgePermanentSpawnDefinition.Floor;
import server.maps.permanent.ForgePermanentSpawnDefinition.SpawnGroup;
import server.maps.permanent.ForgePermanentSpawnDefinition.SpawnPoint;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Locked ForgeMS FM training-room layouts. Coordinates and footholds come from
 * the current v83 910000001-910000006 map data; all six rooms share geometry.
 * FM2 and FM3 intentionally share the same Silver Slime training layout.
 */
public final class ForgePermanentSpawnDefinitions {
    public static final int FM1 = 910000001;
    public static final int FM2 = 910000002;
    public static final int FM3 = 910000003;
    public static final int FM4 = 910000004;
    public static final int FM5 = 910000005;
    public static final int FM6 = 910000006;

    public static final int GREEN_SNAIL = 100100; // WZ name: Snail
    public static final int BLUE_SNAIL = 100101;
    public static final int RED_SNAIL = 130101;
    public static final int ORANGE_MUSHROOM = 1210102;
    public static final int SLIME = 210100;
    public static final int MANO = 2220000;
    public static final int SILVER_SLIME = 9400203; // Level-40 v83 variant
    public static final int PINK_TEDDY = 3110101;
    public static final int TOY_TROJAN = 3230305;
    public static final int MASTER_CHRONOS = 4230115;
    public static final int ROMBOT = 4130103;
    public static final int GHOST_PIRATE = 7140000;
    public static final int DUAL_GHOST_PIRATE = 7160000;
    public static final int SKELEGON = 8190003;
    public static final int ELDER_SKELEGON = 8190004; // WZ name: Skelosaurus

    private static final Location[] BOTTOM_3 = {
            new Location(-250, 34, 65, -398, 938),
            new Location(260, 34, 64, -398, 938),
            new Location(800, 34, 49, -398, 938)
    };
    private static final Location[] BOTTOM_4 = {
            new Location(-250, 34, 65, -398, 938),
            new Location(40, 34, 61, -398, 938),
            new Location(330, 34, 63, -398, 938),
            new Location(800, 34, 49, -398, 938)
    };
    private static final Location[] MIDDLE_3 = {
            new Location(-240, -206, 17, -308, 488),
            new Location(40, -206, 25, -308, 488),
            new Location(430, -206, 19, -308, 488)
    };
    private static final Location[] MIDDLE_4 = {
            new Location(-240, -206, 17, -308, 488),
            new Location(-40, -206, 21, -308, 488),
            new Location(160, -206, 27, -308, 488),
            new Location(430, -206, 19, -308, 488)
    };
    private static final Location[] MIDDLE_5 = {
            new Location(-260, -206, 17, -308, 488),
            new Location(-140, -206, 18, -308, 488),
            new Location(40, -206, 25, -308, 488),
            new Location(220, -206, 24, -308, 488),
            new Location(430, -206, 19, -308, 488)
    };
    private static final Location[] TOP_3 = {
            new Location(-220, -416, 9, -263, 803),
            new Location(270, -416, 7, -263, 803),
            new Location(760, -416, 12, -263, 803)
    };
    private static final Location[] TOP_4 = {
            new Location(-220, -416, 9, -263, 803),
            new Location(80, -416, 6, -263, 803),
            new Location(380, -416, 15, -263, 803),
            new Location(760, -416, 12, -263, 803)
    };

    private static final Map<Integer, ForgePermanentSpawnDefinition> DEFINITIONS = buildDefinitions();

    private ForgePermanentSpawnDefinitions() {
    }

    public static Optional<ForgePermanentSpawnDefinition> find(int mapId) {
        return Optional.ofNullable(DEFINITIONS.get(mapId));
    }

    public static Collection<ForgePermanentSpawnDefinition> all() {
        return DEFINITIONS.values();
    }

    private static Map<Integer, ForgePermanentSpawnDefinition> buildDefinitions() {
        Map<Integer, ForgePermanentSpawnDefinition> definitions = new LinkedHashMap<>();

        definitions.put(FM1, definition(FM1,
                group(Floor.BOTTOM, 5, BOTTOM_3, GREEN_SNAIL, BLUE_SNAIL, RED_SNAIL),
                group(Floor.MIDDLE, 5, MIDDLE_4, ORANGE_MUSHROOM, SLIME, ORANGE_MUSHROOM, SLIME),
                group(Floor.TOP, 3, TOP_3, MANO, MANO, MANO)));

        definitions.put(FM2, silverSlimeRoom(FM2));
        definitions.put(FM3, silverSlimeRoom(FM3));

        definitions.put(FM4, definition(FM4,
                group(Floor.BOTTOM, 5, BOTTOM_3, GHOST_PIRATE, DUAL_GHOST_PIRATE, GHOST_PIRATE),
                group(Floor.MIDDLE, 5, MIDDLE_5, DUAL_GHOST_PIRATE, GHOST_PIRATE, DUAL_GHOST_PIRATE,
                        GHOST_PIRATE, DUAL_GHOST_PIRATE),
                group(Floor.TOP, 5, TOP_4, GHOST_PIRATE, DUAL_GHOST_PIRATE, DUAL_GHOST_PIRATE,
                        DUAL_GHOST_PIRATE)));

        ForgePermanentSpawnDefinition fm5 = definition(FM5,
                group(Floor.BOTTOM, 5, BOTTOM_3, SKELEGON, SKELEGON, SKELEGON),
                group(Floor.MIDDLE, 5, MIDDLE_4, SKELEGON, ELDER_SKELEGON, SKELEGON, SKELEGON),
                group(Floor.TOP, 5, TOP_4, ELDER_SKELEGON, SKELEGON, ELDER_SKELEGON, SKELEGON));
        definitions.put(FM5, fm5);
        definitions.put(FM6, definition(FM6, fm5.groups().toArray(SpawnGroup[]::new)));

        for (int room = 1; room <= 6; room++) {
            int target = 910000006 + room;
            definitions.put(target, ForgeLudiTrainingLayouts.mirror(definitions.get(910000000 + room), target));
        }
        for(int room=13;room<=17;room++) {
            int target=910000000+room;
            definitions.put(target,ForgePerionTrainingLayouts.mirror(definitions.get(910000000+room-12),target));
        }
        return Map.copyOf(definitions);
    }

    private static ForgePermanentSpawnDefinition silverSlimeRoom(int mapId) {
        return definition(mapId,
                group(Floor.BOTTOM, 5, BOTTOM_4, SILVER_SLIME, SILVER_SLIME, SILVER_SLIME, SILVER_SLIME),
                group(Floor.MIDDLE, 5, MIDDLE_4, SILVER_SLIME, SILVER_SLIME, SILVER_SLIME, SILVER_SLIME),
                group(Floor.TOP, 5, TOP_4, SILVER_SLIME, SILVER_SLIME, SILVER_SLIME, SILVER_SLIME));
    }

    private static ForgePermanentSpawnDefinition definition(int mapId, SpawnGroup... groups) {
        return new ForgePermanentSpawnDefinition(mapId, List.of(groups));
    }

    private static SpawnGroup group(Floor floor, int count, Location[] locations, int... mobIds) {
        if (locations.length != mobIds.length) {
            throw new IllegalArgumentException("Every mob spawn needs a matching FM platform location");
        }

        SpawnPoint[] points = new SpawnPoint[mobIds.length];
        for (int i = 0; i < mobIds.length; i++) {
            Location location = locations[i];
            points[i] = new SpawnPoint(mobIds[i], count, location.x(), location.y(), location.foothold(),
                    location.rx0(), location.rx1(), i % 2);
        }
        return new SpawnGroup(floor, List.of(points));
    }

    private record Location(int x, int y, int foothold, int rx0, int rx1) {
    }
}

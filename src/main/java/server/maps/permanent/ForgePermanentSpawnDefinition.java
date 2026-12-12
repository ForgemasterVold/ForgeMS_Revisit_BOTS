package server.maps.permanent;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

/**
 * Immutable, data-driven permanent spawn layout for one map.
 */
public record ForgePermanentSpawnDefinition(int mapId, List<SpawnGroup> groups) {

    public ForgePermanentSpawnDefinition {
        if (mapId <= 0) {
            throw new IllegalArgumentException("mapId must be positive");
        }
        groups = List.copyOf(groups);
        if (groups.isEmpty()) {
            throw new IllegalArgumentException("A permanent spawn definition needs at least one group");
        }

        EnumSet<Floor> floors = EnumSet.noneOf(Floor.class);
        for (SpawnGroup group : groups) {
            if (!floors.add(group.floor())) {
                throw new IllegalArgumentException("Duplicate permanent spawn floor: " + group.floor());
            }
        }
    }

    public int population() {
        return groups.stream().mapToInt(SpawnGroup::population).sum();
    }

    public enum Floor {
        BOTTOM,
        MIDDLE,
        TOP
    }

    public record SpawnGroup(Floor floor, List<SpawnPoint> spawnPoints) {
        public SpawnGroup {
            Objects.requireNonNull(floor, "floor");
            spawnPoints = List.copyOf(spawnPoints);
            if (spawnPoints.isEmpty()) {
                throw new IllegalArgumentException("A permanent spawn group needs at least one spawn point");
            }
        }

        public int population() {
            return spawnPoints.stream().mapToInt(SpawnPoint::count).sum();
        }
    }

    public record SpawnPoint(
            int mobId,
            int count,
            int x,
            int y,
            int foothold,
            int rx0,
            int rx1,
            int facing
    ) {
        public SpawnPoint {
            if (mobId <= 0) {
                throw new IllegalArgumentException("mobId must be positive");
            }
            if (count <= 0) {
                throw new IllegalArgumentException("count must be positive");
            }
            if (foothold <= 0) {
                throw new IllegalArgumentException("foothold must be positive");
            }
            if (rx0 >= rx1 || x < rx0 || x > rx1) {
                throw new IllegalArgumentException("Spawn x must be inside valid movement bounds");
            }
            if (facing != 0 && facing != 1) {
                throw new IllegalArgumentException("facing must be 0 or 1");
            }
        }
    }
}

package server.maps.boss;

import constants.id.MobId;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Single inspectable registry for ForgeMS's permanent, per-channel boss arenas.
 * Map, mob, completion, ownership, and cooldown data live here so a future
 * @bosstimers command can report the exact same state used by the spawner.
 */
public enum ForgeBossEncounter {
    ZAKUM(
            "Zakum",
            240060100,
            Duration.ofSeconds(45),
            range(MobId.ZAKUM_1, MobId.ZAKUM_ARM_8),
            ids(MobId.ZAKUM_3),
            Set.of()
    ),
    HORNTAIL(
            "Horntail",
            240060200,
            Duration.ofSeconds(60),
            rangeWithExtras(MobId.HORNTAIL_HEAD_A, MobId.HORNTAIL, MobId.SUMMON_HORNTAIL),
            ids(MobId.HORNTAIL),
            Set.of()
    ),
    PAPULATUS(
            "Papulatus",
            220080001,
            Duration.ofSeconds(45),
            range(MobId.PAPULATUS_SPHERE, MobId.PAPULATUS),
            ids(MobId.PAPULATUS),
            Set.of()
    ),
    PIANUS(
            "Pianus",
            230040420,
            Duration.ofSeconds(45),
            ids(MobId.PIANUS_R),
            ids(MobId.PIANUS_R),
            ids(MobId.PIANUS_R, MobId.PIANUS_L)
    ),
    BALROG(
            "Balrog",
            280030000,
            Duration.ofSeconds(45),
            range(MobId.BALROG_BODY, MobId.BALROG_LEFT_CLAW_TRIGGER),
            Set.of(),
            Set.of()
    ),
    CRIMSON_BALROG(
            "Crimson Balrog",
            610030015,
            Duration.ofSeconds(45),
            ids(MobId.CRIMSON_BALROG),
            ids(MobId.CRIMSON_BALROG),
            ids(9400582)
    );

    private final String displayName;
    private final int mapId;
    private final Duration respawnDelay;
    private final Set<Integer> ownedMobIds;
    private final Set<Integer> terminalMobIds;
    private final Set<Integer> suppressedNativeMobIds;

    ForgeBossEncounter(
            String displayName,
            int mapId,
            Duration respawnDelay,
            Set<Integer> ownedMobIds,
            Set<Integer> terminalMobIds,
            Set<Integer> suppressedNativeMobIds
    ) {
        this.displayName = displayName;
        this.mapId = mapId;
        this.respawnDelay = respawnDelay;
        this.ownedMobIds = ownedMobIds;
        this.terminalMobIds = terminalMobIds;
        this.suppressedNativeMobIds = suppressedNativeMobIds;
    }

    public String displayName() {
        return displayName;
    }

    public int mapId() {
        return mapId;
    }

    public Duration respawnDelay() {
        return respawnDelay;
    }

    public Set<Integer> ownedMobIds() {
        return ownedMobIds;
    }

    public boolean isTerminalMob(int mobId) {
        return terminalMobIds.contains(mobId);
    }

    public boolean suppressesNativeMob(int mobId) {
        return suppressedNativeMobIds.contains(mobId);
    }

    public boolean isActiveMob(int mobId) {
        return switch (this) {
            case HORNTAIL -> (mobId >= MobId.HORNTAIL_HEAD_A && mobId <= MobId.HORNTAIL_TAIL)
                    || mobId == MobId.HORNTAIL
                    || mobId == MobId.SUMMON_HORNTAIL;
            case BALROG -> (mobId >= MobId.BALROG_BODY && mobId <= MobId.BALROG_RIGHT_CLAW)
                    || mobId == MobId.BALROG_LEFT_CLAW_TRIGGER;
            default -> ownedMobIds.contains(mobId);
        };
    }

    public Set<Integer> summoningReactorIds() {
        return switch (this) {
            case ZAKUM -> Set.of(2408003);
            case HORNTAIL -> Set.of(2401000);
            case PAPULATUS -> Set.of(2201004);
            case BALROG -> Set.of(2111001);
            default -> Set.of();
        };
    }

    public boolean isBalrogMultipartEncounter() {
        return this == BALROG;
    }

    public static Optional<ForgeBossEncounter> findByMapId(int mapId) {
        return Arrays.stream(values()).filter(encounter -> encounter.mapId == mapId).findFirst();
    }

    public static Collection<ForgeBossEncounter> all() {
        return Collections.unmodifiableList(Arrays.asList(values()));
    }

    private static Set<Integer> ids(int... mobIds) {
        LinkedHashSet<Integer> values = new LinkedHashSet<>();
        Arrays.stream(mobIds).forEach(values::add);
        return Collections.unmodifiableSet(values);
    }

    private static Set<Integer> range(int first, int last) {
        return rangeWithExtras(first, last);
    }

    private static Set<Integer> rangeWithExtras(int first, int last, int... extras) {
        LinkedHashSet<Integer> values = new LinkedHashSet<>();
        for (int mobId = first; mobId <= last; mobId++) {
            values.add(mobId);
        }
        Arrays.stream(extras).forEach(values::add);
        return Collections.unmodifiableSet(values);
    }
}

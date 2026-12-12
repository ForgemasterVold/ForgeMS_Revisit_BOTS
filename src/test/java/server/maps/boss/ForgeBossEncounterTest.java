package server.maps.boss;

import constants.id.MobId;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgeBossEncounterTest {

    @Test
    void registryHasOneUniqueSharedMapForEveryRequestedEncounter() {
        assertEquals(6, ForgeBossEncounter.all().size());
        Set<Integer> maps = new HashSet<>();
        for (ForgeBossEncounter encounter : ForgeBossEncounter.all()) {
            assertTrue(maps.add(encounter.mapId()), "Boss maps must be unique shared arenas");
            assertFalse(encounter.ownedMobIds().isEmpty());
        }
    }

    @Test
    void exactMapsAndCooldownsMatchTheForgeSpecification() {
        assertEncounter(ForgeBossEncounter.ZAKUM, 240060100, 45);
        assertEncounter(ForgeBossEncounter.HORNTAIL, 240060200, 60);
        assertEncounter(ForgeBossEncounter.PAPULATUS, 220080001, 45);
        assertEncounter(ForgeBossEncounter.PIANUS, 230040420, 45);
        assertEncounter(ForgeBossEncounter.BALROG, 280030000, 45);
        assertEncounter(ForgeBossEncounter.CRIMSON_BALROG, 610030015, 45);
    }

    @Test
    void pianusOwnsOnlyRightPianusAndSuppressesBothRetailVariants() {
        ForgeBossEncounter pianus = ForgeBossEncounter.PIANUS;
        assertEquals(Set.of(MobId.PIANUS_R), pianus.ownedMobIds());
        assertTrue(pianus.suppressesNativeMob(MobId.PIANUS_R));
        assertTrue(pianus.suppressesNativeMob(MobId.PIANUS_L));
    }

    @Test
    void crimsonBalrogSuppressesOnlyTheNativeGuardiansInItsSharedArena() {
        ForgeBossEncounter crimson = ForgeBossEncounter.CRIMSON_BALROG;
        assertTrue(crimson.suppressesNativeMob(9400582));
        assertFalse(crimson.suppressesNativeMob(MobId.CRIMSON_BALROG));
    }

    @Test
    void nativeItemReactorsAreDisabledOnlyInServiceOwnedSharedArenas() {
        assertEquals(Set.of(2408003), ForgeBossEncounter.ZAKUM.summoningReactorIds());
        assertEquals(Set.of(2401000), ForgeBossEncounter.HORNTAIL.summoningReactorIds());
        assertEquals(Set.of(2201004), ForgeBossEncounter.PAPULATUS.summoningReactorIds());
        assertEquals(Set.of(2111001), ForgeBossEncounter.BALROG.summoningReactorIds());
        assertTrue(ForgeBossEncounter.PIANUS.summoningReactorIds().isEmpty());
    }

    private static void assertEncounter(ForgeBossEncounter encounter, int mapId, int cooldownSeconds) {
        assertEquals(mapId, encounter.mapId());
        assertEquals(cooldownSeconds, encounter.respawnDelay().toSeconds());
        assertEquals(encounter, ForgeBossEncounter.findByMapId(mapId).orElseThrow());
    }
}

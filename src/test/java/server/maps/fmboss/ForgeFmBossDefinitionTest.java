package server.maps.fmboss;

import constants.id.MobId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgeFmBossDefinitionTest {

    @Test
    void preservesTheOriginalSeventeenSelectionIdsWhileExpandingTheMenu() {
        assertEquals(List.of(
                ForgeFmBossDefinition.MANO,
                ForgeFmBossDefinition.STUMPY,
                ForgeFmBossDefinition.FAUST,
                ForgeFmBossDefinition.MUSHMOM,
                ForgeFmBossDefinition.DYLE,
                ForgeFmBossDefinition.ZOMBIE_MUSHMOM,
                ForgeFmBossDefinition.TAE_ROON,
                ForgeFmBossDefinition.KING_SAGE_CAT,
                ForgeFmBossDefinition.ELIZA,
                ForgeFmBossDefinition.SNOWMAN,
                ForgeFmBossDefinition.CRIMSON_BALROG,
                ForgeFmBossDefinition.BLUE_MUSHMOM,
                ForgeFmBossDefinition.HEADLESS_HORSEMAN,
                ForgeFmBossDefinition.PIANUS,
                ForgeFmBossDefinition.BIGFOOT,
                ForgeFmBossDefinition.BLACK_CROW,
                ForgeFmBossDefinition.ANEGO
        ), ForgeFmBossDefinition.allDefinitions().subList(0,17));

        assertEquals(List.of(
                MobId.MANO,
                MobId.STUMPY,
                MobId.FAUST,
                MobId.MUSHMOM,
                MobId.DYLE,
                MobId.ZOMBIE_MUSHMOM,
                MobId.TAE_ROON,
                MobId.KING_SAGE_CAT,
                MobId.ELIZA,
                MobId.SNOWMAN,
                MobId.CRIMSON_BALROG,
                MobId.BLUE_MUSHMOM,
                MobId.HEADLESS_HORSEMAN,
                MobId.PIANUS_R,
                MobId.BIGFOOT,
                MobId.BLACK_CROW,
                MobId.ANEGO
        ), ForgeFmBossDefinition.allDefinitions().subList(0,17).stream()
                .map(ForgeFmBossDefinition::mobId)
                .toList());
    }

    @Test
    void fm18ThroughFm22AndTheRepurposedSalonAreConfigured() {
        assertEquals(Set.of(910000018, 910000019, 910000020, 910000021, 910000022, 100000104),
                ForgeFmBossSpawnerService.bossRoomIds());
        for (int room = 18; room <= 22; room++) {
            assertTrue(ForgeFmBossSpawnerService.isBossRoom(910000000 + room));
        }
        assertFalse(ForgeFmBossSpawnerService.isBossRoom(910000017));
        assertFalse(ForgeFmBossSpawnerService.isBossRoom(910000023));
    }

    @Test
    void menuIsConciseAndContainsAtLeastFifteenBosses() {
        String menu = ForgeFmBossSpawnerService.menuText();
        assertTrue(ForgeFmBossDefinition.menuOrder().size() >= 15);
        for (ForgeFmBossDefinition boss : ForgeFmBossDefinition.menuOrder()) {
            assertTrue(menu.contains("#L" + boss.ordinal() + "#" + boss.displayName() + "#l\r\n"));
        }
        assertTrue(menu.contains("Headless Horseman"));
        assertTrue(menu.contains("Black Crow"));
        assertTrue(ForgeFmBossDefinition.HEADLESS_HORSEMAN.menuEnabled());
        assertTrue(ForgeFmBossDefinition.BLACK_CROW.menuEnabled());
        assertTrue(ForgeFmBossDefinition.allDefinitions()
                .contains(ForgeFmBossDefinition.HEADLESS_HORSEMAN));
        assertTrue(ForgeFmBossDefinition.allDefinitions()
                .contains(ForgeFmBossDefinition.BLACK_CROW));
        for (String forbidden : List.of("Zakum", "Horntail", "Papulatus", "Pink Bean")) {
            assertFalse(menu.contains(forbidden));
        }
    }
}

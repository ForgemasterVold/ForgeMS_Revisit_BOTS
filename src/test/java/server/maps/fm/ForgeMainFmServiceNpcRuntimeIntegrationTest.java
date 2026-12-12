package server.maps.fm;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import server.ShopFactory;
import server.life.NPC;
import server.maps.MapFactory;
import server.maps.MapleMap;
import tools.DatabaseConnection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Opt-in production-path verification using the current WZ and local ForgeMS database. */
@EnabledIfSystemProperty(named = "forgems.fm.service.runtime.integration", matches = "true")
class ForgeMainFmServiceNpcRuntimeIntegrationTest {
    private static MapleMap map;

    @BeforeAll
    static void loadRuntimeMap() {
        assertTrue(DatabaseConnection.initializeConnectionPool(), "ForgeMS database must be available");
        map = MapFactory.loadMapFromWz(ForgeMainFmServiceNpc.MAIN_FREE_MARKET, 0, 99, null);
    }

    @AfterAll
    static void disposeMap() {
        if (map != null) {
            map.dispose();
        }
    }

    @Test
    void normalMapLoadInstallsExactlyOneNpcAtEveryDeclaredPlacement() {
        for (ForgeMainFmServiceNpc definition : ForgeMainFmServiceNpc.layout()) {
            NPC npc = map.getNPCById(definition.npcId());
            assertNotNull(npc, definition.serviceName() + " did not load");
            assertEquals(definition.position(), npc.getPosition());
            assertEquals(definition.foothold(), npc.getFh());
        }

        ForgeMainFmServiceNpcInstaller.installIfConfigured(map);
        for (ForgeMainFmServiceNpc definition : ForgeMainFmServiceNpc.layout()) {
            long count = map.getMapObjects().stream()
                    .filter(object -> object instanceof NPC npc && npc.getId() == definition.npcId())
                    .count();
            assertEquals(1, count, definition.serviceName() + " was duplicated");
        }
    }

    @Test
    void authoritativeQuickShopExistsForOlafBinding() {
        assertNotNull(ShopFactory.getInstance().getShop(9201060));
    }
}

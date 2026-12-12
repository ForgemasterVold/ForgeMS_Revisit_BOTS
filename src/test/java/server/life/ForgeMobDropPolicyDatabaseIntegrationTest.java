package server.life;

import config.YamlConfig;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import tools.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Opt-in verification against the configured ForgeMS database. Enable with
 * -Dforgems.drop.integration=true.
 */
@EnabledIfSystemProperty(named = "forgems.drop.integration", matches = "true")
class ForgeMobDropPolicyDatabaseIntegrationTest {
    @BeforeAll
    static void connectToForgeDatabase() {
        assertTrue(DatabaseConnection.initializeConnectionPool(), "ForgeMS database must be available");
    }

    @Test
    void liveMakerIngredientsLoadAndLiveDropsContainKeptAndRemovedRows() throws Exception {
        ForgeMobDropPolicy policy = ForgeMobDropPolicy.load(
                YamlConfig.config.server.FORGE_MOB_DROP_ITEM_ALLOWLIST);

        // This monster leftover is a live Maker ingredient outside the fallback
        // ranges, proving the database-driven ingredient set was loaded.
        assertFalse(policy.allows(4000030, 0));

        int kept = 0;
        int removed = 0;
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT itemid, questid FROM drop_data WHERE chance > 0");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                if (policy.allows(rs.getInt("itemid"), rs.getInt("questid"))) {
                    kept++;
                } else {
                    removed++;
                }
            }
        }

        assertTrue(kept > 0, "The live table must retain useful drops");
        assertTrue(removed > 0, "The live table must contain filtered junk drops");
    }
}

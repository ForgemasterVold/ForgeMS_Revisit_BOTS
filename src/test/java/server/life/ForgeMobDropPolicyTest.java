package server.life;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgeMobDropPolicyTest {
    private final ForgeMobDropPolicy policy = new ForgeMobDropPolicy(
            Set.of(4000030), Set.of(4009999));

    @Test
    void keepsRebirthEconomyDrops() {
        assertTrue(policy.allows(0, 0));
        assertTrue(policy.allows(1302000, 0));
        assertTrue(policy.allows(2040002, 0));
        assertTrue(policy.allows(2340000, 0));
        assertTrue(policy.allows(4000001, 0));
    }

    @Test
    void keepsBaseConsumablesButRemovesSkillBooksAndUnrelatedInventoryCategories() {
        assertTrue(policy.allows(2000000, 0));
        assertTrue(policy.allows(2020000, 0));
        assertFalse(policy.allows(2280000, 0));
        assertFalse(policy.allows(2290000, 0));
        assertFalse(policy.allows(3010000, 0));
        assertFalse(policy.allows(5000000, 0));
    }

    @Test
    void removesKnownAndDatabaseBackedCraftingMaterials() {
        assertFalse(policy.allows(4000030, 0));
        assertFalse(policy.allows(4004000, 0));
        assertFalse(policy.allows(4010000, 0));
        assertFalse(policy.allows(4130018, 0));
        assertFalse(policy.allows(4250000, 0));
        assertFalse(policy.allows(4260000, 0));
    }

    @Test
    void letsQuestEventAndConfiguredScavengerItemsOverrideFiltering() {
        assertTrue(policy.allows(2000000, 1000));
        assertTrue(policy.allows(4000030, 1000));
        assertTrue(policy.allows(4009999, 0));
        assertTrue(policy.allows(4000313, 0));
        assertTrue(policy.allows(4031019, 0));
    }
}

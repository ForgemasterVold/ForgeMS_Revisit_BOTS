package server.life;

import constants.id.MobId;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LifeFactoryBossHpBarTest {

    @Test
    void suppressesOnlyBossBarsMissingFromTheDistributedV83Client() {
        Set<Integer> configuredBossBars = Set.of(
                MobId.ZAKUM_1,
                MobId.BLACK_CROW,
                MobId.HEADLESS_HORSEMAN,
                MobId.BLUE_MUSHMOM,
                MobId.ANEGO,
                MobId.CRIMSON_BALROG
        );

        assertTrue(LifeFactory.shouldUseBossHpBar(MobId.ZAKUM_1, true, configuredBossBars));
        assertFalse(LifeFactory.shouldUseBossHpBar(MobId.BLACK_CROW, true, configuredBossBars));
        assertFalse(LifeFactory.shouldUseBossHpBar(MobId.HEADLESS_HORSEMAN, true, configuredBossBars));
        assertFalse(LifeFactory.shouldUseBossHpBar(MobId.ZAKUM_1, false, configuredBossBars));
        assertFalse(LifeFactory.shouldUseBossHpBar(MobId.BLUE_MUSHMOM, true, configuredBossBars));
        assertFalse(LifeFactory.shouldUseBossHpBar(MobId.ANEGO, true, configuredBossBars));
        assertTrue(LifeFactory.shouldUseBossHpBar(MobId.CRIMSON_BALROG, true, configuredBossBars));
    }
}

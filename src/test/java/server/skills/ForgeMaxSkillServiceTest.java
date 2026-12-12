package server.skills;

import client.SkillFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgeMaxSkillServiceTest {
    @BeforeAll
    static void loadSkills() {
        SkillFactory.loadAllSkills();
    }

    @Test
    void acceptsOnlySkillsFromTheRealCurrentJobTree() {
        assertTrue(ForgeMaxSkillService.isEligible(SkillFactory.getSkill(1001004), 100));
        assertFalse(ForgeMaxSkillService.isEligible(SkillFactory.getSkill(2001002), 100));
        assertFalse(ForgeMaxSkillService.isEligible(SkillFactory.getSkill(9001000), 100));
    }
}

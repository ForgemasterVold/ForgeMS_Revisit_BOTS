package client;

import constants.skills.UniversalFlashJump;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UniversalFlashJumpEntitlementTest {
    @BeforeAll
    static void loadSkills() {
        SkillFactory.loadAllSkills();
    }

    @Test
    void grantsAndRepairsAFreePermanentMaxLevelEntitlement() {
        Client client = mock(Client.class);
        when(client.getAccID()).thenReturn(1);
        Character character = Character.getDefault(client);

        assertTrue(character.ensureUniversalFlashJump());

        Skill flashJump = SkillFactory.getSkill(UniversalFlashJump.SKILL_ID);
        assertEquals(flashJump.getMaxLevel(), character.getSkillLevel(flashJump));
        assertEquals(flashJump.getMaxLevel(), character.getMasterLevel(flashJump));
        assertEquals(-1, character.getSkillExpiration(UniversalFlashJump.SKILL_ID));
        assertFalse(character.ensureUniversalFlashJump(), "An intact entitlement must remain idempotent");
    }

    @Test
    void skillResetCannotRemoveOrDowngradeTheEntitlement() {
        Client client = mock(Client.class);
        when(client.getAccID()).thenReturn(1);
        Character character = Character.getDefault(client);
        Skill flashJump = SkillFactory.getSkill(UniversalFlashJump.SKILL_ID);

        character.changeSkillLevel(flashJump, (byte) -1, 0, 0);

        assertEquals(flashJump.getMaxLevel(), character.getSkillLevel(flashJump));
        assertEquals(flashJump.getMaxLevel(), character.getMasterLevel(flashJump));
        assertEquals(-1, character.getSkillExpiration(UniversalFlashJump.SKILL_ID));
    }
}

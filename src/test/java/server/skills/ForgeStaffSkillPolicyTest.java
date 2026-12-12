package server.skills;

import client.Character;
import client.Job;
import client.Skill;
import client.SkillFactory;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForgeStaffSkillPolicyTest {
    private static Skill skill(int id, int max) {
        Skill skill = mock(Skill.class);
        when(skill.getId()).thenReturn(id);
        when(skill.getMaxLevel()).thenReturn(max);
        return skill;
    }
    @Test void superGmGetsBothStaffBooks() {
        assertTrue(ForgeMaxSkillService.isEligible(skill(9001000, 1), 910));
        assertTrue(ForgeMaxSkillService.isEligible(skill(9101000, 1), 910));
        assertTrue(ForgeMaxSkillService.isEligible(skill(9101005, 1), 910));
        assertTrue(ForgeMaxSkillService.isEligible(skill(9001001, 1), 910));
        assertTrue(ForgeMaxSkillService.isEligible(skill(9101008, 1), 910));
    }
    @Test void gmDoesNotGetSuperGmBook() {
        assertTrue(ForgeMaxSkillService.isEligible(skill(9001000, 1), 900));
        assertFalse(ForgeMaxSkillService.isEligible(skill(9101000, 1), 900));
    }
    @Test void ordinaryJobsCannotReceiveStaffSkills() {
        for (int job : new int[]{0, 100, 112, 200, 232, 312, 422, 512, 1000, 2112}) {
            assertFalse(ForgeMaxSkillService.isEligible(skill(9001000, 1), job));
            assertFalse(ForgeMaxSkillService.isEligible(skill(9101005, 1), job));
        }
    }
    @Test void staffSkillsUseWzMaximumAndPermanentDuration() {
        Character player = mock(Character.class);
        when(player.getJob()).thenReturn(Job.SUPERGM);
        when(player.isGM()).thenReturn(true);
        Skill roar = skill(9101008, 3);
        try (var factory = mockStatic(SkillFactory.class)) {
            factory.when(SkillFactory::getAllSkills).thenReturn(List.of(roar));
            assertEquals(1, ForgeMaxSkillService.maxCurrentJobSkills(player));
            verify(player).changeSkillLevel(roar, (byte) 3, 3, -1);
        }
    }
    @Test void staffJobIdAloneDoesNotGrantStaffSkills() {
        Character player = mock(Character.class);
        when(player.getJob()).thenReturn(Job.SUPERGM);
        Skill roar = skill(9101008, 3);
        try (var factory = mockStatic(SkillFactory.class)) {
            factory.when(SkillFactory::getAllSkills).thenReturn(List.of(roar));
            assertEquals(0, ForgeMaxSkillService.maxCurrentJobSkills(player));
            verify(player, never()).changeSkillLevel(any(), anyByte(), anyInt(), anyLong());
        }
    }
}

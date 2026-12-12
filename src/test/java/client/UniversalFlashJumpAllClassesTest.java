package client;

import constants.skills.UniversalFlashJump;
import net.packet.InPacket;
import net.server.channel.handlers.KeymapChangeHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class UniversalFlashJumpAllClassesTest {
    @BeforeAll static void loadSkills() { SkillFactory.loadAllSkills(); }

    @ParameterizedTest @EnumSource(Job.class)
    void bothEntitlementsAndBindingsWorkForEveryJob(Job job) {
        Client client=mock(Client.class);
        when(client.getAccID()).thenReturn(1);
        Character real=Character.getDefault(client);
        real.setJob(job);
        assertTrue(real.ensureUniversalFlashJump());
        for(int id:new int[]{4111006,14101004}) {
            Skill skill=SkillFactory.getSkill(id);
            assertNotNull(skill);
            assertEquals(skill.getMaxLevel(),real.getSkillLevel(skill));
            assertEquals(-1,real.getSkillExpiration(id));
            real.changeSkillLevel(skill,(byte)-1,0,0);
            assertEquals(skill.getMaxLevel(),real.getSkillLevel(skill));
            Character player=mock(Character.class);
            when(client.getPlayer()).thenReturn(player);
            when(player.getJob()).thenReturn(job);
            when(player.getSkillLevel(skill)).thenReturn((byte) skill.getMaxLevel());
            new KeymapChangeHandler().handlePacket(bindingPacket(id),client);
            verify(player).changeKeybinding(eq(45),argThat(k->k.getType()==1 && k.getAction()==id));
            verify(player,never()).changeJob(any());
        }
        assertFalse(real.ensureUniversalFlashJump());
        assertEquals(job,real.getJob());
    }

    @Test void unrelatedCrossJobSkillStillCannotBeBound() {
        Client client=mock(Client.class);
        Character player=mock(Character.class);
        Skill skill=mock(Skill.class);
        when(client.getPlayer()).thenReturn(player);
        when(player.getJob()).thenReturn(Job.BEGINNER);
        when(skill.getId()).thenReturn(4111005);
        try(MockedStatic<SkillFactory> factory=mockStatic(SkillFactory.class)) {
            factory.when(()->SkillFactory.getSkill(4111005)).thenReturn(skill);
            new KeymapChangeHandler().handlePacket(bindingPacket(4111005),client);
        }
        verify(player,never()).changeKeybinding(anyInt(),any());
    }

    @Test void unlearnedFlashJumpCannotBeBound() {
        for(int id:new int[]{4111006,14101004}) {
            Client client=mock(Client.class);
            Character player=mock(Character.class);
            when(client.getPlayer()).thenReturn(player);
            new KeymapChangeHandler().handlePacket(bindingPacket(id),client);
            verify(player,never()).changeKeybinding(anyInt(),any());
        }
    }

    private static InPacket bindingPacket(int id) {
        InPacket p=mock(InPacket.class);
        when(p.available()).thenReturn(17);
        when(p.readInt()).thenReturn(0,1,45,id);
        when(p.readByte()).thenReturn((byte)1);
        return p;
    }
}

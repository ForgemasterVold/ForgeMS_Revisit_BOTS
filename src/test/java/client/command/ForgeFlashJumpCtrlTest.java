package client.command;

import client.Character;
import client.Client;
import client.Skill;
import client.SkillFactory;
import client.command.commands.gm0.FlashJumpCommand;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ForgeFlashJumpCtrlTest {
    @Test void ctrlBindsNativeJumpAndGrantsTheSkill() {
        Client client=mock(Client.class);
        Character player=mock(Character.class);
        Skill skill=mock(Skill.class);
        when(client.getPlayer()).thenReturn(player);
        when(skill.getMaxLevel()).thenReturn(20);
        try(MockedStatic<SkillFactory> factory=mockStatic(SkillFactory.class)) {
            factory.when(()->SkillFactory.getSkill(4111006)).thenReturn(skill);
            new FlashJumpCommand().execute(client,new String[]{"ctrl"});
        }
        verify(player).changeSkillLevel(skill,(byte)20,20,-1);
        verify(player).changeKeybinding(eq(29),argThat(k->k.getType()==5 && k.getAction()==53));
        verify(client).sendPacket(any());
        verify(player,never()).changeJob(any());
    }
    @Test void missingSkillDoesNotChangeCtrl() {
        Client client=mock(Client.class);
        Character player=mock(Character.class);
        when(client.getPlayer()).thenReturn(player);
        try(MockedStatic<SkillFactory> factory=mockStatic(SkillFactory.class)) {
            factory.when(()->SkillFactory.getSkill(4111006)).thenReturn(null);
            new FlashJumpCommand().execute(client,new String[]{"CTRL"});
        }
        verify(player,never()).changeKeybinding(anyInt(),any());
        verify(client,never()).sendPacket(any());
    }
    @Test void invalidArgumentsDoNotChangeCtrl() {
        Client client=mock(Client.class);
        Character player=mock(Character.class);
        when(client.getPlayer()).thenReturn(player);
        new FlashJumpCommand().execute(client,new String[]{"CTRL","invalid"});
        verify(player,never()).changeKeybinding(anyInt(),any());
    }
}

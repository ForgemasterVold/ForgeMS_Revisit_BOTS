package client.command;
import client.Character;
import client.Client;
import org.junit.jupiter.api.Test;
import scripting.npc.NPCScriptManager;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class GmForgeCommandTest {
    @Test void staffAliasesOpenTheNativeRewardNpc() {
        for(String alias:new String[]{"scrollforge","gmforge"}) {
            Client c=mock(Client.class);Character p=mock(Character.class);when(c.getPlayer()).thenReturn(p);when(c.tryacquireClient()).thenReturn(true);when(p.gmLevel()).thenReturn(3);NPCScriptManager npcs=mock(NPCScriptManager.class);
            try(var managers=mockStatic(NPCScriptManager.class)) {
                managers.when(NPCScriptManager::getInstance).thenReturn(npcs);CommandsExecutor.getInstance().handle(c,"!"+alias);verify(npcs).start(c,9200000,"gm_scroll_forge",p);verify(c).releaseClient();
            }
        }
    }
    @Test void ordinaryPlayerCannotInvokeStaffForge() {
        Client c=mock(Client.class);Character p=mock(Character.class);when(c.getPlayer()).thenReturn(p);when(c.tryacquireClient()).thenReturn(true);NPCScriptManager npcs=mock(NPCScriptManager.class);
        try(var managers=mockStatic(NPCScriptManager.class)) {
            managers.when(NPCScriptManager::getInstance).thenReturn(npcs);CommandsExecutor.getInstance().handle(c,"@scrollforge");verifyNoInteractions(npcs);
        }
    }
}

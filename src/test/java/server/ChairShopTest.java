package server;
import client.Client;
import client.Character;
import client.command.CommandsExecutor;
import client.command.commands.gm0.ChairShopCommand;
import org.junit.jupiter.api.Test;
import server.maps.fm.ForgeMainFmServiceNpc;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ChairShopTest {
 @Test void playerCommandOpensTheSamePagedNpcMenuAsShanks() {
  Client client=mock(Client.class);Character player=mock(Character.class);when(client.getPlayer()).thenReturn(player);var manager=mock(scripting.npc.NPCScriptManager.class);
  try(var managers=mockStatic(scripting.npc.NPCScriptManager.class)){
   managers.when(scripting.npc.NPCScriptManager::getInstance).thenReturn(manager);
   new ChairShopCommand().execute(client,new String[0]);verify(manager).start(client,22000,"forge_chair_shop",player);
  }
 }
 @Test void shanksRouteAndEmbeddedDialogueOverrideArePresentOnlyInFm() {
  var definition=ForgeMainFmServiceNpc.find(910000000,22000);assertNotNull(definition);assertEquals("forge_chair_shop",definition.scriptName());assertNull(ForgeMainFmServiceNpc.find(60000,22000));assertTrue(ForgeMainFmServiceNpc.clientScriptOverrides().containsKey(22000));
  assertTrue(CommandsExecutor.getInstance().getClass()!=null);
 }
}

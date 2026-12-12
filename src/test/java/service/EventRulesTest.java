package service;
import client.Character;
import client.Client;
import client.command.CommandsExecutor;
import net.server.Server;
import org.junit.jupiter.api.Test;
import tools.PacketCreator;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class EventRulesTest {
 @Test void ownerRulesCoverEveryEventAndBroadcastWithTheInvokingGmName(){
  Character gm=mock(Character.class);when(gm.gmLevel()).thenReturn(2);when(gm.isLoggedinWorld()).thenReturn(true);when(gm.getName()).thenReturn("HostGM");when(gm.getWorld()).thenReturn(3);Server server=mock(Server.class);
  try(var servers=mockStatic(Server.class);var packets=mockStatic(PacketCreator.class)){
   servers.when(Server::getInstance).thenReturn(server);
   for(var event:GmEventService.HostedEvent.values())ForgeEventRulesService.announce(gm,event);
   verify(gm,never()).dropMessage(anyInt(),anyString());verify(server,atLeast(40)).broadcastMessage(eq(3),any());
   packets.verify(()->PacketCreator.serverNotice(eq(6),startsWith("[HostGM] Hide & Seek:")),atLeastOnce());
   packets.verify(()->PacketCreator.serverNotice(eq(6),contains("4 IOC")),atLeastOnce());
  }
 }
 @Test void atStartEventIsAnExplicitStaffAliasButNotAPlayerPrivilege(){
  Client client=mock(Client.class);Character gm=mock(Character.class);when(client.getPlayer()).thenReturn(gm);when(client.tryacquireClient()).thenReturn(true);when(gm.gmLevel()).thenReturn(2);GmEventService events=mock(GmEventService.class);
  try(var services=mockStatic(GmEventService.class)){
   services.when(GmEventService::getInstance).thenReturn(events);when(events.startCurrentMap(gm,50)).thenReturn(GmEventService.EventResult.failure("probe"));
   CommandsExecutor.getInstance().handle(client,"@startevent");verify(events).startCurrentMap(gm,50);
   clearInvocations(events);when(gm.gmLevel()).thenReturn(0);CommandsExecutor.getInstance().handle(client,"@startevent");verifyNoInteractions(events);
  }
 }
}

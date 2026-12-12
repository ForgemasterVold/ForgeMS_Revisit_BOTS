package service;
import client.Character;
import client.Client;
import net.server.Server;
import net.server.channel.Channel;
import org.junit.jupiter.api.Test;
import server.maps.MapleMap;
import server.maps.MapManager;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class EventRoutingTest {
 @Test void everyHostedChoiceAndTheChatStartWarpHostIntoTheOxLobby(){
  for(var event:GmEventService.HostedEvent.values()){
   Client c=mock(Client.class);Character gm=mock(Character.class);Channel channel=mock(Channel.class);MapManager maps=mock(MapManager.class);MapleMap lobby=mock(MapleMap.class);Server server=mock(Server.class);
   when(gm.gmLevel()).thenReturn(2);when(gm.isLoggedinWorld()).thenReturn(true);when(gm.getClient()).thenReturn(c);when(c.getChannelServer()).thenReturn(channel);when(channel.getMapFactory()).thenReturn(maps);when(maps.getMap(109020001)).thenReturn(lobby);when(channel.getId()).thenReturn(1);
   try(var servers=mockStatic(Server.class)){servers.when(Server::getInstance).thenReturn(server);var result=GmEventService.getInstance().startHostedEvent(gm,event,50);assertTrue(result.success());assertEquals(109020001,result.mapId());verify(gm).changeMap(lobby);verify(channel).setEvent(argThat(e->e.getMapId()==109020001&&e.getName().equals(event.displayName())));}
  }
 }
 @Test void failedHostWarpDoesNotPublishAnEvent(){
  Client c=mock(Client.class);Character gm=mock(Character.class);Channel channel=mock(Channel.class);MapManager maps=mock(MapManager.class);MapleMap lobby=mock(MapleMap.class);when(gm.gmLevel()).thenReturn(2);when(gm.isLoggedinWorld()).thenReturn(true);when(gm.getClient()).thenReturn(c);when(c.getChannelServer()).thenReturn(channel);when(channel.getMapFactory()).thenReturn(maps);when(maps.getMap(109020001)).thenReturn(lobby);doThrow(new IllegalStateException("warp failed")).when(gm).changeMap(lobby);
  assertFalse(GmEventService.getInstance().startCurrentMap(gm,50).success());verify(channel,never()).setEvent(any());
 }
}

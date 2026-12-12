package net.server.channel.handlers;
import client.Client;
import client.Character;
import client.command.commands.gm0.JoinEventCommand;
import net.server.channel.Channel;
import org.junit.jupiter.api.Test;
import server.events.gm.Event;
import server.maps.MapleMap;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class JoinEventDestinationTest {
 @Test void registrationWarpsTheJoiningPlayerToTheSameOxLobby(){
  Client c=mock(Client.class);Character player=mock(Character.class);Channel channel=mock(Channel.class);MapleMap map=mock(MapleMap.class);Event event=new Event(109020001,50,"Hide & Seek");
  when(c.getPlayer()).thenReturn(player);when(c.getChannelServer()).thenReturn(channel);when(channel.getEvent()).thenReturn(event);when(player.getMap()).thenReturn(map);when(player.getMapId()).thenReturn(910000000);
  new JoinEventCommand().execute(c,new String[0]);verify(player).saveLocation("EVENT");verify(player).changeMap(109020001);assertEquals(49,event.getLimit());
 }
}

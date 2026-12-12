package client.command;
import client.Client;
import client.Character;
import client.command.commands.gm2.StaffCommandSupport;
import net.server.channel.Channel;
import org.junit.jupiter.api.Test;
import server.maps.MapManager;
import server.maps.MapleMap;
import static org.mockito.Mockito.*;
class ResetFmCommandTest {
 @Test void anInternCanResetTheCurrentTrainingRoomThroughTheRealDispatcher(){
  Client c=mock(Client.class);Character gm=mock(Character.class);Channel channel=mock(Channel.class);MapManager maps=mock(MapManager.class);MapleMap map=mock(MapleMap.class);
  when(c.getPlayer()).thenReturn(gm);when(c.tryacquireClient()).thenReturn(true);when(gm.gmLevel()).thenReturn(2);when(gm.getMapId()).thenReturn(910000008);when(c.getChannelServer()).thenReturn(channel);when(channel.getMapFactory()).thenReturn(maps);when(maps.getMap(910000008)).thenReturn(map);when(map.resetForgeTrainingMobs()).thenReturn(60);
  try(var audit=mockStatic(StaffCommandSupport.class)){CommandsExecutor.getInstance().handle(c,"!resetfm");verify(map).resetForgeTrainingMobs();verify(c).releaseClient();}
 }
 @Test void resetRefusesUnconfiguredRooms(){
  Client c=mock(Client.class);Character gm=mock(Character.class);when(c.getPlayer()).thenReturn(gm);when(c.tryacquireClient()).thenReturn(true);when(gm.gmLevel()).thenReturn(2);
  CommandsExecutor.getInstance().handle(c,"!resetfm 18");verify(c,never()).getChannelServer();
 }
}

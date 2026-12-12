package server.maps;
import client.Character;
import client.Client;
import net.packet.Packet;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class MapDepartureVisibilityTest {
    void field(Object o,String name,Object value)throws Exception{Field f=MapleMap.class.getDeclaredField(name);f.setAccessible(true);f.set(o,value);}
    @Test void hiddenDepartureClearsBothOrdinaryAndGmObserverViews()throws Exception {
        MapleMap map=mock(MapleMap.class,CALLS_REAL_METHODS);Character leaving=mock(Character.class);Character ordinary=mock(Character.class),gm=mock(Character.class);Client client=mock(Client.class,RETURNS_DEEP_STUBS);
        when(leaving.getClient()).thenReturn(client);when(leaving.getId()).thenReturn(10);when(leaving.getObjectId()).thenReturn(10);when(leaving.isHidden()).thenReturn(true);
        when(ordinary.getId()).thenReturn(11);when(gm.getId()).thenReturn(12);when(gm.isGM()).thenReturn(true);
        var lock=new ReentrantReadWriteLock();field(map,"chrRLock",lock.readLock());field(map,"chrWLock",lock.writeLock());field(map,"characters",new LinkedHashSet<>(List.of(leaving,ordinary,gm)));
        doNothing().when(map).removeMapObject(10);
        map.removePlayer(leaving);
        verify(ordinary).sendPacket(any(Packet.class));verify(gm).sendPacket(any(Packet.class));verify(ordinary).removeVisibleMapObject(leaving);verify(gm).removeVisibleMapObject(leaving);assertFalse(map.getCharacters().contains(leaving));
    }
}

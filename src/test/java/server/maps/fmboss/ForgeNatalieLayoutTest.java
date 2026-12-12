package server.maps.fmboss;

import org.junit.jupiter.api.Test;
import server.life.NPC;
import server.maps.MapleMap;
import server.maps.FootholdTree;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import server.maps.MapObject;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForgeNatalieLayoutTest {
    private NPC npc(int id) { return new NPC(id, new server.life.NPCStats("available")); }

    @Test void allSnowRoomsInstallNatalieOnceAtVerifiedFoothold() {
        for(int id=910000018;id<=910000022;id++) {
            MapleMap map=mock(MapleMap.class);when(map.getId()).thenReturn(id);
            List<MapObject> objects=new ArrayList<>();
            when(map.containsNPC(1012103)).thenAnswer(a->!objects.isEmpty());
            doAnswer(a->{objects.add(a.getArgument(0));return null;}).when(map).addMapObject(any(NPC.class));
            ForgeFmBossSpawnerService.installNpcIfConfigured(map,this::npc);
            ForgeFmBossSpawnerService.installNpcIfConfigured(map,this::npc);
            assertEquals(1,objects.size());NPC n=(NPC)objects.getFirst();
            assertEquals(1012103,n.getId());assertEquals(new Point(420,94),n.getPosition());assertEquals(20,n.getFh());
        }
    }

    @Test void salonKeepsNatalieAndRemovesEveryOtherNpc() {
        MapleMap map=mock(MapleMap.class);when(map.getId()).thenReturn(100000104);
        NPC natalie=npc(1012103);
        when(map.getMapObjects()).thenReturn(List.of(natalie,npc(1012104),npc(1012117),npc(9000069)));
        when(map.containsNPC(1012103)).thenReturn(true);
        when(map.getNPCById(1012103)).thenReturn(natalie);
        when(map.getFootholds()).thenReturn(mock(FootholdTree.class));
        ForgeFmBossSpawnerService.installNpcIfConfigured(map,id->{throw new AssertionError("Duplicate Natalie");});
        verify(map).destroyNPC(1012104);verify(map).destroyNPC(1012117);verify(map).destroyNPC(9000069);
        verify(map,never()).destroyNPC(1012103);
        assertTrue(ForgeFmBossSpawnerService.isCompatibleMap(map));
    }

    @Test void missingSalonNatalieUsesSalonGroundRatherThanFmCoordinates() {
        MapleMap map=mock(MapleMap.class);when(map.getId()).thenReturn(100000104);
        ForgeFmBossSpawnerService.installNpcIfConfigured(map,this::npc);
        var capture=org.mockito.ArgumentCaptor.forClass(NPC.class);verify(map).addMapObject(capture.capture());
        assertEquals(new Point(7,182),capture.getValue().getPosition());assertEquals(29,capture.getValue().getFh());
    }

    @Test void otherMapsRemainUntouchedAndSalonIsABossRoom() {
        MapleMap map=mock(MapleMap.class);when(map.getId()).thenReturn(910000017);
        ForgeFmBossSpawnerService.installNpcIfConfigured(map,id->{throw new AssertionError("Unexpected spawn");});
        verify(map,never()).destroyNPC(anyInt());verify(map,never()).addMapObject(any());
        assertTrue(ForgeFmBossSpawnerService.isBossRoom(100000104));
        assertFalse(ForgeFmBossSpawnerService.isCompatibleMap(null));
    }
}

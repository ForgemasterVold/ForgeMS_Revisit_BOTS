package server.maps.fm;

import org.junit.jupiter.api.Test;
import server.life.NPC;
import server.maps.MapleMap;
import java.awt.Point;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ForgeMainFmNpcInstallerTest {
    private NPC npc(int id) {
        NPC npc = mock(NPC.class);
        AtomicReference<Point> position = new AtomicReference<>(new Point());
        AtomicInteger foothold = new AtomicInteger();
        when(npc.getId()).thenReturn(id);
        when(npc.getName()).thenReturn("service " + id);
        when(npc.getPosition()).thenAnswer(call -> position.get());
        when(npc.getFh()).thenAnswer(call -> foothold.get());
        doAnswer(call -> { position.set(call.getArgument(0)); return null; }).when(npc).setPosition(any(Point.class));
        doAnswer(call -> { foothold.set(call.getArgument(0)); return null; }).when(npc).setFh(anyInt());
        return npc;
    }
    private MapleMap map(Map<Integer, NPC> npcs) {
        MapleMap map = mock(MapleMap.class);
        when(map.getId()).thenReturn(910000000);
        when(map.getNPCById(anyInt())).thenAnswer(call -> npcs.get(call.getArgument(0)));
        doAnswer(call -> { NPC npc = call.getArgument(0); npcs.put(npc.getId(), npc); return null; })
                .when(map).addMapObject(any(NPC.class));
        doAnswer(call -> { npcs.remove(call.getArgument(0)); return null; }).when(map).destroyNPC(anyInt());
        return map;
    }
    @Test void installsOriginalSevenPlacementsIdempotently() {
        Map<Integer, NPC> npcs = new HashMap<>();
        MapleMap map = map(npcs);
        ForgeMainFmServiceNpcInstaller.installIfConfigured(map, this::npc);
        ForgeMainFmServiceNpcInstaller.installIfConfigured(map, this::npc);
        assertEquals(7, npcs.size());
        verify(map, times(7)).addMapObject(any(NPC.class));
        for (var definition : ForgeMainFmServiceNpc.layout()) {
            assertEquals(definition.position(), npcs.get(definition.npcId()).getPosition());
            assertEquals(definition.foothold(), npcs.get(definition.npcId()).getFh());
        }
    }
    @Test void repositionsDesignatedServiceButLeavesUnrelatedNpc() {
        Map<Integer, NPC> npcs = new HashMap<>();
        NPC unrelated = npc(9999999);
        npcs.put(unrelated.getId(), unrelated);
        npcs.put(1012000, npc(1012000));
        MapleMap map = map(npcs);
        ForgeMainFmServiceNpcInstaller.installIfConfigured(map, this::npc);
        assertSame(unrelated, npcs.get(9999999));
        verify(map).destroyNPC(1012000);
        verify(map, never()).destroyNPC(9999999);
    }
    @Test void ignoresOtherMaps() {
        MapleMap map = mock(MapleMap.class);
        when(map.getId()).thenReturn(100000000);
        ForgeMainFmServiceNpcInstaller.installIfConfigured(map, id -> { fail("Unexpected NPC load"); return null; });
        verify(map, never()).addMapObject(any());
    }
}

package server.maps.fmboss;
import org.junit.jupiter.api.Test;
import server.life.*;
import server.maps.*;
import java.awt.Point;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static server.maps.fmboss.ForgeFmBossSpawnerService.*;
import static server.maps.fmboss.ForgeFmBossSpawnerService.SpawnStatus.*;

class ForgeNatalieMultiSpawnTest {
    static class Room {
        final MapleMap map=mock(MapleMap.class);
        final List<Monster> mobs=new CopyOnWriteArrayList<>();
        final AtomicInteger oid=new AtomicInteger();
        Room() {
            NPC npc=mock(NPC.class);when(npc.getPosition()).thenReturn(new Point(420,94));
            when(map.getId()).thenReturn(FM18);when(map.containsNPC(HROTHGAR_NPC_ID)).thenReturn(true);
            when(map.getNPCById(HROTHGAR_NPC_ID)).thenReturn(npc);
            FootholdTree tree=new FootholdTree(new Point(-500,-500),new Point(1500,500));
            tree.insert(new Foothold(new Point(360,94),new Point(450,94),20));
            when(map.getFootholds()).thenReturn(tree);when(map.getPointBelow(any())).thenReturn(new Point(420,94));
            when(map.getAllMonsters()).thenAnswer(i->new ArrayList<>(mobs));
            when(map.getMonsterByOid(anyInt())).thenAnswer(i->mobs.stream().filter(m->m.getObjectId()==i.<Integer>getArgument(0)).findFirst().orElse(null));
            doAnswer(i->{mobs.add(i.getArgument(0));return null;}).when(map).spawnMonsterOnGroundBelow(any(),any());
        }
        SpawnResult spawn(int selection,int quantity) {
            try(var factory=mockStatic(LifeFactory.class)) {
                factory.when(()->LifeFactory.getMonster(anyInt())).thenAnswer(i->{
                    Monster m=mock(Monster.class);when(m.getId()).thenReturn(i.getArgument(0));
                    when(m.getObjectId()).thenReturn(oid.incrementAndGet());when(m.getMap()).thenReturn(map);when(m.isAlive()).thenReturn(true);return m;
                });
                return summon(map,selection,quantity);
            }
        }
    }
    @Test void batchFifteenSucceedsAndSixteenthIsRejected() {
        Room r=new Room();assertEquals(SPAWNED,r.spawn(0,15).status());assertEquals(15,r.mobs.size());
        assertEquals(OCCUPIED,r.spawn(0,1).status());assertEquals(15,r.mobs.size());
        assertEquals(15,new HashSet<>(r.mobs).size());
        r.mobs.forEach(m->{verify(m).setFh(20);verify(m).setCy(94);verify(m).setRx0(360);verify(m).setRx1(450);});
    }
    @Test void eachBossHasItsOwnFifteenSlots() {
        Room r=new Room();assertEquals(SPAWNED,r.spawn(0,15).status());assertEquals(SPAWNED,r.spawn(1,15).status());
        assertEquals(30,r.mobs.size());assertEquals(OCCUPIED,r.spawn(1,1).status());
    }
    @Test void partialCapacityRejectsOversizedBatchWithoutSpawning() {
        Room r=new Room();r.spawn(0,14);assertEquals(OCCUPIED,r.spawn(0,2).status());assertEquals(14,r.mobs.size());
        assertEquals(1,remainingCapacity(r.map,0));assertEquals(SPAWNED,r.spawn(0,1).status());
    }
    @Test void invalidQuantitiesCannotBypassLimit() {
        Room r=new Room();for(int q:new int[]{Integer.MIN_VALUE,-1,0,16,Integer.MAX_VALUE})assertEquals(INVALID_QUANTITY,r.spawn(0,q).status());
        assertTrue(r.mobs.isEmpty());
    }
    @Test void deadAndRemovedBossesFreeSlotsWithoutACachedCounter() {
        Room r=new Room();r.spawn(0,15);when(r.mobs.getFirst().isAlive()).thenReturn(false);
        assertEquals(SPAWNED,r.spawn(0,1).status());assertEquals(OCCUPIED,r.spawn(0,1).status());
        r.mobs.clear();assertEquals(SPAWNED,r.spawn(0,15).status());
    }
    @Test void roomsHaveIndependentLimits() {
        Room first=new Room(),second=new Room();first.spawn(0,15);assertEquals(SPAWNED,second.spawn(0,15).status());
    }
    @Test void simultaneousRequestsCannotExceedFifteen() throws Exception {
        Room r=new Room();try(var pool=Executors.newFixedThreadPool(8)) {
            List<Callable<SpawnStatus>> calls=new ArrayList<>();for(int n=0;n<24;n++)calls.add(()->r.spawn(0,1).status());
            var results=pool.invokeAll(calls);int success=0;for(var f:results)if(f.get()==SPAWNED)success++;
            assertEquals(15,success);assertEquals(15,r.mobs.size());
        }
    }
    @Test void failureAfterInsertionRemovesOnlyTheFailedNewMonster() {
        Room r=new Room();
        doAnswer(i->{r.mobs.add(i.getArgument(0));throw new IllegalStateException("simulated timer failure");}).when(r.map).spawnMonsterOnGroundBelow(any(),any());
        doAnswer(i->{r.mobs.remove(i.getArgument(0));return null;}).when(r.map).killMonster(any(),isNull(),eq(false),eq(0),eq((short)0));
        assertEquals(FAILED,r.spawn(0,1).status());assertTrue(r.mobs.isEmpty());
    }
    @Test void invalidBossAndMissingGroundDoNotSpawnAnything() {
        Room r=new Room();assertEquals(INVALID_SELECTION,r.spawn(-1,1).status());
        when(r.map.getPointBelow(any())).thenReturn(null);assertEquals(FAILED,r.spawn(0,1).status());assertTrue(r.mobs.isEmpty());
    }
}

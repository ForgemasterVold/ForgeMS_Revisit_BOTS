package server.maps.permanent;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class LudiTrainingMirrorTest {
    @Test void allSixLudiRoomsMirrorTheOriginalMobsCountsAndThreeFloors() {
        assertEquals(12,ForgePermanentSpawnDefinitions.all().size());
        for(int room=1;room<=6;room++) {
            var old=ForgePermanentSpawnDefinitions.find(910000000+room).orElseThrow();
            var copy=ForgePermanentSpawnDefinitions.find(910000006+room).orElseThrow();
            assertEquals(old.population(),copy.population());assertEquals(3,copy.groups().size());
            for(int g=0;g<3;g++) {
                var a=old.groups().get(g);var b=copy.groups().get(g);assertEquals(a.floor(),b.floor());assertEquals(a.population(),b.population());
                for(int i=0;i<a.spawnPoints().size();i++) {
                    var x=a.spawnPoints().get(i);var y=b.spawnPoints().get(i);
                    assertEquals(x.mobId(),y.mobId());assertEquals(x.count(),y.count());assertEquals(x.facing(),y.facing());
                    assertTrue(y.x()<0);assertEquals(switch(b.floor()){case BOTTOM->102;case MIDDLE->-108;case TOP->-318;},y.y());
                }
            }
        }
    }
}

package server.life;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.awt.Point;
import static org.junit.jupiter.api.Assertions.*;
class PlayerNpcBoundsTest {
    @Test void legacyReversedBoundsAreNormalizedWithoutChangingChosenPositionOrAppearance() {
        var npc=new PlayerNPC("Tester",9901910,20000,30000,0,(byte)0,Map.of(),0,20,170,70,120,68,12);
        assertEquals(70,npc.getRX0());assertEquals(170,npc.getRX1());assertEquals(new Point(120,68),npc.getPosition());assertEquals(20,npc.getFH());
    }
    @Test void alreadyOrderedMovementBoundsArePreserved() {
        var npc=new PlayerNPC("Tester",9901910,20000,30000,0,(byte)0,Map.of(),0,20,-50,50,0,33,1);
        assertEquals(-50,npc.getRX0());assertEquals(50,npc.getRX1());assertEquals(new Point(0,33),npc.getPosition());
    }
}

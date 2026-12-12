package server.maps.permanent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import server.TimerManager;
import server.life.LifeFactory;
import server.maps.MapFactory;
import server.maps.MapleMap;
import tools.DatabaseConnection;
import static org.junit.jupiter.api.Assertions.*;
@EnabledIfSystemProperty(named="forgems.fm.boss.runtime.integration",matches="true")
class TrainingResetRuntimeTest {
 @Test void resetsOnlyTheManagedPopulationAndDoesNotDuplicateAfterRepeatedResets()throws Exception{
  assertTrue(DatabaseConnection.initializeConnectionPool());TimerManager.getInstance().start();
  MapleMap map=MapFactory.loadMapFromWz(910000002,0,1,null);
  try{
   assertEquals(60,map.countMonsters());var extra=LifeFactory.getMonster(100100);extra.setPosition(new java.awt.Point(-300,94));map.spawnMonster(extra);
   for(int round=0;round<3;round++){assertEquals(60,map.resetForgeTrainingMobs());assertEquals(61,map.countMonsters());assertSame(extra,map.getMonsterByOid(extra.getObjectId()));}
   map.killAllMonsters();assertEquals(0,map.countMonsters());assertEquals(0,map.resetForgeTrainingMobs());assertEquals(60,map.countMonsters());Thread.sleep(36000);assertEquals(60,map.countMonsters(),"Cancelled old reset generations must never spawn duplicates");
  }finally{map.dispose();TimerManager.getInstance().stop();}
 }
}

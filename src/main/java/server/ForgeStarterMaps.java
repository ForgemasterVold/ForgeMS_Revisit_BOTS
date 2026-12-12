package server;
import java.awt.Point;
import server.life.LifeFactory;
import server.maps.MapleMap;
import tools.PacketCreator;
/** Native geometry/assets only; installed once by MapFactory per ordinary map instance. */
public final class ForgeStarterMaps {
 private ForgeStarterMaps(){}
 public static void install(MapleMap map){
  if(map.getId()!=ForgeStarterService.START&&map.getId()!=ForgeStarterService.FIELD)return;
  // Dangerous Forest is the shared start and hunt map. Keep only Mai here.
  for (var object : map.getMapObjectsInRange(new Point(0,0), Double.POSITIVE_INFINITY, java.util.List.of(server.maps.MapObjectType.NPC)))
   map.destroyNPC(((server.life.NPC)object).getId());
  Point seed=new Point(100,190);
  var fh=map.getFootholds().findBelow(seed);if(fh==null)throw new IllegalStateException("No starter foothold");
  Point pos=new Point(seed.x,fh.calculateFooting(seed.x));var npc=LifeFactory.getNPC(2101);if(npc==null||"MISSINGNO".equals(npc.getName()))throw new IllegalStateException("Mai NPC unavailable");
  npc.setPosition(pos);npc.setCy(pos.y);npc.setFh(fh.getId());npc.setRx0(pos.x-25);npc.setRx1(pos.x+25);npc.setF(0);
  if(map.getNPCById(2101)!=null)map.destroyNPC(2101);map.addMapObject(npc);map.broadcastMessage(PacketCreator.spawnNPC(npc));
  if(map.getId()==ForgeStarterService.FIELD){
   // Duplicate each native green-snail spawn, preserving its original foothold.
   for(var existing:new java.util.ArrayList<>(map.getAllMonsters()))if(existing.getId()==100100){
    var green=LifeFactory.getMonster(100100);green.setPosition(new Point(existing.getPosition()));green.setFh(existing.getFh());
    map.addMonsterSpawn(green,0,-1);map.addAllMonsterSpawn(green,0,-1);
   }
   // Four original spawn positions per color, with five respawning snails at each.
   for(int mob:new int[]{100101,130101})for(int copy=0;copy<5;copy++)for(int x:new int[]{180,360,760,1000}){
   var ground=map.getFootholds().findBelow(new Point(x,-120));if(ground==null)throw new IllegalStateException("No snail foothold "+x);
   var monster=LifeFactory.getMonster(mob);if(monster==null)throw new IllegalStateException("Missing native snail "+mob);
   monster.setPosition(new Point(x,ground.calculateFooting(x)));monster.setFh(ground.getId());map.addMonsterSpawn(monster,0,-1);map.addAllMonsterSpawn(monster,0,-1);
  }}
 }
}

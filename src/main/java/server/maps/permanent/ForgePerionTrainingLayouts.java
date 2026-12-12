package server.maps.permanent;
import java.util.*;import provider.*;import provider.wz.WZFiles;import server.maps.permanent.ForgePermanentSpawnDefinition.*;
/** Derives safe Perion-room positions from each room's actual horizontal footholds. */
final class ForgePerionTrainingLayouts {
 private ForgePerionTrainingLayouts(){}
 record Ground(int id,int left,int right,int y){}
 static ForgePermanentSpawnDefinition mirror(ForgePermanentSpawnDefinition source,int mapId){
  var data=DataProviderFactory.getDataProvider(WZFiles.MAP).getData("Map/Map9/"+mapId+".img");var byY=new TreeMap<Integer,List<Ground>>();
  for(Data layer:data.getChildByPath("foothold"))for(Data group:layer)for(Data f:group){int x1=DataTool.getInt(f.getChildByPath("x1")),x2=DataTool.getInt(f.getChildByPath("x2")),y1=DataTool.getInt(f.getChildByPath("y1")),y2=DataTool.getInt(f.getChildByPath("y2"));if(y1==y2&&Math.abs(x2-x1)>15)byY.computeIfAbsent(y1,k->new ArrayList<>()).add(new Ground(Integer.parseInt(f.getName()),Math.min(x1,x2),Math.max(x1,x2),y1));}
  if(byY.size()<3)throw new IllegalStateException("Perion floors unavailable "+mapId);var heights=new ArrayList<>(byY.keySet());var groups=new ArrayList<SpawnGroup>();
  for(var group:source.groups()){int y=switch(group.floor()){case BOTTOM->heights.get(heights.size()-1);case MIDDLE->heights.get(1);case TOP->heights.get(0);};var ground=byY.get(y).stream().sorted(Comparator.comparingInt(Ground::left)).toList();int min=ground.stream().mapToInt(Ground::left).min().orElseThrow(),max=ground.stream().mapToInt(Ground::right).max().orElseThrow();var points=new ArrayList<SpawnPoint>();int n=group.spawnPoints().size(),index=0;for(var point:group.spawnPoints()){int ideal=min+(max-min)*(++index)/(n+1);var fh=ground.stream().min(Comparator.comparingInt(f->Math.abs(Math.max(f.left()+1,Math.min(f.right()-1,ideal))-ideal))).orElseThrow();int x=Math.max(fh.left()+1,Math.min(fh.right()-1,ideal));points.add(new SpawnPoint(point.mobId(),point.count(),x,y,fh.id(),min,max,point.facing()));}groups.add(new SpawnGroup(group.floor(),points));}
  return new ForgePermanentSpawnDefinition(mapId,groups);
 }
}

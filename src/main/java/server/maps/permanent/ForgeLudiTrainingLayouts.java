package server.maps.permanent;
import java.util.*;
import server.maps.permanent.ForgePermanentSpawnDefinition.*;

/** Mirrors FM1-6 populations onto the packed v83 Ludi FM7-12 platforms. */
final class ForgeLudiTrainingLayouts {
    private ForgeLudiTrainingLayouts() {}
    static ForgePermanentSpawnDefinition mirror(ForgePermanentSpawnDefinition source, int mapId) {
        List<SpawnGroup> groups = new ArrayList<>();
        for (SpawnGroup group : source.groups()) {
            int oldMin, oldMax, min, max, y;
            int[][] segments;
            switch(group.floor()) {
                case BOTTOM -> { oldMin=-398; oldMax=938; min=-1923; max=-147; y=102; segments=new int[][]{{66,-270,-213},{67,-900,-810},{68,-540,-450},{69,-450,-360},{70,-360,-270},{71,-810,-720},{72,-630,-540},{73,-720,-630},{74,-990,-900},{75,-213,-180},{76,-180,-147},{81,-1080,-990},{82,-1170,-1080},{83,-1260,-1170},{84,-1350,-1260},{85,-1440,-1350},{86,-1710,-1620},{87,-1620,-1530},{88,-1530,-1440},{89,-1800,-1710},{90,-1890,-1857},{93,-1923,-1890},{94,-1857,-1800}}; }
                case MIDDLE -> { oldMin=-308; oldMax=488; min=-1788; max=-462; y=-108; segments=new int[][]{{42,-945,-855},{43,-855,-765},{44,-765,-675},{45,-1035,-945},{46,-1305,-1215},{47,-1125,-1035},{48,-1215,-1125},{49,-1575,-1485},{50,-1395,-1305},{51,-1485,-1395},{52,-1665,-1632},{54,-1698,-1665},{55,-1632,-1575},{56,-675,-618},{57,-618,-585},{58,-585,-552},{61,-528,-462},{64,-1788,-1722}}; }
                case TOP -> { oldMin=-263; oldMax=803; min=-1833; max=-417; y=-318; segments=new int[][]{{1,-573,-507},{4,-663,-597},{5,-597,-573},{6,-753,-687},{9,-843,-777},{10,-777,-753},{11,-933,-867},{14,-1023,-957},{15,-957,-933},{16,-1113,-1047},{19,-1203,-1137},{20,-1137,-1113},{22,-1383,-1317},{23,-1293,-1227},{25,-1317,-1293},{27,-1563,-1497},{28,-1473,-1407},{30,-1497,-1473},{32,-1743,-1677},{33,-1653,-1587},{35,-1677,-1653},{37,-483,-417},{40,-1833,-1767}}; }
                default -> throw new IllegalArgumentException("Unknown training floor");
            }
            List<SpawnPoint> points = new ArrayList<>();
            for (SpawnPoint point : group.spawnPoints()) {
                int x = min + (int)Math.round((point.x()-oldMin)*(double)(max-min)/(oldMax-oldMin));
                int fh = 0, nearestX = x, distance = Integer.MAX_VALUE;
                for(int[] segment:segments) {
                    int candidate = Math.max(segment[1]+1,Math.min(segment[2]-1,x));
                    int delta = Math.abs(candidate-x);
                    if(delta<distance){distance=delta;fh=segment[0];nearestX=candidate;}
                }
                if(fh==0) throw new IllegalStateException("No Ludi floor platform");
                x=nearestX;
                points.add(new SpawnPoint(point.mobId(),point.count(),x,y,fh,min,max,point.facing()));
            }
            groups.add(new SpawnGroup(group.floor(),points));
        }
        return new ForgePermanentSpawnDefinition(mapId,groups);
    }
}

package server;
import client.Character;import client.Client;import net.opcodes.SendOpcode;import net.packet.*;import org.slf4j.LoggerFactory;import tools.DatabaseConnection;import java.util.function.Predicate;
public final class DailyCheckinService {
 private DailyCheckinService(){}
 public static Packet snapshot(DailyCheckinState state,long now,int claimed){OutPacket p=OutPacket.create(SendOpcode.DAILY_CHECKIN);p.writeByte(1);p.writeByte(state.viewDay(now));p.writeInt(state.viewMask(now));p.writeByte(claimed);p.writeByte(28);for(int i=1;i<=28;i++)p.writeInt(DailyCheckinRewards.iconItemId(i));for(int i=1;i<=28;i++)p.writeString(DailyCheckinRewards.tooltip(i));return p;}
 public static void open(Client c,boolean onlyWhenReady){var p=c.getPlayer();if(p==null)return;if(p.getLevel()<10){if(!onlyWhenReady)p.dropMessage(5,"Daily Check-In unlocks at level 10.");return;}if(!c.isDailyCheckinReady()){p.dropMessage(5,"Daily Check-In needs the updated ForgeMS client.");return;}synchronized(p){long now=System.currentTimeMillis();var state=p.getDailyCheckinState();if(!onlyWhenReady||state.claimable(now)>0)c.sendPacket(snapshot(state,now,0));}}
 private static boolean persist(Character p){p.saveCharToDB(true);try(var con=DatabaseConnection.getConnection();var ps=con.prepareStatement("SELECT checkinDay,checkinClaimed,checkinLastClaim FROM characters WHERE id=?")){ps.setInt(1,p.getId());try(var rs=ps.executeQuery()){var state=p.getDailyCheckinState();return rs.next()&&rs.getInt(1)==state.day()&&rs.getInt(2)==state.mask()&&rs.getLong(3)==state.lastClaim();}}catch(Exception e){LoggerFactory.getLogger(DailyCheckinService.class).error("Cannot verify daily reward persistence for character {}",p.getId(),e);return false;}}
 static boolean claim(Character p,int day,long now,Predicate<Character> save){synchronized(p){
  if(p.getLevel()<10||p.getMeso()==Integer.MAX_VALUE)return false;
  var before=p.getDailyCheckinState();if(day!=before.claimable(now)||day<1||day>28)return false;
  boolean autoGl=p.isAutoGoldLeaf();boolean saved=false;
  // Keep the one-meso reward reversible until its daily claim is persisted.
  p.setAutoGoldLeaf(false);
  try{
   p.setDailyCheckinState(before.claim(day,now));p.gainMeso(1,false,false,false);
   try{saved=save.test(p);}catch(RuntimeException ex){LoggerFactory.getLogger(DailyCheckinService.class).warn("Daily reward save failed for character {}",p.getId(),ex);}
   if(!saved){p.gainMeso(-1,false,false,false);p.setDailyCheckinState(before);}
  }finally{p.setAutoGoldLeaf(autoGl);}
  if(saved&&autoGl)p.tryAutoGoldLeafExchange();return saved;
 }}
 public static void claim(Client c,int day){var p=c.getPlayer();if(p==null||!c.isDailyCheckinReady())return;synchronized(p){long now=System.currentTimeMillis();boolean ok=claim(p,day,now,DailyCheckinService::persist);if(!ok){if(p.getMeso()==Integer.MAX_VALUE)p.dropMessage(5,"Your meso wallet is full. Use @gl to exchange mesos for Gold Maple Leafs, or enable @autogl, then claim again. Your daily reward is still available.");else if(p.getDailyCheckinState().claimable(now)==0)p.dropMessage(5,"This daily reward is on cooldown. Next claim in "+p.getDailyCheckinState().cooldownSeconds(now)+" seconds.");else p.dropMessage(5,"This daily reward could not be confirmed. Refresh the window or contact staff. No new reward was claimed.");}c.sendPacket(snapshot(p.getDailyCheckinState(),System.currentTimeMillis(),ok?day:0));}}
}

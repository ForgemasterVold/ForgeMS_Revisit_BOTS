package server;

import client.Character;
import client.QuestStatus;
import client.inventory.*;
import constants.inventory.ItemConstants;
import org.slf4j.LoggerFactory;
import server.quest.Quest;
import java.util.*;
import tools.PacketCreator;

/** Server-authoritative, per-character ForgeMS introduction. Uses durable questprogress rows. */
public final class ForgeStarterService {
 public static final int BULB_QUEST=32001,RECORD=32000,START=50000,FIELD=50000,LEGACY_START=10000,FM=910000000,PASS=4000475;
 public static final int[] MOBS={100100,100101,130101},TARGETS={20,20,20},SHELLS={4000019,4000000,4000016};
 private ForgeStarterService(){}
 private static QuestStatus record(Character p){return p.getQuestNAdd(Quest.getInstance(RECORD));}
 private static int number(QuestStatus q,int key){if(q==null)return 0;try{return Integer.parseInt(q.getProgress(key));}catch(NumberFormatException ex){return 0;}}
 public static int stage(Character p){return number(p.getQuestNoAdd(Quest.getInstance(RECORD)),0);}
 public static String scriptFor(int map,int npc){return (map==START||map==LEGACY_START)&&npc==2101?"forge_starter":map==FM&&npc==9000000?"forge_arrival":null;}
 public static String begin(Character p){synchronized(p){if(p.getMapId()!=START&&p.getMapId()!=LEGACY_START)return "Talk to Mai in Dangerous Forest.";if(stage(p)==0)record(p).setProgress(0,"1");if(stage(p)==1){var quest=Quest.getInstance(BULB_QUEST);if(p.getQuest(quest).getStatus()!=QuestStatus.Status.STARTED){quest.forceStart(p,2101);var status=p.getQuest(quest);for(int mob:MOBS)status.setProgress(mob,tools.StringUtil.getLeftPaddedStr(Integer.toString(number(record(p),mob)),(char)48,3));p.updateQuestStatus(status);}}return progress(p);}}
 public static void onKill(Character p,int map,int mob){
  if(map!=FIELD||p==null||p.getMapId()!=FIELD)return;
  for(int i=0;i<MOBS.length;i++)if(MOBS[i]==mob){synchronized(p){if(stage(p)!=1)return;var q=record(p);int count=number(q,mob);if(count<TARGETS[i])q.setProgress(mob,Integer.toString(count+1));}return;}
 }
 public static String progress(Character p){synchronized(p){var q=p.getQuestNoAdd(Quest.getInstance(RECORD));String[] names={"Green Snails","Blue Snails","Red Snails"};StringBuilder b=new StringBuilder("#eYour first ForgeMS hunt#n\r\n");for(int i=0;i<3;i++)b.append(names[i]).append(": ").append(number(q,MOBS[i])).append('/').append(TARGETS[i]).append(" kills; shells ").append(Math.min(15,p.getInventory(InventoryType.ETC).countById(SHELLS[i]))).append("/15\r\n");return b.append("Bring fifteen of each shell back to Mai. Extra kills are fine if you need more shells.").toString();}}
 private static Item pass(){Item item=new Item(PASS,(short)0,(short)1);item.setOwner("Forgepass");item.setFlag((short)(ItemConstants.UNTRADEABLE | ItemConstants.LOCK));return item;}
 public static boolean isForgepass(Item item){return item!=null&&item.getItemId()==PASS&&"Forgepass".equals(item.getOwner());}
 private static Item ownedPass(Inventory inv){return inv.list().stream().filter(ForgeStarterService::isForgepass).findFirst().orElse(null);}
 private static void deliver(Character p,List<ModifyInventory> mods){try{p.getClient().sendPacket(PacketCreator.modifyInventory(true,mods));}catch(RuntimeException e){LoggerFactory.getLogger(ForgeStarterService.class).warn("Starter inventory packet failed after committed exchange for character {}",p.getId(),e);}}
 private static void take(Inventory inv,int id,int amount,List<ModifyInventory> mods){for(Item item:new ArrayList<>(inv.list())){if(item.getItemId()!=id)continue;short n=(short)Math.min(amount,item.getQuantity());inv.removeItem(item.getPosition(),n,false);mods.add(new ModifyInventory(item.getQuantity()==0?3:1,item));amount-=n;if(amount==0)return;}throw new IllegalStateException("Starter inventory changed under lock");}
 /** Result is true only after an owned pass is present; caller may then warp to the FM. */
 public static boolean turnIn(Character p){synchronized(p){
  if(p.getMapId()!=START&&p.getMapId()!=LEGACY_START)return false;
  int state=stage(p);if(state!=1&&state!=2)return false;
  var inv=p.getInventory(InventoryType.ETC);inv.lockInventory();try{
   if(state==2){if(ownedPass(inv)!=null)return true;var item=pass();if(inv.addItem(item)<0)return false;deliver(p,List.of(new ModifyInventory(0,item)));return true;}
   var q=record(p);for(int i=0;i<3;i++)if(number(q,MOBS[i])<TARGETS[i]||inv.countById(SHELLS[i])<15)return false;
   // Reserve the pass slot before removing shells, so any failure leaves the collection intact.
   var item=pass();if(inv.addItem(item)<0)return false;
   var mods=new ArrayList<ModifyInventory>();mods.add(new ModifyInventory(0,item));for(int id:SHELLS)take(inv,id,15,mods);
   q.setProgress(0,"2");Quest.getInstance(BULB_QUEST).forceComplete(p,2101);deliver(p,mods);return true;
  }finally{inv.unlockInventory();}
 }}
 public static boolean arrive(Character p){synchronized(p){if(p.getMapId()!=FM)return false;if(stage(p)>=3)return true;if(stage(p)!=2)return false;var inv=p.getInventory(InventoryType.ETC);inv.lockInventory();try{var item=ownedPass(inv);if(item==null)return false;inv.removeItem(item.getPosition(),(short)1,false);record(p).setProgress(0,"3");deliver(p,List.of(new ModifyInventory(item.getQuantity()==0?3:1,item)));return true;}finally{inv.unlockInventory();}}}
 public static void syncBulb(Character p){synchronized(p){var quest=Quest.getInstance(BULB_QUEST);if(stage(p)>=2){if(p.getQuest(quest).getStatus()!=QuestStatus.Status.COMPLETED)quest.forceComplete(p,2101);}else if(stage(p)==1)begin(p);}}
 public static void finishGuide(Character p){synchronized(p){if(p.getMapId()==FM&&stage(p)>=3)record(p).setProgress(0,"4");}}
}

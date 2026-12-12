package server;
import client.Character;import client.QuestStatus;import client.inventory.*;import server.quest.Quest;import tools.PacketCreator;import tools.DatabaseConnection;import java.util.*;import org.slf4j.LoggerFactory;
/** One bundle per character, saved with the inventory in Character's existing transaction. */
public final class ForgeStarterBundle {
 private ForgeStarterBundle(){}
 public static final int HAT=1002419,GLOVES=1082149,BLUE_ROBE=1050018,PINK_ROBE=1051017,CLAIM_KEY=2;
 private static final String[] NAMES={"Warrior / Dawn Warrior","Magician / Blaze Wizard","Bowman / Wind Archer","Thief / Night Walker","Pirate / Thunder Breaker","Aran"};
 private static final int[][] WEAPONS={
  {1302020,1302030,1302064,1312032,1322054,1402039,1412011,1412027,1422014,1422029,1432012,1432040,1442024,1442051},
  {1382009,1382012,1372034,1382039},
  {1452016,1452022,1452045,1462014,1462019,1462040},
  {1332025,1332055,1332056,1472030,1472032,1472055},
  {1482020,1482021,1482022,1492020,1492021,1492022},
  {1442024,1442051}};
 public static boolean valid(int choice){return choice>=0&&choice<NAMES.length;}
 public static int[] itemIds(int choice,int gender){if(!valid(choice))throw new IllegalArgumentException("Unknown bundle");int[] ids=Arrays.copyOf(WEAPONS[choice],WEAPONS[choice].length+3);ids[ids.length-3]=HAT;ids[ids.length-2]=gender==1?PINK_ROBE:BLUE_ROBE;ids[ids.length-1]=GLOVES;return ids;}
 private static QuestStatus record(Character p){return p.getQuestNAdd(Quest.getInstance(ForgeStarterService.RECORD));}
 public static boolean claimed(Character p){var q=p.getQuestNoAdd(Quest.getInstance(ForgeStarterService.RECORD));if(q==null)return false;try{return Integer.parseInt(q.getProgress(CLAIM_KEY))>0;}catch(NumberFormatException ex){return false;}}
 public static String menu(){StringBuilder b=new StringBuilder("#eChoose your one-time starter bundle#n\r\nPick the class family you want to play. This gives equipment; use @job for advancement. Maple weapons include the level-64 tier.\r\n");for(int i=0;i<NAMES.length;i++)b.append("#L").append(i).append('#').append(NAMES[i]).append("#l\r\n");return b.toString();}
 public static String preview(Character p,int choice){if(!valid(choice))return "Unavailable bundle.";StringBuilder b=new StringBuilder("#e").append(NAMES[choice]).append(" starter bundle#n\r\n");for(int id:itemIds(choice,p.getGender()))b.append("#v").append(id).append("# #z").append(id).append("#\r\n");for(var supply:ForgeStarterSupplies.items(p.getJob().getId(),choice))b.append("#v").append(supply.getItemId()).append("# #z").append(supply.getItemId()).append("# x ").append(supply.getQuantity()).append("\r\n");return b.append("\r\nMark of the Beta has +15 STR, DEX, INT and LUK. Your sauna robe has +10 to each of these stats. This reward is available once per character. Receive this bundle?").toString();}
 static List<Equip> create(int choice,int gender){var ii=ItemInformationProvider.getInstance();List<Equip> items=new ArrayList<>();for(int id:itemIds(choice,gender)){var item=ii.getEquipById(id);if(!(item instanceof Equip eq)||eq.getItemId()!=id)throw new IllegalStateException("Missing starter equipment "+id);eq=(Equip)eq.copy();eq.setOwner("ForgeMS Starter");if(id==BLUE_ROBE||id==PINK_ROBE){eq.setStr((short)10);eq.setDex((short)10);eq.setInt((short)10);eq.setLuk((short)10);}if(id==HAT){eq.setStr((short)15);eq.setDex((short)15);eq.setInt((short)15);eq.setLuk((short)15);}items.add(eq);}return items;}
 private static boolean persist(Character p){p.saveCharToDB(true);try(var con=DatabaseConnection.getConnection();var ps=con.prepareStatement("SELECT qp.progress FROM questprogress qp JOIN queststatus qs ON qs.queststatusid=qp.queststatusid WHERE qp.characterid=? AND qs.quest=? AND qp.progressid=?")){ps.setInt(1,p.getId());ps.setInt(2,ForgeStarterService.RECORD);ps.setInt(3,CLAIM_KEY);try(var rs=ps.executeQuery()){return rs.next()&&record(p).getProgress(CLAIM_KEY).equals(rs.getString(1));}}catch(Exception e){LoggerFactory.getLogger(ForgeStarterBundle.class).error("Cannot verify starter bundle save for {}",p.getId(),e);return false;}}
 public static String claim(Character p,int choice){return claim(p,choice,ForgeStarterBundle::persist);}
 static String claim(Character p,int choice,java.util.function.Predicate<Character> save){synchronized(p){
  if(!valid(choice)||p.getMapId()!=ForgeStarterService.FM||ForgeStarterService.stage(p)<3||!p.isLoggedin())return "Finish your Forgepass arrival with Paul first.";
  if(claimed(p))return "You have already received your starter bundle.";
  List<Equip> items;try{items=create(choice,p.getGender());}catch(RuntimeException e){LoggerFactory.getLogger(ForgeStarterBundle.class).error("Starter bundle asset failure",e);return "This bundle is unavailable. Your reward has not been used.";}
  var inv=p.getInventory(InventoryType.EQUIP);var use=p.getInventory(InventoryType.USE);var supplies=ForgeStarterSupplies.items(p.getJob().getId(),choice);inv.lockInventory();use.lockInventory();try{
   if(use.getNumFreeSlot()<supplies.size())return "Please make 3 empty USE slots for 25 Power Elixirs, 5 Onyx Apples and 7 glove scrolls, then talk to Paul again. Nothing has been claimed.";
   if(inv.getNumFreeSlot()<items.size())return "Please make "+items.size()+" empty EQUIP inventory slots, then talk to Paul again. Your reward has not been used.";
   List<Equip> added=new ArrayList<>();for(var item:items){if(inv.addItem(item)<0){for(var old:added)inv.removeSlot(old.getPosition());return "Please free EQUIP space and try again. Your reward has not been used.";}added.add(item);}
   List<Item> addedSupplies=new ArrayList<>();for(var supply:supplies){if(use.addItem(supply)<0){for(var old:addedSupplies)use.removeSlot(old.getPosition());for(var old:added)inv.removeSlot(old.getPosition());return "Please free USE space and try again. Nothing has been claimed.";}addedSupplies.add(supply);}record(p).setProgress(CLAIM_KEY,Integer.toString(choice+1));
   // The marker and equipment use the same existing save transaction. Keep the in-memory
   // marker even if a connection fails after commit, so retries cannot grant twice.
   boolean persisted=false;try{persisted=save.test(p);}catch(RuntimeException e){LoggerFactory.getLogger(ForgeStarterBundle.class).error("Starter bundle save failed for {}",p.getId(),e);}
   try{p.getClient().sendPacket(PacketCreator.modifyInventory(true,java.util.stream.Stream.concat(items.stream(),supplies.stream()).map(i->new ModifyInventory(0,i)).toList()));}catch(RuntimeException e){LoggerFactory.getLogger(ForgeStarterBundle.class).warn("Starter bundle notification failed for {}",p.getId(),e);}
   return persisted?"RECEIVED|Your starter bundle, 25 Power Elixirs, 5 Onyx Apples and 7 matching 10% glove scrolls are ready! Mark of the Beta grants +15 to each main stat, and your sauna robe grants +10 to each main stat. Use @job when you are ready to advance, then try the FM training rooms.":"Your bundle is in your inventory, but its save could not be confirmed. Please stay connected and contact staff. A second bundle will not be issued.";
  }finally{use.unlockInventory();inv.unlockInventory();}
 }}
}

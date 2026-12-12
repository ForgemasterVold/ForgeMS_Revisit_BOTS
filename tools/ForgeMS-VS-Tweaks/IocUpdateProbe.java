package server;
import client.Character;import client.Job;import client.inventory.*;import constants.inventory.ItemConstants;
import java.util.*;import java.util.concurrent.atomic.*;import java.nio.file.*;import static org.mockito.Mockito.*;

public final class IocUpdateProbe {
 static int checks;static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
 static void starter(){
  check(ForgeStarterSupplies.scroll(100,1)==2040816,"Male warrior selecting mage gets magic scrolls");
  for(int gender:new int[]{0,1})for(int choice=0;choice<6;choice++){
   var robe=ForgeStarterBundle.create(choice,gender).stream().filter(e->e.getItemId()==(gender==0?1050018:1051017)).findFirst().orElseThrow();
   check(robe.getStr()==10&&robe.getDex()==10&&robe.getInt()==10&&robe.getLuk()==10,"Reward robe stats");
  }
 }
 static void catalog(){
  check(ForgeIocShopService.all().size()==4790,"4790 catalog offers");
  check(ForgeIocShopService.PRICE==1000&&ForgeIocShopService.NPC_ID==1012002,"Shop price/NPC");
  for(int category=0;category<4;category++)for(int page=0;page<ForgeIocShopService.pages(category);page++)for(var offer:ForgeIocShopService.offers(category,page)){
   check(ItemInformationProvider.getInstance().getName(offer.id())!=null,"Server item name "+offer.id());
   if(!ItemConstants.isPet(offer.id()))check(ItemInformationProvider.getInstance().getEquipById(offer.id()).getItemId()==offer.id(),"Server equipment "+offer.id());
  }
  var p=RebirthUpdateProbe.player(4,1,910000000);var cash=new Inventory(p.player(),InventoryType.CASH,(byte)2);when(p.player().getInventory(InventoryType.CASH)).thenReturn(cash);
  var mesos=new AtomicInteger(1000);when(p.player().getMeso()).thenAnswer(a->mesos.get());doAnswer(a->{mesos.addAndGet(a.getArgument(0));return null;}).when(p.player()).gainMeso(anyInt(),anyBoolean(),anyBoolean(),anyBoolean());
  int hat=ForgeIocShopService.offers(3,0).get(0).id();when(p.player().gmLevel()).thenReturn(0);
  check(ForgeIocShopService.buy(p.player(),hat,id->new Equip(id,(short)0)).contains("staff"),"Staff gate");check(mesos.get()==1000,"Denied purchase free of charge");
  when(p.player().gmLevel()).thenReturn(2);check(ForgeIocShopService.buy(p.player(),-1,id->null).contains("not in"),"Invalid item blocked");
  check(ForgeIocShopService.buy(p.player(),hat,id->new Equip(id,(short)0)).startsWith("Purchased"),"Purchase succeeds");check(mesos.get()==0&&p.equip().list().size()==1,"Exactly one item for 1000 mesos");
  mesos.set(1000);check(ForgeIocShopService.buy(p.player(),hat,id->{throw new AssertionError("Full inventory must not create");}).contains("empty"),"Full inventory guarded");check(mesos.get()==1000,"Full inventory does not charge");
  var vicious=server.maps.fm.ForgeMainFmServiceNpc.find(910000000,1012002);check(vicious!=null&&vicious.foothold()==77&&vicious.position().x==500,"Vicious main FM placement");check(server.maps.fm.ForgeMainFmServiceNpc.find(100000000,1012002)==null,"Henesys routing retained");
 }
 static void trade(){
  var item=new Item(1702000,(short)1,(short)1);check(ForgeNxTradePolicy.canOffer(item),"Ordinary NX permitted");
  item.setFlag((short)ItemConstants.LOCK);check(!ForgeNxTradePolicy.canOffer(item),"Locked item blocked");item.setFlag((short)ItemConstants.UNTRADEABLE);check(!ForgeNxTradePolicy.canOffer(item),"Bound item blocked");
  item.setFlag((short)0);item.setPosition((short)-1);check(!ForgeNxTradePolicy.canOffer(item),"Equipped item blocked");
  var pet=mock(Pet.class);var petItem=mock(Item.class);when(petItem.getPosition()).thenReturn((short)1);when(petItem.getPet()).thenReturn(pet);when(pet.isSummoned()).thenReturn(true);check(!ForgeNxTradePolicy.canOffer(petItem),"Summoned pet blocked");when(pet.isSummoned()).thenReturn(false);check(ForgeNxTradePolicy.canOffer(petItem),"Inactive pet permitted");
 }
 static void daily(){
  var p=mock(Character.class);when(p.getLevel()).thenReturn(196);var mesos=new AtomicInteger(Integer.MAX_VALUE);var state=new AtomicReference<>(new DailyCheckinState(0,0,0));var auto=new AtomicBoolean(true);
  when(p.getMeso()).thenAnswer(a->mesos.get());when(p.getDailyCheckinState()).thenAnswer(a->state.get());doAnswer(a->{state.set(a.getArgument(0));return null;}).when(p).setDailyCheckinState(any());when(p.isAutoGoldLeaf()).thenAnswer(a->auto.get());doAnswer(a->{auto.set(a.getArgument(0));return null;}).when(p).setAutoGoldLeaf(anyBoolean());doAnswer(a->{mesos.addAndGet(a.getArgument(0));return null;}).when(p).gainMeso(anyInt(),anyBoolean(),anyBoolean(),anyBoolean());
  long now=System.currentTimeMillis();check(!DailyCheckinService.claim(p,1,now,ignored->true),"Full wallet cannot claim");
  mesos.set(Integer.MAX_VALUE-1);check(!DailyCheckinService.claim(p,1,now,ignored->false),"Failed save rejected");check(mesos.get()==Integer.MAX_VALUE-1&&state.get().day()==0&&auto.get(),"Rollback retains wallet/claim/AutoGL");verify(p,never()).tryAutoGoldLeafExchange();
  check(DailyCheckinService.claim(p,1,now,ignored->true),"One meso of space accepts reward");verify(p).tryAutoGoldLeafExchange();check(!DailyCheckinService.claim(p,1,now,ignored->true),"No duplicate daily claim");
 }
 static void floorsAndBosses(){
  for(int room=13;room<=17;room++)for(var group:server.maps.permanent.ForgePermanentSpawnDefinitions.find(910000000+room).orElseThrow().groups())if(group.floor()==server.maps.permanent.ForgePermanentSpawnDefinition.Floor.MIDDLE)for(var point:group.spawnPoints())check(point.y()==1185,"Perion second floor "+room);
  long last=-1;for(var boss:server.maps.fmboss.ForgeFmBossDefinition.menuOrder()){long hp=server.life.LifeFactory.getMonster(boss.mobId()).getMaxHpLong();check(hp>=last,"Natalie easiest-to-hardest HP ordering");last=hp;}
 }
 static void party()throws Exception{
  check(!config.YamlConfig.config.server.USE_ENFORCE_MOB_LEVEL_RANGE,"Level restrictions disabled");
  var low=mock(Character.class);var high=mock(Character.class);when(low.getId()).thenReturn(101);when(high.getId()).thenReturn(102);when(low.getLevel()).thenReturn(1);when(high.getLevel()).thenReturn(160);when(low.isAlive()).thenReturn(true);when(high.isAlive()).thenReturn(true);when(low.getExpRate()).thenReturn(500);when(high.getExpRate()).thenReturn(27500);when(high.getPartyMembersOnSameMap()).thenReturn(List.of(low,high));
  var monster=server.life.LifeFactory.getMonster(8190003);var method=server.life.Monster.class.getDeclaredMethod("distributePartyExperience",Map.class,float.class,Set.class,Map.class,double.class);method.setAccessible(true);method.invoke(monster,Map.of(high,100L),10f,new HashSet<Character>(),Map.of(102,1f),0.5);
  verify(low).gainExp(intThat(i->i>0),anyInt(),eq(true),eq(false),anyBoolean());
  clearInvocations(low);when(low.isAlive()).thenReturn(false);method.invoke(monster,Map.of(high,100L),10f,new HashSet<Character>(),Map.of(102,1f),0.5);verify(low,never()).gainExp(anyInt(),anyInt(),anyBoolean(),anyBoolean(),anyBoolean());check(true,"Level-1 shares with 160, dead members do not");
 }
 public static void main(String[] args)throws Exception{tools.DatabaseConnection.initializeConnectionPool();starter();catalog();trade();daily();floorsAndBosses();party();check(constants.game.ForgeExplorerRoles.nameOf(212).equals("Chaos Seiðmaðr"),"Unicode class name");Files.writeString(Path.of(args[0]),"{\"status\":\"passed\",\"assertions\":"+checks+",\"catalog\":4790,\"mageScrollRegression\":true,\"robeStats\":true,\"nxTradeGuards\":true,\"dailyWalletBoundary\":true,\"partyLevelGap\":true}");System.out.println("PASS "+checks+" IOC/update checks");System.exit(0);}
}

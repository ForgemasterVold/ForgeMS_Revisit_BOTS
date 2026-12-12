package server;

import client.Client;
import client.inventory.Equip;
import client.inventory.InventoryType;
import client.inventory.ModifyInventory;
import client.inventory.manipulator.InventoryManipulator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.PacketCreator;
import java.util.List;
import java.util.Set;

/** Shanks's SQL-priced saddle purchases without opening the failing native shop preview. */
public final class ForgeSaddleShopService {
 public static final int SHOP_ID=2220040, NPC_ID=22000, PRICE=1000;
 private static final Logger log=LoggerFactory.getLogger(ForgeSaddleShopService.class);
 private static final Set<Integer> CATALOG=Set.of(1912028,1912043,1912009,1912018,1912016,1912100,1912015,1912052,1912040,1912019,1912002,1912042,1912017,1912054,1912041,1912039,1912025,1912044,1912038,1912053,1912010);
 public record Offer(int itemId,String name,int price) {}
 private ForgeSaddleShopService() {}
 public static List<Offer> offers() {
  Shop shop=ShopFactory.getInstance().getShop(SHOP_ID);
  if(shop==null||shop.getNpcId()!=NPC_ID)return List.of();
  ItemInformationProvider ii=ItemInformationProvider.getInstance();
  return shop.getOffers().stream().filter(o->CATALOG.contains(o.getItemId())&&o.getPrice()==PRICE&&o.getPitch()==0)
   .map(o->new Offer(o.getItemId(),ii.getName(o.getItemId()),o.getPrice())).toList();
 }
 public static String purchase(Client client,int itemId) {
  if(client==null||client.getPlayer()==null)return "This purchase is unavailable.";
  Offer offer=offers().stream().filter(o->o.itemId()==itemId).findFirst().orElse(null);
  if(offer==null)return "That saddle is not available in Shanks's test shop.";
  var player=client.getPlayer();
  synchronized(player) {
   var inventory=player.getInventory(InventoryType.EQUIP);
   if(!InventoryManipulator.checkSpace(client,itemId,1,""))return "Make room in EQUIP and check whether you already own this unique saddle.";
   Equip reward=(Equip)ItemInformationProvider.getInstance().getEquipById(itemId);
   if(reward==null)return "That saddle could not be prepared; no mesos were charged.";
   if(!player.trySpendMeso(offer.price()))return "You need 1,000 mesos to buy this saddle.";
   short slot=inventory.addItem(reward);
   if(slot<0) {player.gainMeso(offer.price(),true,false,true);return "Your EQUIP inventory filled up. Your mesos were refunded.";}
   // Insertion and payment are committed. A transport failure must not refund an owned item.
   try {client.sendPacket(PacketCreator.modifyInventory(true,List.of(new ModifyInventory(0,reward))));}
   catch(RuntimeException failure) {log.warn("Saddle delivery packet failed after committed purchase: character={}, item={}, slot={}",player.getId(),itemId,slot,failure);}
   log.info("Shanks saddle purchase: character={}, item={}, mesos={}",player.getId(),itemId,offer.price());
   return "Purchased "+offer.name()+" for 1,000 mesos. You can find it in EQUIP.";
  }
 }
}

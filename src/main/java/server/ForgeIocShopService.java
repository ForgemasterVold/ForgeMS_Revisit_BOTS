package server;

import client.Character;import client.inventory.*;import constants.inventory.ItemConstants;import tools.PacketCreator;import java.util.*;import java.util.function.IntFunction;

/** Staff-only 1,000-meso test catalog for assets validated against the current v83 client. */
public final class ForgeIocShopService {
 public static final int NPC_ID=1012002,PRICE=1000,PAGE_SIZE=15;
 public record Offer(String category,int id,String name){}
 private static final List<String> CATEGORIES=List.of("Pets","NX Weapons","Base Weapons","Hats");
 private static final List<String> KEYS=List.of("pets","nxWeapons","weapons","hats");
 private static final Map<Integer,Offer> OFFERS=load();
 private ForgeIocShopService(){}
 private static Map<Integer,Offer> load(){var result=new TreeMap<Integer,Offer>();try(var input=ForgeIocShopService.class.getResourceAsStream("/forgems-ioc-catalog.tsv")){if(input==null)throw new IllegalStateException("Missing IOC catalog");for(String line:new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).split("\\R")){if(line.isBlank())continue;var fields=line.split("\t",3);if(fields.length!=3||!KEYS.contains(fields[0]))throw new IllegalStateException("Invalid IOC catalog row");int id=Integer.parseInt(fields[1]);if(result.put(id,new Offer(fields[0],id,fields[2]))!=null)throw new IllegalStateException("Duplicate IOC item "+id);}return Collections.unmodifiableMap(result);}catch(Exception e){throw new ExceptionInInitializerError(e);}}
 public static List<String> categories(){return CATEGORIES;}
 public static List<Offer> all(){return List.copyOf(OFFERS.values());}
 public static List<Offer> offers(int category,int page){if(category<0||category>=KEYS.size()||page<0)return List.of();return OFFERS.values().stream().filter(o->o.category().equals(KEYS.get(category))).skip((long)page*PAGE_SIZE).limit(PAGE_SIZE).toList();}
 public static int pages(int category){if(category<0||category>=KEYS.size())return 0;long count=OFFERS.values().stream().filter(o->o.category().equals(KEYS.get(category))).count();return (int)((count+PAGE_SIZE-1)/PAGE_SIZE);}
 private static Item create(int id){if(ItemConstants.isPet(id)){int pet=Pet.createPet(id);if(pet<0)throw new IllegalStateException("Pet record failed");return new Item(id,(short)0,(short)1,pet);}var item=ItemInformationProvider.getInstance().getEquipById(id);if(item==null||item.getItemId()!=id)throw new IllegalStateException("Missing IOC equipment");return item;}
 public static String buy(Character player,int id){return buy(player,id,ForgeIocShopService::create);}
 static String buy(Character player,int id,IntFunction<Item> factory){if(player==null||player.gmLevel()<2)return "The IOC test shop is currently available to staff.";var offer=OFFERS.get(id);if(offer==null)return "That item is not in the verified IOC catalog.";synchronized(player){var inventory=player.getInventory(ItemConstants.getInventoryType(id));inventory.lockInventory();try{
  if(player.getMeso()<PRICE)return "You need 1,000 mesos. Nothing was purchased.";
  if(inventory.getNumFreeSlot()<1)return "Make one empty "+inventory.getType()+" slot first. Nothing was purchased.";
  Item item;try{item=factory.apply(id);}catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(ForgeIocShopService.class).error("IOC item creation failed for {}",id,e);return "That item is unavailable. No mesos were charged.";}
  if(item==null||item.getItemId()!=id||item.getQuantity()!=1)return "That item is unavailable. No mesos were charged.";
  short slot=inventory.addItem(item);if(slot<0){if(item.getPetId()>-1)Pet.deleteFromDb(player,item.getPetId());return "Your inventory is full. No mesos were charged.";}
  player.gainMeso(-PRICE,false,false,false);
  player.getClient().sendPacket(PacketCreator.modifyInventory(true,List.of(new ModifyInventory(0,item))));
  player.saveCharToDB(true);
  client.command.commands.gm2.StaffCommandSupport.audit(player,"IOC_TEST_PURCHASE",player,"item="+id+" mesos="+PRICE);
  return "Purchased "+offer.name()+" for 1,000 mesos.";
 }finally{inventory.unlockInventory();}}}
}

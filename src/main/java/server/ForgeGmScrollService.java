package server;

import client.Character;
import client.Client;
import client.inventory.*;
import constants.inventory.ItemConstants;
import net.server.Server;
import server.console.ConsoleAuditService;
import tools.PacketCreator;
import java.util.*;

/** Native NPC reward forge; the server revalidates authority and item identity at commit. */
public final class ForgeGmScrollService {
    public static final int MAX_APPLICATIONS=9999;
    private ForgeGmScrollService() {}
    public record EquipmentChoice(Character owner, InventoryType inventory, short slot, Equip item, String label) {}
    public record ScrollChoice(int itemId,String name) {}

    static void requireGm(Character gm) {
        if(gm==null || gm.gmLevel()<3 || !gm.isLoggedinWorld())
            throw new IllegalArgumentException("Only an online GM3 or higher can use the reward forge.");
    }
    public static List<EquipmentChoice> equipment(Character gm,String playerName) {
        requireGm(gm);
        String name=playerName==null?"":playerName.strip();
        Character target=name.isEmpty() || name.equalsIgnoreCase(gm.getName())?gm:null;
        if(target==null)for(var world:Server.getInstance().getWorlds()) {
            target=world.getPlayerStorage().getCharacterByName(name);if(target!=null)break;
        }
        if(target==null || !target.isLoggedinWorld())throw new IllegalArgumentException("That player must be online and outside the Cash Shop.");
        List<EquipmentChoice> result=new ArrayList<>();
        for(InventoryType type:List.of(InventoryType.EQUIPPED,InventoryType.EQUIP))
            for(Item item:target.getInventory(type).list()) if(item instanceof Equip equip)
                result.add(new EquipmentChoice(target,type,item.getPosition(),equip,
                        (type==InventoryType.EQUIPPED?"Worn":"Bag")+" " + item.getPosition()+": "+itemName(item.getItemId())
                                + " ("+(equip.getUpgradeSlots()&255)+" slots, +"+equip.getLevel()+")"));
        result.sort(Comparator.comparing(EquipmentChoice::inventory).thenComparingInt(EquipmentChoice::slot));
        return List.copyOf(result);
    }
    public static List<ScrollChoice> scrolls(Character gm,EquipmentChoice choice) {
        requireGm(gm);if(choice==null)throw new IllegalArgumentException("Select equipment first.");
        ItemInformationProvider ii=ItemInformationProvider.getInstance();List<ScrollChoice> result=new ArrayList<>();
        for(var pair:ii.getAllItems()) {
            int id=pair.getLeft();if(!constants.game.ForgeClientScrollCatalog.contains(id) || id/10000!=204 || ItemConstants.isCleanSlate(id) || ItemConstants.isModifierScroll(id))continue;
            Map<String,Integer> stats=ii.getEquipStats(id);
            if(stats!=null && stats.containsKey("success"))result.add(new ScrollChoice(id,pair.getRight()));
        }
        result.sort(Comparator.comparing(ScrollChoice::name,String.CASE_INSENSITIVE_ORDER).thenComparingInt(ScrollChoice::itemId));
        return List.copyOf(result);
    }
    static boolean compatible(ItemInformationProvider ii,int scrollId,int equipId) {
        List<Integer> requirements=ii.getScrollReqs(scrollId);
        if(!requirements.isEmpty())return requirements.contains(equipId);
        if(ItemConstants.isChaosScroll(scrollId))return true;
        int category=(equipId/10000)%100;
        return scrollId/100==20492 ? category==11 || category==12 || category==13 : (scrollId/100)%100==category;
    }
    static Equip calculate(ItemInformationProvider ii,Equip original,int scrollId,int quantity) {
        if(quantity<1 || quantity>MAX_APPLICATIONS)throw new IllegalArgumentException("Choose 1 to 9999 applications.");
        if(!constants.game.ForgeClientScrollCatalog.contains(scrollId) || scrollId/10000!=204 || ItemConstants.isCleanSlate(scrollId) || ItemConstants.isModifierScroll(scrollId)
)throw new IllegalArgumentException("That stat scroll does not match this equipment.");
        Map<String,Integer> stats=ii.getEquipStats(scrollId);
        if(stats==null || !stats.containsKey("success"))throw new IllegalArgumentException("This is not a usable stat scroll.");
        if(original.getLevel()+quantity>Equip.MAX_SCROLL_LEVEL)throw new IllegalArgumentException("This item can receive only "+(Equip.MAX_SCROLL_LEVEL-original.getLevel())+" more successful scrolls (maximum +9999).");
        Equip work=(Equip)original.copy();byte slots=original.getUpgradeSlots();
        for(int i=0;i<quantity;i++) {
            if(ii.scrollEquipWithId(work,scrollId,false,0,true,true)!=work)
                throw new IllegalStateException("The reward calculation failed; equipment was not changed.");
            work.setUpgradeSlots(slots);
        }
        return work;
    }
    public static String apply(Character gm,EquipmentChoice choice,int scrollId,int quantity) {
        requireGm(gm);if(choice==null)throw new IllegalArgumentException("Select equipment first.");
        Character target=choice.owner();Client gmClient=gm.getClient(),targetClient=target.getClient();
        Client first=gm.getId()<=target.getId()?gmClient:targetClient,second=first==gmClient?targetClient:gmClient;
        if(!first.tryacquireClient())return "The GM or target is busy. Reopen the forge and try again.";
        boolean secondLocked=false;
        try {
            if(second!=first){if(!second.tryacquireClient())return "The GM or target is busy. Reopen the forge and try again.";secondLocked=true;}
            requireGm(gm);
            if(!target.isLoggedinWorld() || target.getClient()!=targetClient)return "The target changed sessions. Reopen the forge.";
            Inventory inventory=target.getInventory(choice.inventory());
            inventory.lockInventory();
            try {
                if(inventory.getItem(choice.slot())!=choice.item())return "The equipment moved or was replaced. Reopen the forge.";
                Equip item=choice.item();Equip result=calculate(ItemInformationProvider.getInstance(),item,scrollId,quantity);
                // Retain the actual item's identity, cash/ring IDs, ownership and expiration.
                copyScrollStats(result,item);
            } finally {inventory.unlockInventory();}
                Equip item=choice.item();
                target.sendPacket(PacketCreator.modifyInventory(true,List.of(new ModifyInventory(3,item),new ModifyInventory(0,item))));
                if(choice.inventory()==InventoryType.EQUIPPED)target.equipChanged();
                target.saveCharToDB();
                ConsoleAuditService.getInstance().record(gm,"GM_REWARD_SCROLL",target,
                        "item="+item.getItemId()+" slot="+choice.slot()+" scroll="+scrollId+" applications="+quantity
                                +" upgradeSlots="+(item.getUpgradeSlots()&255)+" perfect=true");
                return "Applied "+quantity+" x "+itemName(scrollId)+" to "+target.getName()+"'s "+itemName(item.getItemId())
                        +". All upgrade slots were preserved. Scroll items and mesos were not consumed.";
        } finally {if(secondLocked)second.releaseClient();first.releaseClient();}
    }
    static void copyScrollStats(Equip from,Equip to) {
        to.setStr(from.getStr());to.setDex(from.getDex());to.setInt(from.getInt());to.setLuk(from.getLuk());
        to.setHp(from.getHp());to.setMp(from.getMp());to.setWatk(from.getWatk());to.setMatk(from.getMatk());
        to.setWdef(from.getWdef());to.setMdef(from.getMdef());to.setAcc(from.getAcc());to.setAvoid(from.getAvoid());
        to.setHands(from.getHands());to.setSpeed(from.getSpeed());to.setJump(from.getJump());to.setVicious(from.getVicious());
        to.setFlag(from.getFlag());to.setLevel(from.getLevel());
    }
    private static String itemName(int id){String name=ItemInformationProvider.getInstance().getName(id);return name==null?Integer.toString(id):name;}
}

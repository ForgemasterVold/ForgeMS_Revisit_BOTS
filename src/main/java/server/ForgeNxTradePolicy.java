package server;
import client.inventory.Item;import constants.inventory.ItemConstants;
/** Ordinary NX can move between players; locked, bound and summoned instances cannot. */
public final class ForgeNxTradePolicy {
 private ForgeNxTradePolicy(){}
 public static boolean canOffer(Item item){return item!=null&&item.getPosition()>0&&(item.getFlag()&(ItemConstants.LOCK|ItemConstants.UNTRADEABLE))==0&&!item.isUntradeable()&&(item.getPet()==null||!item.getPet().isSummoned());}
}

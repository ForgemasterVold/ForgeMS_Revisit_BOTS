package server;
import client.inventory.Item;import java.util.List;
/** Paul grants these with the chosen starter bundle in the same inventory save. */
public final class ForgeStarterSupplies {
 private ForgeStarterSupplies(){}
 public static final int POWER_ELIXIR=2000005,ONYX_APPLE=2022179,WEAPON_SCROLL=2040805,MAGIC_SCROLL=2040816;
 public static int scroll(int job,int bundle){boolean mage=(job%1000)/100==2;return mage||bundle==1?MAGIC_SCROLL:WEAPON_SCROLL;}
 public static List<Item> items(int job,int bundle){return List.of(new Item(POWER_ELIXIR,(short)0,(short)25),new Item(ONYX_APPLE,(short)0,(short)5),new Item(scroll(job,bundle),(short)0,(short)7));}
}

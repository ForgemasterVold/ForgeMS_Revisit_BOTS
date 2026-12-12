package server;
import com.google.gson.*;import org.junit.jupiter.api.Test;import tools.DatabaseConnection;import tools.PacketCreator;import java.nio.file.*;import java.util.*;import static org.junit.jupiter.api.Assertions.*;
class PagedCosmeticShopTest {
 @Test void allCatalogItemsHaveExactlyOneSmallSqlPageAt1000Mesos()throws Exception{
  assertTrue(DatabaseConnection.initializeConnectionPool());var plan=JsonParser.parseString(Files.readString(Path.of("C:/ForgeMS_current/ForgeMS_clean/new client Dec push/Cosmetic Shop Disconnect and PQ Solo/shop-pages.json"))).getAsJsonObject();Set<Integer> ids=new HashSet<>();int pageCount=0;
  for(var element:plan.getAsJsonArray("pages")){var page=element.getAsJsonObject();int sid=page.get("shopId").getAsInt();var shop=Shop.createFromDB(sid,true);assertNotNull(shop);assertEquals(22000,shop.getNpcId());var offers=shop.getOffers();assertEquals(page.getAsJsonArray("items").size(),offers.size());assertTrue(offers.size()<=50);
   for(int i=0;i<offers.size();i++){var offer=offers.get(i);assertEquals(page.getAsJsonArray("items").get(i).getAsInt(),offer.getItemId());assertEquals(1000,offer.getPrice());assertEquals(0,offer.getPitch());assertTrue(ids.add(offer.getItemId()));}
   var packet=PacketCreator.getNPCShop(null,22000,offers).getBytes();assertEquals(8+24*offers.size(),packet.length);assertTrue(packet.length<=1208);pageCount++;
  }
  assertEquals(41,pageCount);assertEquals(1946,ids.size());
 }
}

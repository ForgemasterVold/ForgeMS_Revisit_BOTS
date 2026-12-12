package server;
import client.Character;
import client.Client;
import client.inventory.manipulator.InventoryManipulator;
import com.google.gson.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import tools.DatabaseConnection;
import tools.PacketCreator;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@EnabledIfSystemProperty(named="forgems.fm.boss.runtime.integration",matches="true")
class ChairShopRuntimeTest {
 @Test void actualSqlCatalogAndShopPacketContainEveryAddedItemAndPurchasesCost1000()throws Exception {
  assertTrue(DatabaseConnection.initializeConnectionPool());
  var expected=new HashSet<Integer>();for(var e:JsonParser.parseString(Files.readString(Path.of("C:/ForgeMS_current/ForgeMS_clean/new client Dec push/Shanks Chair Mount Test Shop/catalog.json"))).getAsJsonArray())expected.add(e.getAsJsonObject().get("id").getAsInt());
  Shop shop=Shop.createFromDB(22000,true);assertNotNull(shop);assertEquals(22000,shop.getNpcId());var offers=shop.getOffers();assertEquals(1946,offers.size());var actual=new HashSet<Integer>();for(var offer:offers){assertEquals(1000,offer.getPrice());assertEquals(0,offer.getPitch());assertTrue(actual.add(offer.getItemId()));}assertEquals(expected,actual);
  byte[] wire=PacketCreator.getNPCShop(null,22000,offers).getBytes();assertEquals(1946,(wire[6]&255)|((wire[7]&255)<<8));assertEquals(8+24*1946,wire.length);assertTrue(wire.length<65535);
  Client client=mock(Client.class);Character player=mock(Character.class);when(client.getPlayer()).thenReturn(player);when(player.getMeso()).thenReturn(10000);
  try(var inventory=mockStatic(InventoryManipulator.class)) {
   Set<Integer> categories=new HashSet<>();for(short slot=0;slot<offers.size();slot++){
    int id=offers.get(slot).getItemId();if(!categories.add(id/10000))continue;
    inventory.when(()->InventoryManipulator.checkSpace(client,id,1,"")).thenReturn(true);shop.buy(client,slot,id,(short)1);
    inventory.verify(()->InventoryManipulator.addById(client,id,(short)1,"",-1));
   }
   assertEquals(Set.of(301,190,191),categories);verify(player,times(3)).gainMeso(-1000,false);
  }
 }
}

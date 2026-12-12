package tools;
import client.inventory.Equip;
import net.packet.ByteBufOutPacket;
import org.junit.jupiter.api.Test;
import server.ItemInformationProvider;
import java.sql.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ExtendedScrollPacketTest {
 @Test void actualEquipmentWriterKeeps9999AndTheFollowingStatAligned() throws Exception {
  try(var database=mockStatic(DatabaseConnection.class)) {
   Connection db=mock(Connection.class);PreparedStatement ps=mock(PreparedStatement.class);ResultSet rows=mock(ResultSet.class);when(db.prepareStatement(anyString())).thenReturn(ps);when(ps.executeQuery()).thenReturn(rows);database.when(DatabaseConnection::getConnection).thenReturn(db);ItemInformationProvider.getInstance();
  }
  ItemInformationProvider ii=mock(ItemInformationProvider.class);
  try(var providers=mockStatic(ItemInformationProvider.class)){
   providers.when(ItemInformationProvider::getInstance).thenReturn(ii);
   Equip equipment=new Equip(1302000,(short)1,7);equipment.setLevel(9999);equipment.setStr((short)0x1234);
   ByteBufOutPacket packet=new ByteBufOutPacket();PacketCreator.addItemInfo(packet,equipment,false);byte[] wire=packet.getBytes();
   // position(2), item type(1), ID(4), cash flag(1), expiration(8), slots(1)
   assertEquals(7,wire[16]);assertEquals(9999,(wire[17]&255)|((wire[18]&255)<<8));assertEquals(0x1234,(wire[19]&255)|((wire[20]&255)<<8));
   java.nio.file.Path output=java.nio.file.Path.of(System.getProperty("forgems.projectRoot"),"target/extended-scroll-fixture.bin");java.nio.file.Files.write(output,wire);
   assertEquals(9999,((Equip)equipment.copy()).getLevel());
  }
 }
 @Test void signedLegacyCountersNormalizeButNewValuesDoNotWrap(){
  Equip e=mock(Equip.class,CALLS_REAL_METHODS);e.setLevel(-1);assertEquals(255,e.getLevel());e.setLevel(256);assertEquals(256,e.getLevel());e.setLevel(9999);assertEquals(9999,e.getLevel());assertThrows(IllegalArgumentException.class,()->e.setLevel(10000));
 }
}

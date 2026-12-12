package client.inventory;
import org.junit.jupiter.api.Test;
import server.ItemInformationProvider;
import tools.DatabaseConnection;
import javax.sql.rowset.RowSetMetaDataImpl;
import javax.sql.rowset.RowSetProvider;
import java.sql.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ItemCounterPersistenceTest {
 @Test void theRealEquipmentLoaderReadsAnIntCounterAndKeepsItOnCopy()throws Exception{
  try(var database=mockStatic(DatabaseConnection.class)){
   Connection db=mock(Connection.class);PreparedStatement ps=mock(PreparedStatement.class);ResultSet data=mock(ResultSet.class);when(db.prepareStatement(anyString())).thenReturn(ps);when(ps.executeQuery()).thenReturn(data);database.when(DatabaseConnection::getConnection).thenReturn(db);ItemInformationProvider.getInstance();
  }
  ItemInformationProvider ii=mock(ItemInformationProvider.class);
  try(var providers=mockStatic(ItemInformationProvider.class)){
   providers.when(ItemInformationProvider::getInstance).thenReturn(ii);
   String[] columns={"itemid","position","owner","quantity","acc","avoid","dex","hands","hp","int","jump","vicious","flag","luk","matk","mdef","mp","speed","str","watk","wdef","upgradeslots","level","itemexp","itemlevel","expiration","giftFrom","ringid"};
   var rows=RowSetProvider.newFactory().createCachedRowSet();var metadata=new RowSetMetaDataImpl();metadata.setColumnCount(columns.length);
   for(int i=0;i<columns.length;i++){metadata.setColumnName(i+1,columns[i]);metadata.setColumnType(i+1,columns[i].equals("owner")||columns[i].equals("giftFrom")?Types.VARCHAR:Types.INTEGER);}
   rows.setMetaData(metadata);rows.moveToInsertRow();for(int i=0;i<columns.length;i++){if(columns[i].equals("owner")||columns[i].equals("giftFrom"))rows.updateString(i+1,"");else rows.updateInt(i+1,0);}
   rows.updateInt("itemid",1302000);rows.updateInt("quantity",1);rows.updateInt("ringid",-1);rows.updateInt("level",9999);rows.insertRow();rows.moveToCurrentRow();rows.beforeFirst();assertTrue(rows.next());
   var loader=ItemFactory.class.getDeclaredMethod("loadEquipFromResultSet",ResultSet.class);loader.setAccessible(true);Equip equipment=(Equip)loader.invoke(null,rows);
   assertEquals(9999,equipment.getLevel());assertEquals(9999,((Equip)equipment.copy()).getLevel());
  }
 }
}

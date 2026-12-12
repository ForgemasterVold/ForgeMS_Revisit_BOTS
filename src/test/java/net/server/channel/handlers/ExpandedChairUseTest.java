package net.server.channel.handlers;
import client.Client;
import client.Character;
import client.inventory.Inventory;
import client.inventory.InventoryType;
import client.inventory.Item;
import constants.id.ItemId;
import net.packet.InPacket;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ExpandedChairUseTest {
 @Test void supportsTheWholeChairCategoryWithoutAcceptingOtherSetupItems(){
  for(int id:new int[]{3010000,3011000,3012000,3015984,3018000,3019999})assertTrue(ItemId.isChair(id));
  for(int id:new int[]{0,-3010000,3009999,3020000,3990000})assertFalse(ItemId.isChair(id));
 }
 @Test void anOwnedNewerChairUsesTheNormalSittingAndClientLockFlow(){
  Client c=mock(Client.class);Character chr=mock(Character.class);Inventory inventory=mock(Inventory.class);InPacket p=mock(InPacket.class);
  when(p.readInt()).thenReturn(3018000);when(c.getPlayer()).thenReturn(chr);when(chr.getInventory(InventoryType.SETUP)).thenReturn(inventory);when(inventory.findById(3018000)).thenReturn(mock(Item.class));when(c.tryacquireClient()).thenReturn(true);
  new UseChairHandler().handlePacket(p,c);verify(chr).sitChair(3018000);verify(c).releaseClient();
 }
 @Test void anUnownedNewChairStillCannotBeUsed(){
  Client c=mock(Client.class);Character chr=mock(Character.class);Inventory inventory=mock(Inventory.class);InPacket p=mock(InPacket.class);when(p.readInt()).thenReturn(3018000);when(c.getPlayer()).thenReturn(chr);when(chr.getInventory(InventoryType.SETUP)).thenReturn(inventory);
  new UseChairHandler().handlePacket(p,c);verify(chr,never()).sitChair(anyInt());verify(c,never()).tryacquireClient();
 }
}

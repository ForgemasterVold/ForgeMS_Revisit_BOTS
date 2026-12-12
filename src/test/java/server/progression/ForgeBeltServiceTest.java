package server.progression;

import client.Character;
import client.inventory.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForgeBeltServiceTest {
    @Test void cannotClaimFirstBeltBeforeFifteenRebirths() {
        Character player = mock(Character.class);
        Inventory bag = mock(Inventory.class);
        when(player.getInventory(any())).thenReturn(bag);
        when(bag.list()).thenReturn(List.of());
        when(player.getReborns()).thenReturn(14L);
        assertFalse(ForgeBeltService.exchangeNext(player));
        verify(bag, never()).addItem(any());
    }
    @Test void equippedBeltCannotBeConsumedEvenAtHighRebirthCount() {
        Character player = mock(Character.class);
        Inventory bag = mock(Inventory.class), worn = mock(Inventory.class);
        Item belt = mock(Item.class);
        when(belt.getItemId()).thenReturn(1132000);
        when(player.getInventory(InventoryType.EQUIP)).thenReturn(bag);
        when(player.getInventory(InventoryType.EQUIPPED)).thenReturn(worn);
        when(bag.list()).thenReturn(List.of());
        when(worn.list()).thenReturn(List.of(belt));
        when(player.getReborns()).thenReturn(5000L);
        assertFalse(ForgeBeltService.exchangeNext(player));
    }
}

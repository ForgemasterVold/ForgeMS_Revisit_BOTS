package server.progression;

import client.inventory.Equip;
import client.inventory.Item;
import org.junit.jupiter.api.Test;
import server.CashShop.CashItemFactory;
import server.CashShop.CashItem;
import java.util.Map;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForgeNxItemPolicyTest {
    @Test void cashItemsCannotAcquireAnExpiration() {
        Item item = new Item(5040000, (short) 1, (short) 1);
        item.setExpiration(1);
        assertEquals(-1, item.getExpiration());
        assertEquals(-1, item.copy().getExpiration());
    }
    @Test void existingRawCashExpirationIsIgnored() throws Exception {
        Item item = new Item(5040000, (short) 1, (short) 1);
        var expiration = Item.class.getDeclaredField("expiration");
        expiration.setAccessible(true);
        expiration.setLong(item, 1);
        assertEquals(-1, item.getExpiration());
    }
    @Test void nonCashQuestItemsKeepTheirExpiration() {
        Item item = new Item(4030000, (short) 1, (short) 1);
        item.setExpiration(123456);
        assertEquals(123456, item.getExpiration());
    }
    @Test void cashPetsUseTheExistingPermanentPetSentinel() {
        assertEquals(Long.MAX_VALUE, ForgeNxItemPolicy.expiration(5000000, 1));
    }
    @Test void glassesHaveMaximumStatsButKeepSpeedAndUpgradeSlots() {
        Equip glasses = mock(Equip.class);
        when(glasses.getItemId()).thenReturn(1022037);
        ForgeNxItemPolicy.applyGlassesStats(glasses);
        short max = 32767;
        verify(glasses).setStr(max); verify(glasses).setDex(max); verify(glasses).setInt(max);
        verify(glasses).setLuk(max); verify(glasses).setHp(max); verify(glasses).setMp(max);
        verify(glasses).setWatk(max); verify(glasses).setMatk(max); verify(glasses).setWdef(max);
        verify(glasses).setMdef(max); verify(glasses).setAcc(max); verify(glasses).setAvoid(max);
        verify(glasses).setJump(max); verify(glasses).setHands(max);
        verify(glasses, never()).setSpeed(anyShort());
        verify(glasses, never()).setUpgradeSlots(anyByte());
        verify(glasses).setExpiration(-1);
    }
    @Test void glassesCannotBeSoldAndOtherItemsAreNotRestricted() {
        assertTrue(CashItemFactory.isRestrictedSale(1022037));
        assertFalse(CashItemFactory.isRestrictedSale(5040000));
    }
    @Test void packagesContainingGlassesAreNotOnSale() throws Exception {
        var constructor = CashItem.class.getDeclaredConstructor(int.class, int.class, int.class,
                long.class, short.class, boolean.class);
        constructor.setAccessible(true);
        CashItem glasses = constructor.newInstance(1, 1022037, 100, 90L, (short) 1, true);
        CashItem bundle = constructor.newInstance(2, 9100000, 100, 90L, (short) 1, true);
        var items = CashItemFactory.class.getDeclaredField("items");
        var packages = CashItemFactory.class.getDeclaredField("packages");
        items.setAccessible(true); packages.setAccessible(true);
        Object oldItems = items.get(null), oldPackages = packages.get(null);
        try {
            items.set(null, Map.of(1, glasses, 2, bundle));
            packages.set(null, Map.of(9100000, List.of(1)));
            assertFalse(glasses.isOnSale());
            assertFalse(bundle.isOnSale());
        } finally {
            items.set(null, oldItems); packages.set(null, oldPackages);
        }
    }
    @Test void otherEquipmentStatsAreUnchanged() {
        Equip regular = mock(Equip.class);
        when(regular.getItemId()).thenReturn(1302000);
        ForgeNxItemPolicy.applyGlassesStats(regular);
        verify(regular).getItemId();
        verifyNoMoreInteractions(regular);
    }
}

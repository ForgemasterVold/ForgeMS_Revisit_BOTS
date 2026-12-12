package server.progression;

import client.inventory.InventoryType;
import org.junit.jupiter.api.Test;
import server.console.service.ItemForgeService.ForgeRequest;
import static org.junit.jupiter.api.Assertions.*;

class ForgeScrollerBatchLimitTest {
    private static ForgeRequest request(int count) {
        return new ForgeRequest(1, InventoryType.EQUIP, (short) 1, InventoryType.USE, (short) 1, count);
    }
    @Test void acceptsEveryBatchFromOneToNinetyNine() {
        for (int count = 1; count <= 99; count++) assertEquals(count, request(count).scrollApplications());
    }
    @Test void refusesZeroNegativeAndOverLimitBatches() {
        for (int count : new int[]{0, -1, 100, Integer.MAX_VALUE})
            assertThrows(IllegalArgumentException.class, () -> request(count));
    }
}

package server.progression;

import client.Character;
import client.inventory.*;
import client.inventory.manipulator.InventoryManipulator;
import server.ItemInformationProvider;

/** Same sequential milestones as Mr. Thunder; equipped belts must be unequipped. */
public final class ForgeBeltService {
    private ForgeBeltService() {}
    private static final long[] REQUIRED = {15, 50, 125, 250, 500, 1000, 2000, 3000, 4000, 5000};
    public static boolean exchangeNext(Character player) {
        synchronized (player) {
            Inventory inventory = player.getInventory(InventoryType.EQUIP);
            int highest = -1;
            for (InventoryType type : new InventoryType[]{InventoryType.EQUIP, InventoryType.EQUIPPED})
                for (Item item : player.getInventory(type).list())
                    if (item.getItemId() >= 1132000 && item.getItemId() <= 1132009)
                        highest = Math.max(highest, item.getItemId() - 1132000);
            int next = highest + 1;
            if (next >= REQUIRED.length || player.getReborns() < REQUIRED[next]) return false;
            Item previous = highest < 0 ? null : inventory.findById(1132000 + highest);
            if (highest >= 0 && previous == null) return false;
            // Prepare the reward before touching the old belt.
            Equip reward = (Equip) ItemInformationProvider.getInstance().getEquipById(1132000 + next);
            if (reward == null || inventory.isFull()) return false;
            if (InventoryManipulator.addFromDrop(player.getClient(), reward, false)) {
                if (previous != null) InventoryManipulator.removeById(player.getClient(), InventoryType.EQUIP,
                        previous.getItemId(), 1, false, false);
                return true;
            }
            return false;
        }
    }
}

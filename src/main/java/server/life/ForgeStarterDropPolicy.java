package server.life;

import constants.inventory.ItemConstants;
import server.ForgeStarterService;

/** Starter-map monster loot restriction, covering ordinary, quest and global drops. */
public final class ForgeStarterDropPolicy {
    private ForgeStarterDropPolicy() {}

    public static boolean allows(int mapId, int itemId) {
        return mapId != ForgeStarterService.FIELD
                || !(ItemConstants.isEquipment(itemId) || itemId / 10000 == 204 || itemId == 2340000);
    }
}
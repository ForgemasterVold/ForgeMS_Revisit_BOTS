package server.console.model;

import client.inventory.InventoryType;

public record ConsoleInventoryItem(
        InventoryType inventoryType,
        short slot,
        int itemId,
        String itemName,
        short quantity,
        String owner,
        long expiration
) {
}

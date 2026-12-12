package server.console.model;

import java.util.List;

public record ConsoleInventorySnapshot(
        boolean available,
        String playerName,
        String message,
        List<ConsoleInventoryItem> items
) {
    public ConsoleInventorySnapshot {
        items = List.copyOf(items);
    }

    public static ConsoleInventorySnapshot available(String playerName, List<ConsoleInventoryItem> items) {
        return new ConsoleInventorySnapshot(true, playerName, "", items);
    }

    public static ConsoleInventorySnapshot unavailable(String message) {
        return new ConsoleInventorySnapshot(false, "", message, List.of());
    }
}

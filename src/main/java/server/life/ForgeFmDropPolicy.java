package server.life;

/** FM-only monster loot restriction, independent of the optional world drop filter. */
public final class ForgeFmDropPolicy {
    private ForgeFmDropPolicy() {}

    public static boolean isFreeMarket(int mapId) {
        return mapId >= 910000000 && mapId <= 910000022;
    }

    public static boolean allows(int mapId, int itemId) {
        // Use the existing HP/MP potion predicate (including elixirs).
        // Do not allow all USE items: that would admit scrolls, books and coupons.
        return !isFreeMarket(mapId) || itemId == 0 || constants.inventory.ItemConstants.isPotion(itemId);
    }
}

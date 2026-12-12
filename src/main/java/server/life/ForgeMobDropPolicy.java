package server.life;

import constants.inventory.ItemConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * ForgeMS's reversible, server-wide monster drop filter for a rebirth economy.
 * The database remains untouched so the original Cosmic drop table can be
 * restored immediately by disabling the feature flag.
 */
public final class ForgeMobDropPolicy {
    private static final Logger log = LoggerFactory.getLogger(ForgeMobDropPolicy.class);

    private static final Set<Integer> BUILT_IN_ALLOWLIST = Set.of(
            4000313, // ForgeMS Gold Leaf / Golden Maple Leaf
            4001126, // global Maple Leaf currency
            4031019, // Treasure Hunt Scroll of Secrets
            4031865, // 100 NX card
            4031866  // 250 NX card
    );

    private final Set<Integer> craftingItemIds;
    private final Set<Integer> itemAllowlist;

    ForgeMobDropPolicy(Collection<Integer> craftingItemIds, Collection<Integer> configuredAllowlist) {
        this.craftingItemIds = Set.copyOf(craftingItemIds);
        Set<Integer> allowlist = new HashSet<>(BUILT_IN_ALLOWLIST);
        if (configuredAllowlist != null) {
            allowlist.addAll(configuredAllowlist);
        }
        this.itemAllowlist = Set.copyOf(allowlist);
    }

    public static ForgeMobDropPolicy load(Collection<Integer> configuredAllowlist) {
        Set<Integer> craftingItemIds = new HashSet<>();
        String sql = """
                SELECT req_item AS itemid FROM makerrecipedata
                UNION SELECT catalyst AS itemid FROM makercreatedata WHERE catalyst > 0
                UNION SELECT req_item AS itemid FROM makercreatedata WHERE req_item > 0
                """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                craftingItemIds.add(rs.getInt("itemid"));
            }
            log.info("ForgeMS mob drop policy loaded {} database crafting ingredients", craftingItemIds.size());
        } catch (SQLException e) {
            // Common crafting ranges are still filtered if an older database has
            // no Maker tables. Keep startup available and make the fallback clear.
            log.warn("Unable to load Maker ingredients for the ForgeMS mob drop policy; using ID ranges", e);
        }

        return new ForgeMobDropPolicy(craftingItemIds, configuredAllowlist);
    }

    public boolean allows(int itemId, int questId) {
        if (itemId == 0 || questId > 0 || itemAllowlist.contains(itemId)) {
            return true;
        }

        if (isSkillOrMasteryBook(itemId)) {
            return false;
        }
        if (ItemConstants.isEquipment(itemId)) {
            return true;
        }
        if (isEquipmentScroll(itemId)) {
            return true;
        }
        if (ItemConstants.isConsumable(itemId)) {
            // Keep useful v83 potions and food in the normal drop pool.  Cash
            // coupons, pets, skill books, and other premium categories do not
            // satisfy this predicate and remain filtered below.
            return true;
        }

        return isEtcItem(itemId) && !isCraftingMaterial(itemId);
    }

    private boolean isCraftingMaterial(int itemId) {
        return craftingItemIds.contains(itemId)
                || between(itemId, 4003000, 4003005) // processed wood and screws
                || between(itemId, 4004000, 4005004) // crystal ores and refined crystals
                || between(itemId, 4007000, 4007007) // Maker powders
                || between(itemId, 4010000, 4021010) // mineral/jewel ores and plates
                || between(itemId, 4130000, 4130029) // equipment stimulators
                || between(itemId, 4250000, 4260008); // Maker reagents and monster crystals
    }

    private static boolean isEquipmentScroll(int itemId) {
        return itemId / 10000 == 204 || itemId == 2340000;
    }

    private static boolean isSkillOrMasteryBook(int itemId) {
        int itemType = itemId / 10000;
        return itemType == 228 || itemType == 229;
    }

    private static boolean isEtcItem(int itemId) {
        return itemId >= 4000000 && itemId < 5000000;
    }

    private static boolean between(int itemId, int minimum, int maximum) {
        return itemId >= minimum && itemId <= maximum;
    }
}

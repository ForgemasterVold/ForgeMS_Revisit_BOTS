package server.progression;

import client.inventory.Equip;
import constants.inventory.ItemConstants;
import server.ItemInformationProvider;
import java.util.Collection;
import java.util.Set;

/** Permanent cash items and the reserved ForgeMS Frameless Glasses reward. */
public final class ForgeNxItemPolicy {
    public static final int FRAMELESS_GLASSES = 1022037;
    private static volatile Set<Integer> commodityIds = Set.of();
    private ForgeNxItemPolicy() {}

    public static void registerCommodities(Collection<Integer> ids) { commodityIds = Set.copyOf(ids); }
    public static boolean isPermanent(int id) {
        return id == FRAMELESS_GLASSES || id / 1000000 == 5 || commodityIds.contains(id)
                || id / 1000000 == 1 && ItemInformationProvider.getInstance().isCash(id);
    }
    public static long expiration(int id, long requested) {
        if (isPermanent(id)) return ItemConstants.isPet(id) ? Long.MAX_VALUE : -1;
        return requested;
    }
    public static void applyGlassesStats(Equip equip) {
        if (equip.getItemId() != FRAMELESS_GLASSES) return;
        short max = Short.MAX_VALUE;
        equip.setStr(max); equip.setDex(max); equip.setInt(max); equip.setLuk(max);
        equip.setHp(max); equip.setMp(max); equip.setWatk(max); equip.setMatk(max);
        equip.setWdef(max); equip.setMdef(max); equip.setAcc(max); equip.setAvoid(max);
        equip.setJump(max); equip.setHands(max);
        equip.setExpiration(-1);
        // Speed, upgrade slots, flags, owner and provenance are deliberately unchanged.
    }
}

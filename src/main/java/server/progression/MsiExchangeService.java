package server.progression;

import client.Character;
import client.inventory.Equip;

/** Authoritative base-stat/AP consumption used by the ForgeMS MSI exchange. */
public final class MsiExchangeService {
    private MsiExchangeService() {
    }

    public static boolean completeExchange(Character player, Equip equipment,
                                           int requiredStat, int resetStat, int itemStat) {
        if (player == null || equipment == null || requiredStat < 4 || resetStat < 4
                || itemStat < 0 || itemStat > Short.MAX_VALUE) {
            return false;
        }

        synchronized (player) {
            if (player.getStr() < requiredStat
                    || player.getDex() < requiredStat
                    || player.getInt() < requiredStat
                    || player.getLuk() < requiredStat) {
                return false;
            }

            short oldStr = equipment.getStr();
            short oldDex = equipment.getDex();
            short oldInt = equipment.getInt();
            short oldLuk = equipment.getLuk();
            try {
                short forgedStat = (short) itemStat;
                equipment.setStr(forgedStat);
                equipment.setDex(forgedStat);
                equipment.setInt(forgedStat);
                equipment.setLuk(forgedStat);

                player.updateStrDexIntLuk(resetStat);
                player.changeRemainingAp(0, false);
                return true;
            } catch (RuntimeException exception) {
                equipment.setStr(oldStr);
                equipment.setDex(oldDex);
                equipment.setInt(oldInt);
                equipment.setLuk(oldLuk);
                throw exception;
            }
        }
    }
}

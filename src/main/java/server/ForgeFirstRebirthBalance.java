package server;

/** First-rebirth farming rewards, scoped to the original FM 2-6 training rooms. */
public final class ForgeFirstRebirthBalance {
    private ForgeFirstRebirthBalance() {}

    public static boolean applies(int mapId, int monsterId) {
        return mapId >= 910000002 && mapId <= 910000006
                && switch (monsterId) {
                    case 9400203, 7140000, 7160000, 8190003, 8190004 -> true;
                    default -> false;
                };
    }

    public static int experience(int mapId, int monsterId, int nativeExp) {
        if (!applies(mapId, monsterId)) return nativeExp;
        return switch (monsterId) {
            case 9400203 -> 500;
            case 7140000 -> 550;
            case 7160000 -> 600;
            case 8190003 -> 700;
            case 8190004 -> 750;
            default -> nativeExp;
        };
    }

    /** Upper bounds stay exclusive, matching MapleMap's ordinary meso roll. */
    public static int mesoMinimum(int mapId, int monsterId, int nativeMinimum) {
        if (!applies(mapId, monsterId)) return nativeMinimum;
        return switch (monsterId) {
            case 9400203 -> 100;
            case 7140000 -> 110;
            case 7160000 -> 120;
            case 8190003 -> 140;
            case 8190004 -> 150;
            default -> nativeMinimum;
        };
    }

    public static int mesoMaximum(int mapId, int monsterId, int nativeMaximum) {
        if (!applies(mapId, monsterId)) return nativeMaximum;
        return switch (monsterId) {
            case 9400203 -> 180;
            case 7140000 -> 200;
            case 7160000 -> 220;
            case 8190003 -> 250;
            case 8190004 -> 270;
            default -> nativeMaximum;
        };
    }
}

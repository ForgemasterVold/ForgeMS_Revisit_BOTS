package constants.game;

/** ForgeMS display names only. Numeric job IDs, skills and mechanics stay canonical. */
public final class ForgeExplorerRoles {
    private ForgeExplorerRoles() {}
    public static String nameOf(int id) {
        return switch(id) {
            case 0 -> "Wanderer";
            case 100 -> "Viking";
            case 110 -> "Raider";
            case 111 -> "Huscarl";
            case 112 -> "Einherjar";
            case 120 -> "Shieldbearer";
            case 121 -> "Thane";
            case 122 -> "Oathsworn";
            case 130 -> "Spearhand";
            case 131 -> "Drakeguard";
            case 132 -> "Berserker";
            case 200 -> "Seer";
            case 210 -> "Ember Seer";
            case 211 -> "Flameweaver";
            case 212 -> "Chaos Seiðmaðr";
            case 220 -> "Frost Seer";
            case 221 -> "Stormweaver";
            case 222 -> "Storm Seiðmaðr";
            case 230 -> "Runekeeper";
            case 231 -> "Gothi";
            case 232 -> "High Gothi";
            case 300 -> "Tracker";
            case 310 -> "Huntsman";
            case 311 -> "Wildwarden";
            case 312 -> "Ullr's Chosen";
            case 320 -> "Bolt Scout";
            case 321 -> "Eagle Eye";
            case 322 -> "Oathpiercer";
            case 400 -> "Shadowborn";
            case 410 -> "Nightstalker";
            case 411 -> "Ravenwalker";
            case 412 -> "Ravenlord";
            case 420 -> "Outrider";
            case 421 -> "Reaver";
            case 422 -> "Nightsworn";
            case 500 -> "Seafarer";
            case 510 -> "Wavefighter";
            case 511 -> "Stormreaver";
            case 512 -> "Stormfist";
            case 520 -> "Harpooner";
            case 521 -> "Sea Reaver";
            case 522 -> "Sea Jarl";
            default -> null;
        };
    }
}

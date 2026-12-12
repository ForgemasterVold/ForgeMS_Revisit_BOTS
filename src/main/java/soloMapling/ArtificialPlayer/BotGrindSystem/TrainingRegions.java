package soloMapling.ArtificialPlayer.BotGrindSystem;

// ForgeMS field-region allowlist, expanded for the v83 towns and regional hubs.
// Dedicated ForgeMS boss arenas are excluded before checking region windows.
// Historical SoloMapling policy below describes the original narrower list:
// Which map regions training bots may grind in: original-MapleStory content only (Victoria Island +
// Sleepywood, Orbis, El Nath, Ludibrium continent). Keeps discovery off Aqua Road / Leafre / Mu Lung /
// Cygnus / new-school maps even when a portal makes them reachable. Checked in TrainingMapFinder before
// the level band. Windows are [min, max) over the 9-digit map-id region prefix (verified vs MapId.java:
// HENESYS 100000000, SLEEPYWOOD 105040300, ORBIS 200000000, EL_NATH 211000000, LUDIBRIUM 220000000;
// excluded anchors AQUARIUM 230000000, LEAFRE 240000000, ELLIN_FOREST 300000000). Ours (SoloMapling).
public final class TrainingRegions {

    private TrainingRegions() {}

    // Each row is [minInclusive, maxExclusive].
    private static final int[][] ALLOWED = {
            {100000000, 110000000}, // Victoria Island + Sleepywood (Henesys/Ellinia/Perion/Kerning/Lith/Sleepywood + fields/dungeons)
            {200000000, 201000000}, // Orbis (town, tower, cloud park, sky fields)
            {211000000, 212000000}, // El Nath (town + dungeon: Ice Valley, Wolf Territory, Sharp Cliff, Dead Mine)
            {220000000, 223000000}, // Ludibrium continent: Ludibrium + Eos Tower + Deep Ludi, plus Omega Sector / Korean Folk Town (original v83)
            {120000000, 121000000}, // Nautilus
            {230000000, 231000000}, // Aqua Road
            {240000000, 241000000}, // Leafre
            {250000000, 252000000}, // Mu Lung / Herb Town
            {260000000, 262000000}, // Ariant / Magatia
            {540000000, 542000000}, // Singapore / Boat Quay
            {600000000, 601000000}, // New Leaf City
            {800000000, 802000000}, // Mushroom Shrine / Showa
    };

    public static boolean isAllowed(int mapId) {
        if (server.maps.boss.ForgeBossEncounter.findByMapId(mapId).isPresent()) {
            return false;
        }
        for (int[] window : ALLOWED) {
            if (mapId >= window[0] && mapId < window[1]) {
                return true;
            }
        }
        return false;
    }
}

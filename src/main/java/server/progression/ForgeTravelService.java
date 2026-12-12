package server.progression;

import client.Character;
import client.BotClient;
import server.maps.MapleMap;
import server.maps.boss.ForgeBossEncounter;
import java.util.Set;

/** Travel without an NPC conversation; uses the taxi menu's destination allowlist. */
public final class ForgeTravelService {
    private ForgeTravelService() {}
    private static final Set<Integer> TAXI = Set.of(
        100000000,101000000,102000000,103000000,104000000,105040300,120000000,
        200000000,211000000,220000000,221000000,222000000,230000000,240000000,
        250000000,251000000,260000000,261000000,600000000,800000000,801000000,
        104040000,104010001,101040001,101030001,100040101,105040306,106000001,
        105090300,105050000,200010000,200010301,200010302,220010500,
        211040500,211040600,211040800,211041100,211041200,211041300,211041400,
        220050300,220070300,250010503,250010504,600020300,220080000,
        240040510,240040511,240040520,240040521,910000000,680000000,680000100,
        680000200,220010001);
    public static boolean canTravel(Character player) {
        return player != null && player.isAlive() && player.getTrade() == null
            && player.getJailExpirationTimeLeft() <= 0 && !player.isChangingMaps()
            && player.getEventInstance() == null;
    }
    public static boolean taxi(Character player, int destination) {
        return TAXI.contains(destination) && warp(player, destination);
    }
    public static boolean trainingRoom(Character player, int room) {
        if (room < 910000001 || room > 910000006 || !canTravel(player)) return false;
        MapleMap target = player.getClient().getChannelServer().getMapFactory().getMap(room);
        synchronized (target) {
            if (ForgeBotActions.isManaged(player) && !ForgeBotRoomPolicy.canHostTrainingBot(target, player)) return false;
            return warp(player, room);
        }
    }
    public static boolean boss(Character player, ForgeBossEncounter encounter) {
        if (player.getClient() instanceof BotClient) {
            if (player.getParty() == null) return false;
            Character leader = player.getClient().getChannelServer().getPlayerStorage()
                    .getCharacterById(player.getParty().getLeaderId());
            if (leader == null || leader.getClient() instanceof BotClient
                    || leader.getMapId() != encounter.mapId()) return false;
        }
        return warp(player, encounter.mapId());
    }
    private static boolean warp(Character player, int destination) {
        if (!canTravel(player) || player.getMapId() == destination) return false;
        MapleMap target = player.getClient().getChannelServer().getMapFactory().getMap(destination);
        if (target == null || target.getPortal(0) == null) return false;
        player.changeMap(target, target.getPortal(0));
        return player.getMapId() == destination;
    }
}

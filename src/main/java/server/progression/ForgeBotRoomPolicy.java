package server.progression;

import client.Character;
import server.maps.MapleMap;
import java.util.concurrent.ThreadLocalRandom;

public final class ForgeBotRoomPolicy {
    private ForgeBotRoomPolicy() {}
    public static boolean isTrainingRoom(int id) { return id >= 910000001 && id <= 910000006; }
    public static boolean canEnter(Character bot, int id) {
        if (!ForgeBotActions.isManaged(bot)) return true;
        if (server.maps.fmboss.ForgeFmBossSpawnerService.isBossRoom(id)) return false;
        if (server.maps.boss.ForgeBossEncounter.findByMapId(id).isPresent()) {
            if (bot.getParty() == null) return false;
            Character leader = bot.getClient().getChannelServer().getPlayerStorage()
                    .getCharacterById(bot.getParty().getLeaderId());
            return leader != null && !(leader.getClient() instanceof client.BotClient)
                    && leader.getMapId() == id;
        }
        return true;
    }
    public static boolean hasHuman(MapleMap map) {
        return map.getAllPlayers().stream().anyMatch(p -> !(p.getClient() instanceof client.BotClient));
    }
    /** Allow visible co-training/party recruitment without filling a player's room with bots. */
    public static boolean canHostTrainingBot(MapleMap map, Character candidate) {
        if (!isTrainingRoom(map.getId())) return false;
        long humans = map.getAllPlayers().stream()
                .filter(p -> !(p.getClient() instanceof client.BotClient)).count();
        long otherBots = map.getAllPlayers().stream()
                .filter(p -> p != candidate && p.getClient() instanceof client.BotClient).count();
        return humans <= 3 && otherBots == 0;
    }
    public static int choose(Character bot) {
        if (!ForgeBotActions.isManaged(bot) || bot.getParty() != null
                || ThreadLocalRandom.current().nextInt(4) != 0) return -1;
        int[] rooms = bot.getLevel() < 30 ? new int[]{910000001}
                : bot.getLevel() < 70 ? new int[]{910000002, 910000003}
                : bot.getLevel() < 110 ? new int[]{910000004} : new int[]{910000005, 910000006};
        for (int room : rooms) {
            MapleMap map = bot.getClient().getChannelServer().getMapFactory().getMap(room);
            if (canHostTrainingBot(map, bot)) return room;
        }
        return -1;
    }
}

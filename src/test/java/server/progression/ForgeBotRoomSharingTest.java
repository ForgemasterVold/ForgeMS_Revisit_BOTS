package server.progression;

import client.BotClient;
import client.Character;
import client.Client;
import org.junit.jupiter.api.Test;
import server.maps.MapleMap;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForgeBotRoomSharingTest {
    private Character human() {
        Character chr = mock(Character.class);
        when(chr.getClient()).thenReturn(mock(Client.class));
        return chr;
    }
    private Character bot() {
        Character chr = mock(Character.class);
        when(chr.getClient()).thenReturn(mock(BotClient.class));
        return chr;
    }
    private MapleMap room(int id, List<Character> players) {
        MapleMap map = mock(MapleMap.class);
        when(map.getId()).thenReturn(id);
        when(map.getAllPlayers()).thenReturn(players);
        return map;
    }
    @Test void permitsOneVisibleBotWithHumans() {
        Character bot = bot();
        assertTrue(ForgeBotRoomPolicy.canHostTrainingBot(room(910000001, List.of(human())), bot));
        assertTrue(ForgeBotRoomPolicy.canHostTrainingBot(room(910000001, List.of(human(), human(), human(), bot)), bot));
    }
    @Test void disallowsSecondBot() {
        assertFalse(ForgeBotRoomPolicy.canHostTrainingBot(room(910000002, List.of(bot())), bot()));
    }
    @Test void avoidsRoomsWithFourHumans() {
        assertFalse(ForgeBotRoomPolicy.canHostTrainingBot(room(910000003,
                List.of(human(), human(), human(), human())), bot()));
    }
    @Test void neverAdmitsABossSpawnerRoomOrMainFmAsTraining() {
        for (int map : new int[]{910000000,910000018,910000019,910000020,910000021,910000022})
            assertFalse(ForgeBotRoomPolicy.canHostTrainingBot(room(map, List.of()), bot()));
    }
}

package server.progression;

import client.Character;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForgeTravelServiceTest {
    @Test void deniesInvalidDestinationsWithoutLoadingMaps() {
        Character player = mock(Character.class);
        assertFalse(ForgeTravelService.taxi(player, 999999999));
        assertFalse(ForgeTravelService.trainingRoom(player, 910000007));
        verifyNoInteractions(player);
    }
    @Test void jailAndMapChangesBlockTravel() {
        Character player = mock(Character.class);
        when(player.isAlive()).thenReturn(true);
        when(player.getJailExpirationTimeLeft()).thenReturn(1000L);
        assertFalse(ForgeTravelService.canTravel(player));
        when(player.getJailExpirationTimeLeft()).thenReturn(0L);
        when(player.isChangingMaps()).thenReturn(true);
        assertFalse(ForgeTravelService.canTravel(player));
    }
    @Test void fmBossSpawnerRoomsAreNotTrainingRooms() {
        assertTrue(ForgeBotRoomPolicy.isTrainingRoom(910000001));
        assertTrue(ForgeBotRoomPolicy.isTrainingRoom(910000006));
        assertFalse(ForgeBotRoomPolicy.isTrainingRoom(910000007));
        assertFalse(ForgeBotRoomPolicy.isTrainingRoom(910000000));
    }
}

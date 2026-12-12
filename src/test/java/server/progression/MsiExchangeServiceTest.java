package server.progression;

import client.Character;
import client.inventory.Equip;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MsiExchangeServiceTest {
    @Test
    void consumesACompleteStatRunAndAllUnspentAp() {
        Character player = maxedCharacter();
        Equip equipment = mock(Equip.class);

        assertTrue(MsiExchangeService.completeExchange(player, equipment, 32767, 4, 32767));
        verify(equipment).setStr((short) 32767);
        verify(equipment).setDex((short) 32767);
        verify(equipment).setInt((short) 32767);
        verify(equipment).setLuk((short) 32767);
        verify(player).updateStrDexIntLuk(4);
        verify(player).changeRemainingAp(0, false);
    }

    @Test
    void refusesAnIncompleteRunWithoutChangingStatsOrAp() {
        Character player = maxedCharacter();
        Equip equipment = mock(Equip.class);
        when(player.getLuk()).thenReturn(32766);

        assertFalse(MsiExchangeService.completeExchange(player, equipment, 32767, 4, 32767));
        verify(equipment, never()).setStr((short) 32767);
        verify(player, never()).updateStrDexIntLuk(4);
        verify(player, never()).changeRemainingAp(0, false);
    }

    private static Character maxedCharacter() {
        Character player = mock(Character.class);
        when(player.getStr()).thenReturn(32767);
        when(player.getDex()).thenReturn(32767);
        when(player.getInt()).thenReturn(32767);
        when(player.getLuk()).thenReturn(32767);
        return player;
    }
}

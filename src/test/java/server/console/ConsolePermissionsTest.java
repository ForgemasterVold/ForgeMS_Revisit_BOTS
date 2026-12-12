package server.console;

import client.Character;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ConsolePermissionsTest {
    @Test
    void appliesLockedForgeMsRoleThresholdsCentrally() {
        Character honored = staff(1);
        Character spark = staff(2);
        Character ember = staff(3);
        Character forgeKeeper = staff(5);
        Character hearthKeeper = staff(6);

        assertFalse(ConsolePermissions.canViewConsole(honored));
        assertFalse(ConsolePermissions.canViewPlayers(honored));
        assertFalse(ConsolePermissions.canObserveChat(honored));
        assertFalse(ConsolePermissions.canWarn(honored));

        assertTrue(ConsolePermissions.canViewConsole(spark));
        assertTrue(ConsolePermissions.canViewPlayerInfo(spark));
        assertTrue(ConsolePermissions.canObserveChat(spark));
        assertTrue(ConsolePermissions.canWarpPlayers(spark));
        assertTrue(ConsolePermissions.canControlEvents(spark));
        assertFalse(ConsolePermissions.canWarn(spark));
        assertFalse(ConsolePermissions.canJail(spark));
        assertFalse(ConsolePermissions.canHealPlayers(spark));

        assertTrue(ConsolePermissions.canWarn(ember));
        assertTrue(ConsolePermissions.canJail(ember));
        assertTrue(ConsolePermissions.canHealPlayers(ember));
        assertFalse(ConsolePermissions.canSavePlayers(ember));

        assertTrue(ConsolePermissions.canSavePlayers(forgeKeeper));
        assertTrue(ConsolePermissions.canControlServer(forgeKeeper));
        assertTrue(ConsolePermissions.canManageServer(forgeKeeper));
        assertTrue(ConsolePermissions.canControlServer(hearthKeeper));
    }

    @Test
    void rejectsOfflineStaffAndMissingActors() {
        Character offlineAdmin = mock(Character.class);
        when(offlineAdmin.gmLevel()).thenReturn(6);
        when(offlineAdmin.isLoggedinWorld()).thenReturn(false);

        assertFalse(ConsolePermissions.canViewPlayerInfo(offlineAdmin));
        assertFalse(ConsolePermissions.canControlServer(offlineAdmin));
        assertFalse(ConsolePermissions.canViewPlayerInfo((Character) null));
    }

    private static Character staff(int gmLevel) {
        Character character = mock(Character.class);
        when(character.gmLevel()).thenReturn(gmLevel);
        when(character.isLoggedinWorld()).thenReturn(true);
        return character;
    }
}

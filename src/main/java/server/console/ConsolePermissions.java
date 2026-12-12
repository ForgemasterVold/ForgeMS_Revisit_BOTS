package server.console;

import client.Character;
import server.console.model.ConsoleActor;

/** Central Phase-1 permission policy. Exact later-phase permissions remain intentionally isolated here. */
public final class ConsolePermissions {
    private ConsolePermissions() {
    }

    public static boolean canViewConsole(Character actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canViewConsole(ConsoleActor actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canViewPlayers(Character actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canViewPlayers(ConsoleActor actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canViewPlayerInfo(Character actor) {
        return canViewPlayers(actor);
    }

    public static boolean canViewPlayerInfo(ConsoleActor actor) {
        return canViewPlayers(actor);
    }

    public static boolean canObserveChat(Character actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canObserveChat(ConsoleActor actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canWarpPlayers(Character actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canWarpPlayers(ConsoleActor actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canWarp(Character actor) {
        return canWarpPlayers(actor);
    }

    public static boolean canWarp(ConsoleActor actor) {
        return canWarpPlayers(actor);
    }

    public static boolean canHealPlayers(Character actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canHealPlayers(ConsoleActor actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canSavePlayers(Character actor) {
        return hasLevel(actor, 5);
    }

    public static boolean canSavePlayers(ConsoleActor actor) {
        return hasLevel(actor, 5);
    }

    public static boolean canModifyEconomy(Character actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canModifyEconomy(ConsoleActor actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canUseItemForge(Character actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canUseItemForge(ConsoleActor actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canModerate(Character actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canModerate(ConsoleActor actor) {
        return hasLevel(actor, 3);
    }

    /** Allows staff to open the investigation/documentation workspace. */
    public static boolean canViewModeration(Character actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canViewModeration(ConsoleActor actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canDocumentModeration(Character actor) {
        return canViewModeration(actor);
    }

    public static boolean canDocumentModeration(ConsoleActor actor) {
        return canViewModeration(actor);
    }

    public static boolean canWarn(Character actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canWarn(ConsoleActor actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canJail(Character actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canJail(ConsoleActor actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canBan(Character actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canBan(ConsoleActor actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canControlEvents(Character actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canControlEvents(ConsoleActor actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canControlBosses(Character actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canControlBosses(ConsoleActor actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canManageMaps(Character actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canManageMaps(ConsoleActor actor) {
        return hasLevel(actor, 3);
    }

    public static boolean canViewExchangeLogs(Character actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canViewExchangeLogs(ConsoleActor actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canViewAdminLogs(Character actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canViewAdminLogs(ConsoleActor actor) {
        return hasLevel(actor, 2);
    }

    public static boolean canControlServer(Character actor) {
        return hasLevel(actor, 5);
    }

    public static boolean canControlServer(ConsoleActor actor) {
        return hasLevel(actor, 5);
    }

    public static boolean canManageServer(Character actor) {
        return canControlServer(actor);
    }

    public static boolean canManageServer(ConsoleActor actor) {
        return canControlServer(actor);
    }

    private static boolean hasLevel(Character actor, int minimumLevel) {
        return actor != null && actor.isLoggedinWorld() && actor.gmLevel() >= minimumLevel;
    }

    private static boolean hasLevel(ConsoleActor actor, int minimumLevel) {
        return actor != null && actor.gmLevel() >= minimumLevel;
    }
}

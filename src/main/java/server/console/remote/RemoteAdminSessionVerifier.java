package server.console.remote;

import client.Character;
import net.server.Server;
import net.server.world.World;
import server.console.model.ConsoleActor;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;

/** Verifies that a remote-console identity currently controls its assigned live GM session. */
@FunctionalInterface
interface RemoteAdminSessionVerifier {
    Verification verify(ConsoleActor configuredActor, String consoleRemoteAddress);

    static RemoteAdminSessionVerifier liveServer() {
        return RemoteAdminSessionVerifier::verifyLiveSession;
    }

    private static Verification verifyLiveSession(ConsoleActor configuredActor, String consoleRemoteAddress) {
        Character character = findOnline(configuredActor.characterId());
        if (character == null) {
            return Verification.denied("Log into the assigned GM character before using the console.");
        }
        if (character.gmLevel() < 2) {
            return Verification.denied("The assigned online character is not a ForgeMS staff account.");
        }
        String gameRemoteAddress = character.getClient() == null
                ? ""
                : character.getClient().getRemoteAddress();
        if (!sameAddress(consoleRemoteAddress, gameRemoteAddress)) {
            return Verification.denied(
                    "The GM game session and this console must connect from the same device/network address.");
        }

        int effectiveGmLevel = Math.min(configuredActor.gmLevel(), character.gmLevel());
        ConsoleActor liveActor = new ConsoleActor(character.getId(), character.getName(), effectiveGmLevel);
        return Verification.approved(liveActor,
                "Verified against the live GM session for " + character.getName() + ".");
    }

    static boolean sameAddress(String first, String second) {
        if (first == null || second == null || first.isBlank() || second.isBlank()) {
            return false;
        }
        try {
            return Arrays.equals(
                    InetAddress.getByName(normalize(first)).getAddress(),
                    InetAddress.getByName(normalize(second)).getAddress());
        } catch (UnknownHostException ignored) {
            return normalize(first).equalsIgnoreCase(normalize(second));
        }
    }

    private static String normalize(String value) {
        String normalized = value.trim();
        if (normalized.startsWith("/") && normalized.length() > 1) {
            normalized = normalized.substring(1);
        }
        if (normalized.startsWith("[") && normalized.endsWith("]") && normalized.length() > 2) {
            normalized = normalized.substring(1, normalized.length() - 1);
        }
        return normalized;
    }

    private static Character findOnline(int characterId) {
        for (World world : Server.getInstance().getWorlds()) {
            Character character = world.getPlayerStorage().getCharacterById(characterId);
            if (character != null && character.isLoggedinWorld()) {
                return character;
            }
        }
        return null;
    }

    record Verification(boolean verified, ConsoleActor actor, String detail) {
        public Verification {
            detail = detail == null ? "" : detail;
            if (verified && actor == null) {
                throw new IllegalArgumentException("A verified console session requires a live actor");
            }
        }

        static Verification approved(ConsoleActor actor, String detail) {
            return new Verification(true, actor, detail);
        }

        static Verification denied(String detail) {
            return new Verification(false, null, detail);
        }
    }
}

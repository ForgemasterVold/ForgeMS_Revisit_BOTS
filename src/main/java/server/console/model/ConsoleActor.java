package server.console.model;

import client.Character;

/** Authenticated staff identity used by local Swing and remote-console transports. */
public record ConsoleActor(int characterId, String name, int gmLevel) {
    public ConsoleActor {
        if (characterId < 1) {
            throw new IllegalArgumentException("Console actor character ID must be positive");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Console actor name is required");
        }
        if (gmLevel < 2) {
            throw new IllegalArgumentException("Console actor must be GM2/Spark or higher");
        }
        name = name.trim();
    }

    public static ConsoleActor fromOnlineCharacter(Character character) {
        if (character == null || !character.isLoggedinWorld()) {
            throw new IllegalArgumentException("An online staff character is required");
        }
        return new ConsoleActor(character.getId(), character.getName(), character.gmLevel());
    }
}

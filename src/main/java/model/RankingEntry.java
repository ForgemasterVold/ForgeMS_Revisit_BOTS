package model;

import java.util.Objects;

public record RankingEntry(int rank, int characterId, String characterName, long value) {

    public RankingEntry {
        if (rank < 1) {
            throw new IllegalArgumentException("Rank must be positive");
        }
        if (characterId < 1) {
            throw new IllegalArgumentException("Character id must be positive");
        }
        Objects.requireNonNull(characterName);
    }
}

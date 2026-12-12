package model.publicapi;

import java.util.Objects;

/** Ranking entry intentionally excludes internal character/account identifiers. */
public record PublicRankingEntry(int rank, String characterName, long value) {
    public PublicRankingEntry {
        if (rank < 1) {
            throw new IllegalArgumentException("Rank must be positive");
        }
        characterName = Objects.requireNonNull(characterName);
    }
}

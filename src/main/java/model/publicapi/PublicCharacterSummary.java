package model.publicapi;

import java.util.Objects;

/** Minimal player-safe row used by the public alphabetical character browser. */
public record PublicCharacterSummary(
        String characterName,
        int level,
        int jobId,
        String jobName,
        long rebirths
) {
    public PublicCharacterSummary {
        characterName = Objects.requireNonNull(characterName);
        jobName = Objects.requireNonNull(jobName);
    }
}

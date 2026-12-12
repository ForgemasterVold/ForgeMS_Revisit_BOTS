package model.publicapi;

import java.util.List;
import java.util.Objects;

/** Public character profile. No account, session, network, or moderation fields belong here. */
public record PublicCharacterProfile(
        String characterName,
        int level,
        int jobId,
        String jobName,
        long rebirths,
        Appearance appearance
) {
    public PublicCharacterProfile {
        characterName = Objects.requireNonNull(characterName);
        jobName = Objects.requireNonNull(jobName);
        appearance = Objects.requireNonNull(appearance);
    }

    public record Appearance(
            int gender,
            int skin,
            int face,
            int hair,
            List<Integer> equippedItemIds,
            boolean rendered
    ) {
        public Appearance {
            equippedItemIds = List.copyOf(equippedItemIds == null ? List.of() : equippedItemIds);
        }
    }
}

package model;

import java.util.Locale;

public enum RankingType {
    LEVEL("level"),
    REBIRTHS("reborns"),
    MESOS("meso"),
    FAME("fame"),
    LIFETIME_GOLD_LEAVES_EARNED("lifetimeGoldLeavesEarned");

    private final String databaseColumn;

    RankingType(String databaseColumn) {
        this.databaseColumn = databaseColumn;
    }

    public String databaseColumn() {
        return databaseColumn;
    }

    public static RankingType fromName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Ranking type must not be blank");
        }

        String normalized = name.trim()
                .toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');
        return switch (normalized) {
            case "GOLD_LEAF", "GOLD_LEAVES", "LIFETIME_GOLD_LEAVES" -> LIFETIME_GOLD_LEAVES_EARNED;
            default -> RankingType.valueOf(normalized);
        };
    }
}

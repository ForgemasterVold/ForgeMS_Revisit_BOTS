package model;

import java.time.Instant;
import java.util.Objects;

public record PlayerReportEntry(
        long reportId,
        Instant reportedAt,
        int reporterId,
        String reporterName,
        int targetId,
        String targetName,
        int reason,
        String description) {

    public PlayerReportEntry {
        if (reportId < 1) {
            throw new IllegalArgumentException("Report id must be positive");
        }
        Objects.requireNonNull(reportedAt);
        reporterName = displayName(reporterName, reporterId);
        targetName = displayName(targetName, targetId);
        description = Objects.requireNonNullElse(description, "").trim();
    }

    private static String displayName(String name, int characterId) {
        return name == null || name.isBlank() ? "#" + characterId : name;
    }
}

package database.moderation;

import database.DaoException;
import org.jdbi.v3.core.Handle;
import tools.DatabaseConnection;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/** Durable staff moderation notes and enforcement history. */
public final class ModerationHistoryDao {
    private final Supplier<Handle> handleSupplier;

    public ModerationHistoryDao() {
        this(DatabaseConnection::getHandle);
    }

    ModerationHistoryDao(Supplier<Handle> handleSupplier) {
        this.handleSupplier = Objects.requireNonNull(handleSupplier);
    }

    public long insert(ModerationRow row) {
        try (Handle handle = handleSupplier.get()) {
            return handle.createUpdate("""
                            INSERT INTO forge_moderation_history
                                (created_at, actor_character_id, actor_name, actor_gm_level,
                                 target_character_id, target_name, category, action_type,
                                 reason, result, duration_minutes)
                            VALUES
                                (:createdAt, :actorId, :actorName, :actorGmLevel,
                                 :targetId, :targetName, :category, :actionType,
                                 :reason, :result, :durationMinutes)
                            """)
                    .bind("createdAt", Timestamp.from(row.timestamp()))
                    .bind("actorId", row.actorId())
                    .bind("actorName", row.actorName())
                    .bind("actorGmLevel", row.actorGmLevel())
                    .bind("targetId", row.targetId())
                    .bind("targetName", row.targetName())
                    .bind("category", row.category())
                    .bind("actionType", row.actionType())
                    .bind("reason", row.reason())
                    .bind("result", row.result())
                    .bind("durationMinutes", Math.max(0, row.durationMinutes()))
                    .executeAndReturnGeneratedKeys("id")
                    .mapTo(Long.class)
                    .one();
        } catch (RuntimeException exception) {
            throw new DaoException("Failed to persist ForgeMS moderation history", exception);
        }
    }

    public List<ModerationRow> findRecentForTarget(int targetId, int limit) {
        if (targetId < 1) {
            throw new IllegalArgumentException("Moderation target ID must be positive");
        }
        if (limit < 1 || limit > 500) {
            throw new IllegalArgumentException("Moderation history limit must be between 1 and 500");
        }
        try (Handle handle = handleSupplier.get()) {
            return handle.createQuery("""
                            SELECT id, created_at, actor_character_id, actor_name, actor_gm_level,
                                   target_character_id, target_name, category, action_type,
                                   reason, result, duration_minutes
                            FROM forge_moderation_history
                            WHERE target_character_id = :targetId
                            ORDER BY created_at DESC, id DESC
                            LIMIT :limit
                            """)
                    .bind("targetId", targetId)
                    .bind("limit", limit)
                    .map((rs, context) -> new ModerationRow(
                            rs.getLong("id"),
                            rs.getTimestamp("created_at").toInstant(),
                            rs.getInt("actor_character_id"),
                            rs.getString("actor_name"),
                            rs.getInt("actor_gm_level"),
                            rs.getInt("target_character_id"),
                            rs.getString("target_name"),
                            rs.getString("category"),
                            rs.getString("action_type"),
                            rs.getString("reason"),
                            rs.getString("result"),
                            rs.getInt("duration_minutes")))
                    .list();
        } catch (RuntimeException exception) {
            throw new DaoException("Failed to load ForgeMS moderation history", exception);
        }
    }

    public record ModerationRow(
            long id,
            Instant timestamp,
            int actorId,
            String actorName,
            int actorGmLevel,
            int targetId,
            String targetName,
            String category,
            String actionType,
            String reason,
            String result,
            int durationMinutes
    ) {
        public ModerationRow {
            actorName = Objects.requireNonNullElse(actorName, "");
            targetName = Objects.requireNonNullElse(targetName, "");
            category = Objects.requireNonNullElse(category, "");
            actionType = Objects.requireNonNullElse(actionType, "");
            reason = Objects.requireNonNullElse(reason, "");
            result = Objects.requireNonNullElse(result, "");
        }
    }
}

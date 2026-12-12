package database.admin;

import database.DaoException;
import org.jdbi.v3.core.Handle;
import tools.DatabaseConnection;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class AdminLogDao {
    private final Supplier<Handle> handleSupplier;

    public AdminLogDao() {
        this(DatabaseConnection::getHandle);
    }

    AdminLogDao(Supplier<Handle> handleSupplier) {
        this.handleSupplier = Objects.requireNonNull(handleSupplier);
    }

    public long insert(AdminLogRow row) {
        try (Handle handle = handleSupplier.get()) {
            return handle.createUpdate("""
                            INSERT INTO forge_admin_log
                                (created_at, actor_character_id, actor_name, actor_gm_level,
                                 action_type, target_character_id, target_name, details)
                            VALUES
                                (:createdAt, :actorId, :actorName, :actorGmLevel,
                                 :actionType, :targetId, :targetName, :details)
                            """)
                    .bind("createdAt", Timestamp.from(row.timestamp()))
                    .bind("actorId", row.actorId())
                    .bind("actorName", row.actorName())
                    .bind("actorGmLevel", row.actorGmLevel())
                    .bind("actionType", row.actionType())
                    .bind("targetId", row.targetId() == 0 ? null : row.targetId())
                    .bind("targetName", row.targetName().isBlank() ? null : row.targetName())
                    .bind("details", row.details())
                    .executeAndReturnGeneratedKeys("id")
                    .mapTo(Long.class)
                    .one();
        } catch (RuntimeException exception) {
            throw new DaoException("Failed to persist ForgeMS admin log entry", exception);
        }
    }

    public List<AdminLogRow> findRecent(int limit) {
        if (limit < 1 || limit > 2_000) {
            throw new IllegalArgumentException("Admin log limit must be between 1 and 2000");
        }
        try (Handle handle = handleSupplier.get()) {
            return handle.createQuery("""
                            SELECT id, created_at, actor_character_id, actor_name, actor_gm_level,
                                   action_type, target_character_id, target_name, details
                            FROM forge_admin_log
                            ORDER BY created_at DESC, id DESC
                            LIMIT :limit
                            """)
                    .bind("limit", limit)
                    .map((rs, context) -> new AdminLogRow(
                            rs.getLong("id"),
                            rs.getTimestamp("created_at").toInstant(),
                            rs.getInt("actor_character_id"),
                            rs.getString("actor_name"),
                            rs.getInt("actor_gm_level"),
                            rs.getString("action_type"),
                            rs.getInt("target_character_id"),
                            Objects.toString(rs.getString("target_name"), ""),
                            rs.getString("details")))
                    .list();
        } catch (RuntimeException exception) {
            throw new DaoException("Failed to load ForgeMS admin log", exception);
        }
    }

    public record AdminLogRow(
            long id,
            Instant timestamp,
            int actorId,
            String actorName,
            int actorGmLevel,
            String actionType,
            int targetId,
            String targetName,
            String details
    ) {
        public AdminLogRow {
            actorName = Objects.requireNonNullElse(actorName, "");
            actionType = Objects.requireNonNullElse(actionType, "");
            targetName = Objects.requireNonNullElse(targetName, "");
            details = Objects.requireNonNullElse(details, "");
        }
    }
}

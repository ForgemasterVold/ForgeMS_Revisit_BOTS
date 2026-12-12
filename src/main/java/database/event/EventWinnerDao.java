package database.event;

import database.DaoException;
import org.jdbi.v3.core.Handle;
import tools.DatabaseConnection;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public final class EventWinnerDao {
    private final Supplier<Handle> handleSupplier;

    public EventWinnerDao() {
        this(DatabaseConnection::getHandle);
    }

    EventWinnerDao(Supplier<Handle> handleSupplier) {
        this.handleSupplier = Objects.requireNonNull(handleSupplier);
    }

    public long insert(EventRow event) {
        try (Handle handle = handleSupplier.get()) {
            return handle.inTransaction(transaction -> {
                long eventId = transaction.createUpdate("""
                                INSERT INTO forge_events
                                    (created_at, hosting_gm_id, hosting_gm_name, event_type)
                                VALUES (:createdAt, :gmId, :gmName, :eventType)
                                """)
                        .bind("createdAt", Timestamp.from(event.timestamp()))
                        .bind("gmId", event.hostingGmId())
                        .bind("gmName", event.hostingGmName())
                        .bind("eventType", event.eventType())
                        .executeAndReturnGeneratedKeys("id")
                        .mapTo(Long.class)
                        .one();
                for (int index = 0; index < event.winners().size(); index++) {
                    String reward = index < event.rewards().size() ? event.rewards().get(index) : "";
                    transaction.createUpdate("""
                                    INSERT INTO forge_event_winners
                                        (event_id, entry_order, winner_name, reward_description)
                                    VALUES (:eventId, :entryOrder, :winnerName, :reward)
                                    """)
                            .bind("eventId", eventId)
                            .bind("entryOrder", index)
                            .bind("winnerName", event.winners().get(index))
                            .bind("reward", reward)
                            .execute();
                }
                return eventId;
            });
        } catch (RuntimeException exception) {
            throw new DaoException("Failed to persist ForgeMS event winner record", exception);
        }
    }

    public List<EventRow> findRecent(int limit) {
        if (limit < 1 || limit > 1_000) {
            throw new IllegalArgumentException("Winner log limit must be between 1 and 1000");
        }
        try (Handle handle = handleSupplier.get()) {
            List<Long> eventIds = handle.createQuery("""
                            SELECT id FROM forge_events
                            ORDER BY created_at DESC, id DESC
                            LIMIT :limit
                            """)
                    .bind("limit", limit)
                    .mapTo(Long.class)
                    .list();
            if (eventIds.isEmpty()) {
                return List.of();
            }
            List<FlatWinnerRow> rows = handle.createQuery("""
                            SELECT e.id, e.created_at, e.hosting_gm_id, e.hosting_gm_name,
                                   e.event_type, w.entry_order, w.winner_name, w.reward_description
                            FROM forge_events e
                            LEFT JOIN forge_event_winners w ON w.event_id = e.id
                            WHERE e.id IN (<eventIds>)
                            ORDER BY e.created_at DESC, e.id DESC, w.entry_order ASC
                            """)
                    .bindList("eventIds", eventIds)
                    .map((rs, context) -> new FlatWinnerRow(
                            rs.getLong("id"), rs.getTimestamp("created_at").toInstant(),
                            rs.getInt("hosting_gm_id"), rs.getString("hosting_gm_name"),
                            rs.getString("event_type"), rs.getString("winner_name"),
                            rs.getString("reward_description")))
                    .list();
            Map<Long, EventAccumulator> grouped = new LinkedHashMap<>();
            for (FlatWinnerRow row : rows) {
                EventAccumulator event = grouped.computeIfAbsent(row.id(), ignored ->
                        new EventAccumulator(row.id(), row.timestamp(), row.gmId(), row.gmName(), row.eventType()));
                if (row.winner() != null) {
                    event.winners.add(row.winner());
                    event.rewards.add(Objects.toString(row.reward(), ""));
                }
            }
            return grouped.values().stream().map(EventAccumulator::toRow).toList();
        } catch (RuntimeException exception) {
            throw new DaoException("Failed to load ForgeMS winner log", exception);
        }
    }

    public record EventRow(long id, Instant timestamp, int hostingGmId, String hostingGmName,
                           String eventType, List<String> winners, List<String> rewards) {
        public EventRow {
            winners = List.copyOf(winners);
            rewards = List.copyOf(rewards);
        }
    }

    private record FlatWinnerRow(long id, Instant timestamp, int gmId, String gmName,
                                 String eventType, String winner, String reward) {}

    private static final class EventAccumulator {
        private final long id; private final Instant timestamp; private final int gmId;
        private final String gmName; private final String eventType;
        private final List<String> winners = new ArrayList<>();
        private final List<String> rewards = new ArrayList<>();
        private EventAccumulator(long id, Instant timestamp, int gmId, String gmName, String eventType) {
            this.id = id; this.timestamp = timestamp; this.gmId = gmId;
            this.gmName = gmName; this.eventType = eventType;
        }
        private EventRow toRow() {
            return new EventRow(id, timestamp, gmId, gmName, eventType, winners, rewards);
        }
    }
}

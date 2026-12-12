package database.exchange;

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

public final class ExchangeLogDao {
    private final Supplier<Handle> handleSupplier;

    public ExchangeLogDao() {
        this(DatabaseConnection::getHandle);
    }

    ExchangeLogDao(Supplier<Handle> handleSupplier) {
        this.handleSupplier = Objects.requireNonNull(handleSupplier);
    }

    public long insert(ExchangeRow exchange) {
        try (Handle handle = handleSupplier.get()) {
            return handle.inTransaction(transaction -> {
                long exchangeId = transaction.createUpdate("""
                                INSERT INTO forge_exchange_log
                                    (created_at, exchange_type, actor_a_id, actor_a_name,
                                     actor_b_id, actor_b_name, actor_a_mesos, actor_b_mesos, summary)
                                VALUES
                                    (:createdAt, :type, :actorAId, :actorAName,
                                     :actorBId, :actorBName, :actorAMesos, :actorBMesos, :summary)
                                """)
                        .bind("createdAt", Timestamp.from(exchange.timestamp()))
                        .bind("type", exchange.type())
                        .bind("actorAId", exchange.actorAId())
                        .bind("actorAName", exchange.actorAName())
                        .bind("actorBId", exchange.actorBId() == 0 ? null : exchange.actorBId())
                        .bind("actorBName", exchange.actorBName().isBlank() ? null : exchange.actorBName())
                        .bind("actorAMesos", exchange.actorAMesos())
                        .bind("actorBMesos", exchange.actorBMesos())
                        .bind("summary", exchange.summary())
                        .executeAndReturnGeneratedKeys("id")
                        .mapTo(Long.class)
                        .one();
                for (ExchangeItemRow item : exchange.items()) {
                    transaction.createUpdate("""
                                    INSERT INTO forge_exchange_items
                                        (exchange_id, direction, item_id, item_name, quantity, item_details)
                                    VALUES
                                        (:exchangeId, :direction, :itemId, :itemName, :quantity, :details)
                                    """)
                            .bind("exchangeId", exchangeId)
                            .bind("direction", item.direction())
                            .bind("itemId", item.itemId())
                            .bind("itemName", item.itemName())
                            .bind("quantity", item.quantity())
                            .bind("details", item.details())
                            .execute();
                }
                return exchangeId;
            });
        } catch (RuntimeException exception) {
            throw new DaoException("Failed to persist ForgeMS exchange log", exception);
        }
    }

    public List<ExchangeRow> findRecent(int limit) {
        if (limit < 1 || limit > 2_000) {
            throw new IllegalArgumentException("Exchange log limit must be between 1 and 2000");
        }
        try (Handle handle = handleSupplier.get()) {
            List<Long> exchangeIds = handle.createQuery("""
                            SELECT id FROM forge_exchange_log
                            ORDER BY created_at DESC, id DESC
                            LIMIT :limit
                            """)
                    .bind("limit", limit)
                    .mapTo(Long.class)
                    .list();
            if (exchangeIds.isEmpty()) {
                return List.of();
            }
            List<FlatRow> rows = handle.createQuery("""
                            SELECT e.id, e.created_at, e.exchange_type, e.actor_a_id, e.actor_a_name,
                                   e.actor_b_id, e.actor_b_name, e.actor_a_mesos, e.actor_b_mesos, e.summary,
                                   i.direction, i.item_id, i.item_name, i.quantity, i.item_details
                            FROM forge_exchange_log e
                            LEFT JOIN forge_exchange_items i ON i.exchange_id = e.id
                            WHERE e.id IN (<exchangeIds>)
                            ORDER BY e.created_at DESC, e.id DESC, i.id ASC
                            """)
                    .bindList("exchangeIds", exchangeIds)
                    .map((rs, context) -> new FlatRow(
                            rs.getLong("id"), rs.getTimestamp("created_at").toInstant(),
                            rs.getString("exchange_type"), rs.getInt("actor_a_id"),
                            rs.getString("actor_a_name"), rs.getInt("actor_b_id"),
                            Objects.toString(rs.getString("actor_b_name"), ""),
                            rs.getLong("actor_a_mesos"), rs.getLong("actor_b_mesos"),
                            rs.getString("summary"), rs.getString("direction"),
                            rs.getObject("item_id") == null ? null : rs.getInt("item_id"),
                            rs.getString("item_name"), rs.getInt("quantity"), rs.getString("item_details")))
                    .list();
            Map<Long, ExchangeAccumulator> grouped = new LinkedHashMap<>();
            for (FlatRow row : rows) {
                ExchangeAccumulator exchange = grouped.computeIfAbsent(row.id(), ignored ->
                        new ExchangeAccumulator(row));
                if (row.itemId() != null) {
                    exchange.items.add(new ExchangeItemRow(
                            row.direction(), row.itemId(), row.itemName(), row.quantity(), row.itemDetails()));
                }
            }
            return grouped.values().stream().map(ExchangeAccumulator::toRow).toList();
        } catch (RuntimeException exception) {
            throw new DaoException("Failed to load ForgeMS exchange log", exception);
        }
    }

    public record ExchangeRow(long id, Instant timestamp, String type,
                              int actorAId, String actorAName, int actorBId, String actorBName,
                              long actorAMesos, long actorBMesos, String summary,
                              List<ExchangeItemRow> items) {
        public ExchangeRow {
            type = Objects.requireNonNullElse(type, "");
            actorAName = Objects.requireNonNullElse(actorAName, "");
            actorBName = Objects.requireNonNullElse(actorBName, "");
            summary = Objects.requireNonNullElse(summary, "");
            items = List.copyOf(items);
        }
    }

    public record ExchangeItemRow(String direction, int itemId, String itemName, int quantity, String details) {
        public ExchangeItemRow {
            direction = Objects.requireNonNullElse(direction, "");
            itemName = Objects.requireNonNullElse(itemName, "");
            details = Objects.requireNonNullElse(details, "");
        }
    }

    private record FlatRow(long id, Instant timestamp, String type,
                           int actorAId, String actorAName, int actorBId, String actorBName,
                           long actorAMesos, long actorBMesos, String summary,
                           String direction, Integer itemId, String itemName, int quantity, String itemDetails) {}

    private static final class ExchangeAccumulator {
        private final FlatRow row;
        private final List<ExchangeItemRow> items = new ArrayList<>();
        private ExchangeAccumulator(FlatRow row) { this.row = row; }
        private ExchangeRow toRow() {
            return new ExchangeRow(row.id(), row.timestamp(), row.type(), row.actorAId(), row.actorAName(),
                    row.actorBId(), row.actorBName(), row.actorAMesos(), row.actorBMesos(), row.summary(), items);
        }
    }
}

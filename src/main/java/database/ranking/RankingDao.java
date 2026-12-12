package database.ranking;

import database.DaoException;
import model.RankingEntry;
import model.RankingType;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.JdbiException;
import tools.DatabaseConnection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class RankingDao {
    private static final String PUBLIC_CHARACTER_FILTER = """
            gm < 2
            AND id > 0
            AND `name` IS NOT NULL
            AND TRIM(`name`) <> ''""";

    private final Supplier<Handle> handleSupplier;

    public RankingDao() {
        this(DatabaseConnection::getHandle);
    }

    RankingDao(Supplier<Handle> handleSupplier) {
        this.handleSupplier = handleSupplier;
    }

    public List<RankingEntry> findTop(RankingType rankingType, int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("Ranking limit must not be negative");
        }
        if (limit == 0) {
            return Collections.emptyList();
        }

        String column = rankingType.databaseColumn();
        String sql = """
                SELECT id, `name`, COALESCE(`%s`, 0) AS ranking_value
                FROM characters
                WHERE %s
                ORDER BY ranking_value DESC, id ASC
                LIMIT :limit
                """.formatted(column, PUBLIC_CHARACTER_FILTER);

        try (Handle handle = handleSupplier.get()) {
            List<CharacterValue> values = handle.createQuery(sql)
                    .bind("limit", limit)
                    .map((rs, ctx) -> new CharacterValue(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getLong("ranking_value")))
                    .list();
            return assignRanks(values);
        } catch (JdbiException e) {
            throw new DaoException("Failed to load %s ranking".formatted(rankingType), e);
        }
    }

    public Optional<RankingEntry> findPlayerRank(RankingType rankingType, int characterId) {
        return findPlayerRank(rankingType, "target.id = :characterId", query -> query.bind("characterId", characterId));
    }

    public Optional<RankingEntry> findPlayerRank(RankingType rankingType, String characterName) {
        return findPlayerRank(rankingType, "target.`name` = :characterName",
                query -> query.bind("characterName", characterName));
    }

    private Optional<RankingEntry> findPlayerRank(RankingType rankingType, String targetFilter,
                                                   QueryBinder queryBinder) {
        String column = rankingType.databaseColumn();
        String targetPublicFilter = qualifyFilter("target");
        String otherPublicFilter = qualifyFilter("other");
        String sql = """
                SELECT target.id,
                       target.`name`,
                       COALESCE(target.`%s`, 0) AS ranking_value,
                       1 + (
                           SELECT COUNT(*)
                           FROM characters other
                           WHERE %s
                             AND (
                                 COALESCE(other.`%s`, 0) > COALESCE(target.`%s`, 0)
                                 OR (
                                     COALESCE(other.`%s`, 0) = COALESCE(target.`%s`, 0)
                                     AND other.id < target.id
                                 )
                             )
                       ) AS ranking_position
                FROM characters target
                WHERE %s
                  AND %s
                ORDER BY target.id ASC
                LIMIT 1
                """.formatted(column, otherPublicFilter, column, column, column, column,
                targetPublicFilter, targetFilter);

        try (Handle handle = handleSupplier.get()) {
            var query = handle.createQuery(sql);
            queryBinder.bind(query);
            return query.map((rs, ctx) -> new RankingEntry(
                            Math.toIntExact(rs.getLong("ranking_position")),
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getLong("ranking_value")))
                    .findOne();
        } catch (JdbiException e) {
            throw new DaoException("Failed to find player in %s ranking".formatted(rankingType), e);
        }
    }

    private static String qualifyFilter(String tableAlias) {
        return """
                %1$s.gm < 2
                AND %1$s.id > 0
                AND %1$s.`name` IS NOT NULL
                AND TRIM(%1$s.`name`) <> ''""".formatted(tableAlias);
    }

    private static List<RankingEntry> assignRanks(List<CharacterValue> values) {
        List<RankingEntry> rankings = new ArrayList<>(values.size());
        for (int i = 0; i < values.size(); i++) {
            CharacterValue value = values.get(i);
            rankings.add(new RankingEntry(i + 1, value.characterId(), value.characterName(), value.value()));
        }
        return List.copyOf(rankings);
    }

    @FunctionalInterface
    private interface QueryBinder {
        void bind(org.jdbi.v3.core.statement.Query query);
    }

    private record CharacterValue(int characterId, String characterName, long value) {
    }
}

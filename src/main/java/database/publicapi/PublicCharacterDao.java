package database.publicapi;

import database.DaoException;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.JdbiException;
import tools.DatabaseConnection;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Read-only, player-safe character lookup used only through the public data service. */
public final class PublicCharacterDao {
    private final Supplier<Handle> handleSupplier;

    public PublicCharacterDao() {
        this(DatabaseConnection::getHandle);
    }

    PublicCharacterDao(Supplier<Handle> handleSupplier) {
        this.handleSupplier = handleSupplier;
    }

    public Optional<CharacterData> findPublicByName(String characterName) {
        String sql = """
                SELECT id, `name`, level, job, reborns, gender, skincolor, face, hair
                FROM characters
                WHERE gm < 2
                  AND LOWER(`name`) = LOWER(:characterName)
                ORDER BY id ASC
                LIMIT 1
                """;

        try (Handle handle = handleSupplier.get()) {
            Optional<CharacterData> character = handle.createQuery(sql)
                    .bind("characterName", characterName)
                    .map((rs, context) -> new CharacterData(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getInt("level"),
                            rs.getInt("job"),
                            rs.getLong("reborns"),
                            rs.getInt("gender"),
                            rs.getInt("skincolor"),
                            rs.getInt("face"),
                            rs.getInt("hair"),
                            List.of()))
                    .findOne();
            if (character.isEmpty()) {
                return Optional.empty();
            }

            CharacterData value = character.orElseThrow();
            List<Integer> equippedItems = handle.createQuery("""
                            SELECT itemid
                            FROM inventoryitems
                            WHERE characterid = :characterId
                              AND inventorytype = -1
                              AND position < 0
                            ORDER BY position ASC, inventoryitemid ASC
                            """)
                    .bind("characterId", value.characterId())
                    .mapTo(Integer.class)
                    .list();
            return Optional.of(value.withEquippedItems(equippedItems));
        } catch (JdbiException exception) {
            throw new DaoException("Failed to load public character profile", exception);
        }
    }

    public List<CharacterSummaryData> browsePublicByInitial(String group, int limit) {
        boolean other = group.equals("OTHER");
        String initialPredicate = other
                ? "(UPPER(SUBSTRING(`name`, 1, 1)) < 'A' OR UPPER(SUBSTRING(`name`, 1, 1)) > 'Z')"
                : "UPPER(SUBSTRING(`name`, 1, 1)) = :initial";
        String sql = """
                SELECT `name`, level, job, reborns
                FROM characters
                WHERE gm < 2
                  AND %s
                ORDER BY UPPER(`name`) ASC, `name` ASC, id ASC
                LIMIT :limit
                """.formatted(initialPredicate);

        try (Handle handle = handleSupplier.get()) {
            var query = handle.createQuery(sql).bind("limit", limit);
            if (!other) {
                query.bind("initial", group);
            }
            return query
                    .map((rs, context) -> new CharacterSummaryData(
                            rs.getString("name"),
                            rs.getInt("level"),
                            rs.getInt("job"),
                            rs.getLong("reborns")))
                    .list();
        } catch (JdbiException exception) {
            throw new DaoException("Failed to browse public characters", exception);
        }
    }

    public record CharacterData(
            int characterId,
            String characterName,
            int level,
            int jobId,
            long rebirths,
            int gender,
            int skin,
            int face,
            int hair,
            List<Integer> equippedItemIds
    ) {
        public CharacterData {
            equippedItemIds = List.copyOf(equippedItemIds);
        }

        CharacterData withEquippedItems(List<Integer> itemIds) {
            return new CharacterData(characterId, characterName, level, jobId, rebirths,
                    gender, skin, face, hair, itemIds);
        }
    }

    public record CharacterSummaryData(
            String characterName,
            int level,
            int jobId,
            long rebirths
    ) {
    }
}

package database.goldleaf;

import database.DaoException;
import org.jdbi.v3.core.Handle;
import tools.DatabaseConnection;

import java.util.function.Supplier;

public class GoldLeafProgressDao {
    private final Supplier<Handle> handleSupplier;

    public GoldLeafProgressDao() {
        this(DatabaseConnection::getHandle);
    }

    GoldLeafProgressDao(Supplier<Handle> handleSupplier) {
        this.handleSupplier = handleSupplier;
    }

    public long incrementLifetimeEarned(int characterId, long leavesGenerated) {
        if (characterId < 1) {
            throw new IllegalArgumentException("Character id must be positive");
        }
        if (leavesGenerated < 1) {
            throw new IllegalArgumentException("Generated Gold Leaf amount must be positive");
        }

        try (Handle handle = handleSupplier.get()) {
            return handle.inTransaction(transaction -> {
                int updatedRows = transaction.createUpdate("""
                                UPDATE characters
                                SET lifetimeGoldLeavesEarned = lifetimeGoldLeavesEarned + :leavesGenerated
                                WHERE id = :characterId
                                """)
                        .bind("leavesGenerated", leavesGenerated)
                        .bind("characterId", characterId)
                        .execute();
                if (updatedRows != 1) {
                    throw new IllegalStateException("Character not found: " + characterId);
                }

                return transaction.createQuery("""
                                SELECT lifetimeGoldLeavesEarned
                                FROM characters
                                WHERE id = :characterId
                                """)
                        .bind("characterId", characterId)
                        .mapTo(Long.class)
                        .one();
            });
        } catch (RuntimeException e) {
            if (e instanceof DaoException daoException) {
                throw daoException;
            }
            throw new DaoException("Failed to record generated Gold Leaves for character %d".formatted(characterId), e);
        }
    }
}

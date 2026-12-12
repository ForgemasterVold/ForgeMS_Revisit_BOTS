package database.rebirth;

import database.DaoException;
import org.jdbi.v3.core.Handle;
import tools.DatabaseConnection;

import java.util.function.Supplier;

public class RebirthProgressDao {
    private final Supplier<Handle> handleSupplier;

    public RebirthProgressDao() {
        this(DatabaseConnection::getHandle);
    }

    RebirthProgressDao(Supplier<Handle> handleSupplier) {
        this.handleSupplier = handleSupplier;
    }

    public long incrementAndGet(int characterId) {
        if (characterId < 1) {
            throw new IllegalArgumentException("Character id must be positive");
        }

        try (Handle handle = handleSupplier.get()) {
            return handle.inTransaction(transaction -> {
                int updatedRows = transaction.createUpdate("""
                                UPDATE characters
                                SET reborns = reborns + 1
                                WHERE id = :characterId
                                """)
                        .bind("characterId", characterId)
                        .execute();
                if (updatedRows != 1) {
                    throw new IllegalStateException("Character not found: " + characterId);
                }

                return transaction.createQuery("""
                                SELECT reborns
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
            throw new DaoException("Failed to increment rebirth count for character %d".formatted(characterId), e);
        }
    }
}

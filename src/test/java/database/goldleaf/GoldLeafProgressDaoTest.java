package database.goldleaf;

import database.DaoException;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GoldLeafProgressDaoTest {
    private Jdbi jdbi;
    private GoldLeafProgressDao progressDao;

    @BeforeEach
    void setUp() {
        String databaseName = "gold_leaf_" + UUID.randomUUID().toString().replace('-', '_');
        jdbi = Jdbi.create("jdbc:h2:mem:%s;MODE=MySQL;DB_CLOSE_DELAY=-1".formatted(databaseName));
        try (Handle handle = jdbi.open()) {
            handle.execute("""
                    CREATE TABLE characters (
                        id INT PRIMARY KEY,
                        lifetimeGoldLeavesEarned BIGINT NOT NULL DEFAULT 0
                    )
                    """);
            handle.execute("INSERT INTO characters (id) VALUES (1)");
        }
        progressDao = new GoldLeafProgressDao(jdbi::open);
    }

    @Test
    void incrementsByActualGeneratedAmountAndReturnsLifetimeTotal() {
        assertEquals(5L, progressDao.incrementLifetimeEarned(1, 5));
        assertEquals(25L, progressDao.incrementLifetimeEarned(1, 20));
        assertEquals(25L, loadLifetimeTotal());
    }

    @Test
    void supportsValuesLargerThanIntegerMaxValue() {
        long generated = 5_000_000_000L;

        assertEquals(generated, progressDao.incrementLifetimeEarned(1, generated));
        assertEquals(generated, loadLifetimeTotal());
    }

    @Test
    void rejectsFailedOrEmptyExchangeAmounts() {
        assertThrows(IllegalArgumentException.class, () -> progressDao.incrementLifetimeEarned(1, 0));
        assertThrows(IllegalArgumentException.class, () -> progressDao.incrementLifetimeEarned(1, -1));
        assertEquals(0L, loadLifetimeTotal());
    }

    @Test
    void rejectsMissingCharacterWithoutCreatingProgress() {
        assertThrows(DaoException.class, () -> progressDao.incrementLifetimeEarned(999, 5));
        assertEquals(0L, loadLifetimeTotal());
    }

    @Test
    void closesDatabaseHandleAfterTransaction() {
        progressDao.incrementLifetimeEarned(1, 1);

        int openSessions = jdbi.withHandle(handle -> handle.createQuery("""
                        SELECT COUNT(*)
                        FROM INFORMATION_SCHEMA.SESSIONS
                        """)
                .mapTo(Integer.class)
                .one());
        assertEquals(1, openSessions);
    }

    private long loadLifetimeTotal() {
        return jdbi.withHandle(handle -> handle.createQuery("""
                        SELECT lifetimeGoldLeavesEarned
                        FROM characters
                        WHERE id = 1
                        """)
                .mapTo(Long.class)
                .one());
    }
}

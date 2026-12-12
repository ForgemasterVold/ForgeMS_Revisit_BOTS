package database.rebirth;

import database.DaoException;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RebirthProgressDaoTest {
    private Jdbi jdbi;
    private RebirthProgressDao progressDao;

    @BeforeEach
    void setUp() {
        String databaseName = "rebirth_" + UUID.randomUUID().toString().replace('-', '_');
        jdbi = Jdbi.create("jdbc:h2:mem:%s;MODE=MySQL;DB_CLOSE_DELAY=-1".formatted(databaseName));
        try (Handle handle = jdbi.open()) {
            handle.execute("""
                    CREATE TABLE characters (
                        id INT PRIMARY KEY,
                        reborns BIGINT NOT NULL DEFAULT 0
                    )
                    """);
            handle.execute("INSERT INTO characters (id) VALUES (1)");
        }
        progressDao = new RebirthProgressDao(jdbi::open);
    }

    @Test
    void incrementsExactlyOnceAndReturnsPersistentTotal() {
        assertEquals(1L, progressDao.incrementAndGet(1));
        assertEquals(2L, progressDao.incrementAndGet(1));
        assertEquals(2L, loadRebirthCount());
    }

    @Test
    void supportsValuesLargerThanIntegerMaxValue() {
        jdbi.useHandle(handle -> handle.execute(
                "UPDATE characters SET reborns = ? WHERE id = 1", 5_000_000_000L));

        assertEquals(5_000_000_001L, progressDao.incrementAndGet(1));
        assertEquals(5_000_000_001L, loadRebirthCount());
    }

    @Test
    void rejectsInvalidOrMissingCharacters() {
        assertThrows(IllegalArgumentException.class, () -> progressDao.incrementAndGet(0));
        assertThrows(DaoException.class, () -> progressDao.incrementAndGet(999));
        assertEquals(0L, loadRebirthCount());
    }

    @Test
    void closesDatabaseHandleAfterTransaction() {
        progressDao.incrementAndGet(1);

        int openSessions = jdbi.withHandle(handle -> handle.createQuery("""
                        SELECT COUNT(*)
                        FROM INFORMATION_SCHEMA.SESSIONS
                        """)
                .mapTo(Integer.class)
                .one());
        assertEquals(1, openSessions);
    }

    private long loadRebirthCount() {
        return jdbi.withHandle(handle -> handle.createQuery("""
                        SELECT reborns
                        FROM characters
                        WHERE id = 1
                        """)
                .mapTo(Long.class)
                .one());
    }
}

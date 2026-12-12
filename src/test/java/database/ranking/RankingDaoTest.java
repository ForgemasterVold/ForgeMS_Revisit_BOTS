package database.ranking;

import model.RankingEntry;
import model.RankingType;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankingDaoTest {
    private Jdbi jdbi;
    private RankingDao rankingDao;

    @BeforeEach
    void setUp() {
        String databaseName = "ranking_" + UUID.randomUUID().toString().replace('-', '_');
        jdbi = Jdbi.create("jdbc:h2:mem:%s;MODE=MySQL;DB_CLOSE_DELAY=-1".formatted(databaseName));
        try (Handle handle = jdbi.open()) {
            handle.execute("""
                    CREATE TABLE characters (
                        id INT PRIMARY KEY,
                        `name` VARCHAR(13),
                        gm TINYINT NOT NULL,
                        level BIGINT,
                        reborns BIGINT,
                        meso BIGINT,
                        fame BIGINT,
                        lifetimeGoldLeavesEarned BIGINT
                    )
                    """);
        }
        rankingDao = new RankingDao(jdbi::open);
    }

    @Test
    void sortsDescendingAssignsRanksAndAppliesLimit() {
        seedCharacters();

        List<RankingEntry> rankings = rankingDao.findTop(RankingType.LEVEL, 2);

        assertEquals(List.of(
                new RankingEntry(1, 1, "Alpha", 200),
                new RankingEntry(2, 2, "Beta", 150)
        ), rankings);
    }

    @Test
    void excludesGmAndInvalidCharacterRows() {
        seedCharacters();

        List<RankingEntry> rankings = rankingDao.findTop(RankingType.LEVEL, 25);

        assertEquals(List.of("Alpha", "Beta", "Tie", "Guide", "NullStat"),
                rankings.stream().map(RankingEntry::characterName).toList());
    }

    @Test
    void readsBigIntWithoutOverflowAndCoalescesNullToZero() {
        seedCharacters();

        List<RankingEntry> rankings = rankingDao.findTop(RankingType.LIFETIME_GOLD_LEAVES_EARNED, 25);

        assertEquals(5_000_000_000L, rankings.getFirst().value());
        RankingEntry nullValue = rankings.stream()
                .filter(entry -> entry.characterName().equals("NullStat"))
                .findFirst()
                .orElseThrow();
        assertEquals(0L, nullValue.value());
    }

    @Test
    void ranksPersistentRebirthCountsHighestToLowest() {
        seedCharacters();

        List<RankingEntry> rankings = rankingDao.findTop(RankingType.REBIRTHS, 3);

        assertEquals(List.of(
                new RankingEntry(1, 2, "Beta", 20),
                new RankingEntry(2, 1, "Alpha", 10),
                new RankingEntry(3, 6, "Tie", 5)
        ), rankings);
    }

    @Test
    void playerRankMatchesTopOrderingIncludingTies() {
        seedCharacters();

        Optional<RankingEntry> beta = rankingDao.findPlayerRank(RankingType.FAME, 2);
        Optional<RankingEntry> tie = rankingDao.findPlayerRank(RankingType.FAME, "Tie");

        assertEquals(new RankingEntry(1, 2, "Beta", 40), beta.orElseThrow());
        assertEquals(new RankingEntry(2, 6, "Tie", 40), tie.orElseThrow());
    }

    @Test
    void returnsEmptyResultsCleanly() {
        assertTrue(rankingDao.findTop(RankingType.MESOS, 10).isEmpty());
        assertTrue(rankingDao.findPlayerRank(RankingType.MESOS, 999).isEmpty());
        assertTrue(rankingDao.findPlayerRank(RankingType.MESOS, "Missing").isEmpty());
    }

    @Test
    void zeroLimitReturnsEmptyAndNegativeLimitIsRejected() {
        seedCharacters();

        assertTrue(rankingDao.findTop(RankingType.LEVEL, 0).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> rankingDao.findTop(RankingType.LEVEL, -1));
    }

    @Test
    void closesDatabaseHandleAfterQuery() {
        seedCharacters();

        rankingDao.findTop(RankingType.LEVEL, 5);

        int openSessions = jdbi.withHandle(handle -> handle.createQuery("""
                        SELECT COUNT(*)
                        FROM INFORMATION_SCHEMA.SESSIONS
                        """)
                .mapTo(Integer.class)
                .one());
        assertEquals(1, openSessions);
    }

    private void seedCharacters() {
        insertCharacter(1, "Alpha", 0, 200, 10, 1_000, 30, 3_000_000_000L);
        insertCharacter(2, "Beta", 0, 150, 20, 2_000, 40, 5_000_000_000L);
        insertCharacter(3, "Admin", 6, 250, 99, 9_999, 99, 9_000_000_000L);
        insertCharacter(4, "", 0, 240, 50, 8_000, 80, 8_000_000_000L);
        insertCharacter(5, "NullStat", 0, 1, 0, 0, 0, null);
        insertCharacter(6, "Tie", 0, 100, 5, 500, 40, 100L);
        insertCharacter(7, "Guide", 1, 50, 1, 100, 1, 50L);
    }

    private void insertCharacter(int id, String name, int gm, long level, long reborns, long meso, long fame,
                                 Long lifetimeGoldLeavesEarned) {
        try (Handle handle = jdbi.open()) {
            handle.createUpdate("""
                            INSERT INTO characters
                                (id, `name`, gm, level, reborns, meso, fame, lifetimeGoldLeavesEarned)
                            VALUES
                                (:id, :name, :gm, :level, :reborns, :meso, :fame, :lifetimeGoldLeavesEarned)
                            """)
                    .bind("id", id)
                    .bind("name", name)
                    .bind("gm", gm)
                    .bind("level", level)
                    .bind("reborns", reborns)
                    .bind("meso", meso)
                    .bind("fame", fame)
                    .bind("lifetimeGoldLeavesEarned", lifetimeGoldLeavesEarned)
                    .execute();
        }
    }
}

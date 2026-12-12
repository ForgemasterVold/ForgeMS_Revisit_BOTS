package database.nx;

import database.nx.NxRewardDao.ClaimLedgerResult;
import database.nx.NxRewardDao.LevelLedgerResult;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NxRewardDaoTest {
    private static final int CLAIM_AMOUNT = 1_337;
    private static final int CLAIM_LIMIT = 5;
    private static final Duration WINDOW = Duration.ofHours(2);
    private static final Instant START = Instant.parse("2026-08-22T18:00:00Z");

    private Jdbi jdbi;
    private NxRewardDao rewardDao;

    @BeforeEach
    void setUp() {
        String databaseName = "nx_rewards_" + UUID.randomUUID().toString().replace('-', '_');
        jdbi = Jdbi.create("jdbc:h2:mem:%s;MODE=MySQL;DB_CLOSE_DELAY=-1".formatted(databaseName));
        jdbi.useHandle(handle -> {
            handle.execute("CREATE TABLE accounts (id INT PRIMARY KEY, nxCredit INT)");
            handle.execute("CREATE TABLE characters (id INT PRIMARY KEY, accountid INT NOT NULL)");
            handle.execute("""
                    CREATE TABLE forge_nx_claims (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        account_id INT NOT NULL,
                        character_id INT NOT NULL,
                        amount INT NOT NULL,
                        claimed_at TIMESTAMP(3) NOT NULL
                    )
                    """);
            handle.execute("""
                    CREATE TABLE forge_nx_level_rewards (
                        character_id INT NOT NULL,
                        rebirth_count BIGINT NOT NULL,
                        level INT NOT NULL,
                        account_id INT NOT NULL,
                        amount INT NOT NULL,
                        awarded_at TIMESTAMP(3) NOT NULL,
                        PRIMARY KEY (character_id, rebirth_count, level)
                    )
                    """);
            handle.execute("INSERT INTO accounts (id, nxCredit) VALUES (1, 0), (2, 0)");
            handle.execute("INSERT INTO characters (id, accountid) VALUES (10, 1), (11, 1), (20, 2)");
        });
        rewardDao = new NxRewardDao(jdbi::open);
    }

    @Test
    void enforcesFiveClaimsAcrossCharactersInOneRollingAccountWindow() {
        int balance = 0;
        for (int claim = 0; claim < CLAIM_LIMIT; claim++) {
            int characterId = claim % 2 == 0 ? 10 : 11;
            Instant now = START.plusSeconds(claim * 10L);
            ClaimLedgerResult result = claim(1, characterId, balance, now);
            assertEquals(ClaimLedgerResult.Status.AWARDED, result.status());
            assertEquals(claim + 1, result.claimsInWindow());
            balance = result.newBalance();
        }

        ClaimLedgerResult denied = claim(1, 11, balance, START.plusSeconds(60));
        assertEquals(ClaimLedgerResult.Status.RATE_LIMITED, denied.status());
        assertEquals(5, denied.claimsInWindow());
        assertEquals(CLAIM_AMOUNT * 5, loadBalance(1));
        assertEquals(5, claimRows(1));
    }

    @Test
    void oldestClaimExpiresAtTwoHoursAndAnotherAccountIsIndependent() {
        int balance = 0;
        for (int claim = 0; claim < CLAIM_LIMIT; claim++) {
            ClaimLedgerResult result = claim(1, 10, balance, START.plusSeconds(claim));
            balance = result.newBalance();
        }

        Instant exactlyTwoHoursLater = START.plus(WINDOW);
        ClaimLedgerResult reopened = claim(1, 10, balance, exactlyTwoHoursLater);
        assertEquals(ClaimLedgerResult.Status.AWARDED, reopened.status());
        assertEquals(5, reopened.claimsInWindow());

        ClaimLedgerResult otherAccount = claim(2, 20, 0, START.plusSeconds(30));
        assertEquals(ClaimLedgerResult.Status.AWARDED, otherAccount.status());
        assertEquals(1, otherAccount.claimsInWindow());
    }

    @Test
    void persistsEachLevelMilestoneOncePerCharacterAndRebirthCycle() {
        LevelLedgerResult first = rewardDao.awardLevelMilestone(1, 10, 0, 0, 20, 999, START);
        assertEquals(LevelLedgerResult.Status.AWARDED, first.status());
        assertEquals(999, first.newBalance());

        LevelLedgerResult duplicate = rewardDao.awardLevelMilestone(1, 10, 999, 0, 20, 999, START.plusSeconds(1));
        assertEquals(LevelLedgerResult.Status.ALREADY_AWARDED, duplicate.status());

        LevelLedgerResult nextLevel = rewardDao.awardLevelMilestone(1, 10, 999, 0, 40, 999, START.plusSeconds(2));
        assertEquals(LevelLedgerResult.Status.AWARDED, nextLevel.status());
        LevelLedgerResult nextRebirth = rewardDao.awardLevelMilestone(1, 10, 1_998, 1, 20, 999, START.plusSeconds(3));
        assertEquals(LevelLedgerResult.Status.AWARDED, nextRebirth.status());
        assertEquals(2_997, loadBalance(1));
        assertEquals(3, levelRewardRows(10));
    }

    @Test
    void rejectsCharacterFromAnotherAccountWithoutChangingBalanceOrLedger() {
        assertThrows(RuntimeException.class,
                () -> rewardDao.claim(1, 20, 0, CLAIM_AMOUNT, CLAIM_LIMIT, START, START.minus(WINDOW)));
        assertEquals(0, loadBalance(1));
        assertEquals(0, claimRows(1));
    }

    @Test
    void balanceLimitDoesNotConsumeClaimOrMilestone() {
        int nearLimit = Integer.MAX_VALUE - 500;
        ClaimLedgerResult claim = rewardDao.claim(
                1, 10, nearLimit, CLAIM_AMOUNT, CLAIM_LIMIT, START, START.minus(WINDOW));
        assertEquals(ClaimLedgerResult.Status.BALANCE_LIMIT, claim.status());
        assertEquals(0, claimRows(1));

        LevelLedgerResult level = rewardDao.awardLevelMilestone(
                1, 10, nearLimit, 0, 20, 999, START);
        assertEquals(LevelLedgerResult.Status.BALANCE_LIMIT, level.status());
        assertEquals(0, levelRewardRows(10));
    }

    private ClaimLedgerResult claim(int accountId, int characterId, int balance, Instant now) {
        return rewardDao.claim(
                accountId,
                characterId,
                balance,
                CLAIM_AMOUNT,
                CLAIM_LIMIT,
                now,
                now.minus(WINDOW));
    }

    private int loadBalance(int accountId) {
        return jdbi.withHandle(handle -> handle.createQuery("SELECT nxCredit FROM accounts WHERE id = ?")
                .bind(0, accountId)
                .mapTo(Integer.class)
                .one());
    }

    private int claimRows(int accountId) {
        return count("SELECT COUNT(*) FROM forge_nx_claims WHERE account_id = ?", accountId);
    }

    private int levelRewardRows(int characterId) {
        return count("SELECT COUNT(*) FROM forge_nx_level_rewards WHERE character_id = ?", characterId);
    }

    private int count(String sql, int id) {
        return jdbi.withHandle(handle -> handle.createQuery(sql)
                .bind(0, id)
                .mapTo(Integer.class)
                .one());
    }
}

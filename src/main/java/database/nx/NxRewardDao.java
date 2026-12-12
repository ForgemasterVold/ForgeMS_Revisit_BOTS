package database.nx;

import database.DaoException;
import org.jdbi.v3.core.Handle;
import tools.DatabaseConnection;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Objects;
import java.util.function.Supplier;

/** Transactional account-wide ledger for ForgeMS NX claims and level rewards. */
public class NxRewardDao {
    private final Supplier<Handle> handleSupplier;

    public NxRewardDao() {
        this(DatabaseConnection::getHandle);
    }

    NxRewardDao(Supplier<Handle> handleSupplier) {
        this.handleSupplier = Objects.requireNonNull(handleSupplier);
    }

    public ClaimLedgerResult claim(
            int accountId,
            int characterId,
            int currentBalance,
            int amount,
            int limit,
            Instant claimedAt,
            Instant cutoff
    ) {
        validate(accountId, characterId, amount);
        validateBalance(currentBalance);
        if (limit < 1) {
            throw new IllegalArgumentException("NX claim limit must be positive");
        }
        Objects.requireNonNull(claimedAt);
        Objects.requireNonNull(cutoff);

        try (Handle handle = handleSupplier.get()) {
            return handle.inTransaction(transaction -> {
                lockAccount(transaction, accountId);
                requireCharacterOwnership(transaction, accountId, characterId);

                ClaimWindow window = transaction.createQuery("""
                                SELECT COUNT(*) AS claim_count, MIN(claimed_at) AS oldest_claim
                                FROM forge_nx_claims
                                WHERE account_id = :accountId AND claimed_at > :cutoff
                                """)
                        .bind("accountId", accountId)
                        .bind("cutoff", Timestamp.from(cutoff))
                        .map((row, context) -> {
                            Timestamp oldest = row.getTimestamp("oldest_claim");
                            return new ClaimWindow(
                                    row.getInt("claim_count"),
                                    oldest == null ? null : oldest.toInstant());
                        })
                        .one();

                if (window.count() >= limit) {
                    return ClaimLedgerResult.rateLimited(
                            window.count(), window.oldestClaimAt(), currentBalance);
                }
                if (currentBalance > Integer.MAX_VALUE - amount) {
                    return ClaimLedgerResult.balanceLimit(
                            window.count(), window.oldestClaimAt(), currentBalance);
                }

                transaction.createUpdate("""
                                INSERT INTO forge_nx_claims
                                    (account_id, character_id, amount, claimed_at)
                                VALUES (:accountId, :characterId, :amount, :claimedAt)
                                """)
                        .bind("accountId", accountId)
                        .bind("characterId", characterId)
                        .bind("amount", amount)
                        .bind("claimedAt", Timestamp.from(claimedAt))
                        .execute();
                int newBalance = updateBalance(transaction, accountId, currentBalance, amount);
                Instant oldest = window.oldestClaimAt() == null ? claimedAt : window.oldestClaimAt();
                return ClaimLedgerResult.awarded(window.count() + 1, oldest, newBalance);
            });
        } catch (RuntimeException exception) {
            if (exception instanceof DaoException daoException) {
                throw daoException;
            }
            throw new DaoException("Failed to process NX claim for account " + accountId, exception);
        }
    }

    public LevelLedgerResult awardLevelMilestone(
            int accountId,
            int characterId,
            int currentBalance,
            long rebirthCount,
            int level,
            int amount,
            Instant awardedAt
    ) {
        validate(accountId, characterId, amount);
        validateBalance(currentBalance);
        if (rebirthCount < 0 || level < 1) {
            throw new IllegalArgumentException("NX level reward progress is invalid");
        }
        Objects.requireNonNull(awardedAt);

        try (Handle handle = handleSupplier.get()) {
            return handle.inTransaction(transaction -> {
                lockAccount(transaction, accountId);
                requireCharacterOwnership(transaction, accountId, characterId);
                int existing = transaction.createQuery("""
                                SELECT COUNT(*)
                                FROM forge_nx_level_rewards
                                WHERE character_id = :characterId
                                  AND rebirth_count = :rebirthCount
                                  AND level = :level
                                """)
                        .bind("characterId", characterId)
                        .bind("rebirthCount", rebirthCount)
                        .bind("level", level)
                        .mapTo(Integer.class)
                        .one();
                if (existing > 0) {
                    return LevelLedgerResult.alreadyAwarded(currentBalance);
                }
                if (currentBalance > Integer.MAX_VALUE - amount) {
                    return LevelLedgerResult.balanceLimit(currentBalance);
                }

                transaction.createUpdate("""
                                INSERT INTO forge_nx_level_rewards
                                    (character_id, rebirth_count, level, account_id, amount, awarded_at)
                                VALUES
                                    (:characterId, :rebirthCount, :level, :accountId, :amount, :awardedAt)
                                """)
                        .bind("characterId", characterId)
                        .bind("rebirthCount", rebirthCount)
                        .bind("level", level)
                        .bind("accountId", accountId)
                        .bind("amount", amount)
                        .bind("awardedAt", Timestamp.from(awardedAt))
                        .execute();
                return LevelLedgerResult.awarded(updateBalance(transaction, accountId, currentBalance, amount));
            });
        } catch (RuntimeException exception) {
            if (exception instanceof DaoException daoException) {
                throw daoException;
            }
            throw new DaoException("Failed to process NX level reward for character " + characterId, exception);
        }
    }

    private static void lockAccount(Handle transaction, int accountId) {
        transaction.createQuery("""
                        SELECT id
                        FROM accounts
                        WHERE id = :accountId
                        FOR UPDATE
                        """)
                .bind("accountId", accountId)
                .mapTo(Integer.class)
                .findOne()
                .orElseThrow(() -> new IllegalStateException("Account not found: " + accountId));
    }

    private static void requireCharacterOwnership(Handle transaction, int accountId, int characterId) {
        int matchingCharacters = transaction.createQuery("""
                        SELECT COUNT(*)
                        FROM characters
                        WHERE id = :characterId AND accountid = :accountId
                        """)
                .bind("characterId", characterId)
                .bind("accountId", accountId)
                .mapTo(Integer.class)
                .one();
        if (matchingCharacters != 1) {
            throw new IllegalStateException("Character does not belong to the NX account");
        }
    }

    private static int updateBalance(Handle transaction, int accountId, int currentBalance, int amount) {
        int newBalance = currentBalance + amount;
        int updated = transaction.createUpdate("""
                        UPDATE accounts
                        SET nxCredit = :newBalance
                        WHERE id = :accountId
                        """)
                .bind("newBalance", newBalance)
                .bind("accountId", accountId)
                .execute();
        if (updated != 1) {
            throw new IllegalStateException("NX account balance update failed");
        }
        return newBalance;
    }

    private static void validate(int accountId, int characterId, int amount) {
        if (accountId < 1 || characterId < 1 || amount < 1) {
            throw new IllegalArgumentException("NX reward identifiers and amount must be positive");
        }
    }

    private static void validateBalance(int currentBalance) {
        if (currentBalance < 0) {
            throw new IllegalArgumentException("NX balance cannot be negative");
        }
    }

    private record ClaimWindow(int count, Instant oldestClaimAt) {
    }

    public record ClaimLedgerResult(
            Status status,
            int claimsInWindow,
            Instant oldestClaimAt,
            int newBalance
    ) {
        public enum Status {
            AWARDED,
            RATE_LIMITED,
            BALANCE_LIMIT
        }

        static ClaimLedgerResult awarded(int count, Instant oldest, int balance) {
            return new ClaimLedgerResult(Status.AWARDED, count, oldest, balance);
        }

        static ClaimLedgerResult rateLimited(int count, Instant oldest, int balance) {
            return new ClaimLedgerResult(Status.RATE_LIMITED, count, oldest, balance);
        }

        static ClaimLedgerResult balanceLimit(int count, Instant oldest, int balance) {
            return new ClaimLedgerResult(Status.BALANCE_LIMIT, count, oldest, balance);
        }
    }

    public record LevelLedgerResult(Status status, int newBalance) {
        public enum Status {
            AWARDED,
            ALREADY_AWARDED,
            BALANCE_LIMIT
        }

        static LevelLedgerResult awarded(int balance) {
            return new LevelLedgerResult(Status.AWARDED, balance);
        }

        static LevelLedgerResult alreadyAwarded(int balance) {
            return new LevelLedgerResult(Status.ALREADY_AWARDED, balance);
        }

        static LevelLedgerResult balanceLimit(int balance) {
            return new LevelLedgerResult(Status.BALANCE_LIMIT, balance);
        }
    }
}

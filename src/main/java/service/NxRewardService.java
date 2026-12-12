package service;

import client.Character;
import client.command.commands.ForgeEconomyConstants;
import database.nx.NxRewardDao;
import database.nx.NxRewardDao.ClaimLedgerResult;
import database.nx.NxRewardDao.LevelLedgerResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.CashShop;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Authoritative ForgeMS NX claim and level-milestone reward service. */
public final class NxRewardService {
    private static final Logger log = LoggerFactory.getLogger(NxRewardService.class);
    private static final NxRewardService INSTANCE = new NxRewardService(new NxRewardDao(), Clock.systemUTC());

    private final NxRewardDao rewardDao;
    private final Clock clock;

    public NxRewardService() {
        this(new NxRewardDao(), Clock.systemUTC());
    }

    NxRewardService(NxRewardDao rewardDao, Clock clock) {
        this.rewardDao = Objects.requireNonNull(rewardDao);
        this.clock = Objects.requireNonNull(clock);
    }

    public static NxRewardService getInstance() {
        return INSTANCE;
    }

    public ClaimResult claim(Character character) {
        Objects.requireNonNull(character);
        CashShop cashShop = character.getCashShop();
        synchronized (cashShop) {
            Instant now = clock.instant();
            int currentBalance = cashShop.getCash(CashShop.NX_CREDIT);
            try {
                ClaimLedgerResult result = rewardDao.claim(
                        character.getAccountID(),
                        character.getId(),
                        currentBalance,
                        ForgeEconomyConstants.NX_CLAIM_AMOUNT,
                        ForgeEconomyConstants.NX_CLAIM_LIMIT,
                        now,
                        now.minus(ForgeEconomyConstants.NX_CLAIM_WINDOW));
                Duration wait = waitUntilOldestExpires(result.oldestClaimAt(), now);
                return switch (result.status()) {
                    case AWARDED -> {
                        synchronizeBalance(cashShop, result.newBalance());
                        yield new ClaimResult(
                                ClaimStatus.AWARDED,
                                result.claimsInWindow(),
                                ForgeEconomyConstants.NX_CLAIM_LIMIT - result.claimsInWindow(),
                                wait,
                                result.newBalance());
                    }
                    case RATE_LIMITED -> new ClaimResult(
                            ClaimStatus.RATE_LIMITED,
                            result.claimsInWindow(),
                            0,
                            wait,
                            result.newBalance());
                    case BALANCE_LIMIT -> new ClaimResult(
                            ClaimStatus.BALANCE_LIMIT,
                            result.claimsInWindow(),
                            ForgeEconomyConstants.NX_CLAIM_LIMIT - result.claimsInWindow(),
                            Duration.ZERO,
                            result.newBalance());
                };
            } catch (RuntimeException exception) {
                log.error("NX claim failed for character {} on account {}",
                        character.getId(), character.getAccountID(), exception);
                return new ClaimResult(ClaimStatus.ERROR, 0, 0, Duration.ZERO, currentBalance);
            }
        }
    }

    public LevelRewardResult awardLevelMilestone(Character character, int reachedLevel) {
        Objects.requireNonNull(character);
        if (reachedLevel < 1 || reachedLevel % ForgeEconomyConstants.NX_LEVEL_INTERVAL != 0) {
            return new LevelRewardResult(LevelRewardStatus.NOT_A_MILESTONE,
                    reachedLevel, character.getCashShop().getCash(CashShop.NX_CREDIT));
        }

        CashShop cashShop = character.getCashShop();
        synchronized (cashShop) {
            int currentBalance = cashShop.getCash(CashShop.NX_CREDIT);
            try {
                LevelLedgerResult result = rewardDao.awardLevelMilestone(
                        character.getAccountID(),
                        character.getId(),
                        currentBalance,
                        character.getReborns(),
                        reachedLevel,
                        ForgeEconomyConstants.NX_LEVEL_REWARD,
                        clock.instant());
                return switch (result.status()) {
                    case AWARDED -> {
                        synchronizeBalance(cashShop, result.newBalance());
                        yield new LevelRewardResult(
                                LevelRewardStatus.AWARDED, reachedLevel, result.newBalance());
                    }
                    case ALREADY_AWARDED -> new LevelRewardResult(
                            LevelRewardStatus.ALREADY_AWARDED, reachedLevel, result.newBalance());
                    case BALANCE_LIMIT -> new LevelRewardResult(
                            LevelRewardStatus.BALANCE_LIMIT, reachedLevel, result.newBalance());
                };
            } catch (RuntimeException exception) {
                log.error("NX level reward failed for character {} at rebirth {} level {}",
                        character.getId(), character.getReborns(), reachedLevel, exception);
                return new LevelRewardResult(LevelRewardStatus.ERROR, reachedLevel, currentBalance);
            }
        }
    }

    private static void synchronizeBalance(CashShop cashShop, int persistentBalance) {
        int currentBalance = cashShop.getCash(CashShop.NX_CREDIT);
        cashShop.gainCash(CashShop.NX_CREDIT, persistentBalance - currentBalance);
    }

    private static Duration waitUntilOldestExpires(Instant oldestClaim, Instant now) {
        if (oldestClaim == null) {
            return Duration.ZERO;
        }
        Duration remaining = Duration.between(
                now,
                oldestClaim.plus(ForgeEconomyConstants.NX_CLAIM_WINDOW));
        return remaining.isNegative() ? Duration.ZERO : remaining;
    }

    public enum ClaimStatus {
        AWARDED,
        RATE_LIMITED,
        BALANCE_LIMIT,
        ERROR
    }

    public record ClaimResult(
            ClaimStatus status,
            int claimsUsed,
            int claimsRemaining,
            Duration untilNextClaim,
            int nxBalance
    ) {
    }

    public enum LevelRewardStatus {
        AWARDED,
        ALREADY_AWARDED,
        BALANCE_LIMIT,
        NOT_A_MILESTONE,
        ERROR
    }

    public record LevelRewardResult(LevelRewardStatus status, int level, int nxBalance) {
    }
}

package service;

import client.Character;
import database.nx.NxRewardDao;
import database.nx.NxRewardDao.ClaimLedgerResult;
import database.nx.NxRewardDao.LevelLedgerResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import server.CashShop;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NxRewardServiceTest {
    private static final Instant NOW = Instant.parse("2026-08-22T20:00:00Z");

    @Mock
    private NxRewardDao rewardDao;
    @Mock
    private Character character;
    @Mock
    private CashShop cashShop;

    private NxRewardService rewardService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        rewardService = new NxRewardService(rewardDao, Clock.fixed(NOW, ZoneOffset.UTC));
        when(character.getId()).thenReturn(42);
        when(character.getAccountID()).thenReturn(7);
        when(character.getCashShop()).thenReturn(cashShop);
        when(cashShop.getCash(CashShop.NX_CREDIT)).thenReturn(1_000);
    }

    @Test
    void successfulClaimSynchronizesAccountWalletAndReturnsRemainingUses() {
        when(rewardDao.claim(eq(7), eq(42), eq(1_000), eq(1_337), eq(5), eq(NOW), any()))
                .thenReturn(new ClaimLedgerResult(
                        ClaimLedgerResult.Status.AWARDED, 3, NOW.minusSeconds(600), 2_337));

        NxRewardService.ClaimResult result = rewardService.claim(character);

        assertEquals(NxRewardService.ClaimStatus.AWARDED, result.status());
        assertEquals(3, result.claimsUsed());
        assertEquals(2, result.claimsRemaining());
        assertEquals(2_337, result.nxBalance());
        verify(cashShop).gainCash(CashShop.NX_CREDIT, 1_337);
    }

    @Test
    void levelRewardUsesRebirthCycleAndIgnoresNonMilestones() {
        when(character.getReborns()).thenReturn(12L);
        when(rewardDao.awardLevelMilestone(7, 42, 1_000, 12, 20, 999, NOW))
                .thenReturn(new LevelLedgerResult(LevelLedgerResult.Status.AWARDED, 1_999));

        NxRewardService.LevelRewardResult awarded = rewardService.awardLevelMilestone(character, 20);
        NxRewardService.LevelRewardResult skipped = rewardService.awardLevelMilestone(character, 21);

        assertEquals(NxRewardService.LevelRewardStatus.AWARDED, awarded.status());
        assertEquals(NxRewardService.LevelRewardStatus.NOT_A_MILESTONE, skipped.status());
        verify(cashShop).gainCash(CashShop.NX_CREDIT, 999);
        verify(rewardDao, never()).awardLevelMilestone(7, 42, 1_000, 12, 21, 999, NOW);
    }
}

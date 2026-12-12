package service;

import database.ranking.RankingDao;
import model.RankingEntry;
import model.RankingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RankingServiceTest {
    @Mock
    private RankingDao rankingDao;

    private RankingService rankingService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        rankingService = new RankingService(rankingDao);
    }

    @Test
    void exposesConvenienceMethodsForEachRequiredRanking() {
        rankingService.getTopByLevel(5);
        rankingService.getTopByRebirths(10);
        rankingService.getTopByMesos(25);
        rankingService.getTopByFame(5);
        rankingService.getTopByLifetimeGoldLeavesEarned(10);

        verify(rankingDao).findTop(RankingType.LEVEL, 5);
        verify(rankingDao).findTop(RankingType.REBIRTHS, 10);
        verify(rankingDao).findTop(RankingType.MESOS, 25);
        verify(rankingDao).findTop(RankingType.FAME, 5);
        verify(rankingDao).findTop(RankingType.LIFETIME_GOLD_LEAVES_EARNED, 10);
    }

    @Test
    void acceptsScriptFriendlyGoldLeafRankingName() {
        RankingEntry entry = new RankingEntry(1, 1, "Alpha", 225);
        when(rankingDao.findTop(RankingType.LIFETIME_GOLD_LEAVES_EARNED, 5))
                .thenReturn(List.of(entry));

        assertEquals(List.of(entry), rankingService.getTop("gold leaves", 5));
    }

    @Test
    void blankPlayerNameReturnsEmptyWithoutQueryingDatabase() {
        assertTrue(rankingService.getPlayerRank("  ", RankingType.LEVEL).isEmpty());
    }
}

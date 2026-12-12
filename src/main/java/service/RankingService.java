package service;

import database.ranking.RankingDao;
import model.RankingEntry;
import model.RankingType;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class RankingService {
    private static final RankingService INSTANCE = new RankingService(new RankingDao());

    private final RankingDao rankingDao;

    public RankingService() {
        this(new RankingDao());
    }

    public RankingService(RankingDao rankingDao) {
        this.rankingDao = Objects.requireNonNull(rankingDao);
    }

    public static RankingService getInstance() {
        return INSTANCE;
    }

    public List<RankingEntry> getTop(RankingType rankingType, int limit) {
        return rankingDao.findTop(Objects.requireNonNull(rankingType), limit);
    }

    public List<RankingEntry> getTop(String rankingType, int limit) {
        return getTop(RankingType.fromName(rankingType), limit);
    }

    public List<RankingEntry> getTopByLevel(int limit) {
        return getTop(RankingType.LEVEL, limit);
    }

    public List<RankingEntry> getTopByRebirths(int limit) {
        return getTop(RankingType.REBIRTHS, limit);
    }

    public List<RankingEntry> getTopByMesos(int limit) {
        return getTop(RankingType.MESOS, limit);
    }

    public List<RankingEntry> getTopByFame(int limit) {
        return getTop(RankingType.FAME, limit);
    }

    public List<RankingEntry> getTopByLifetimeGoldLeavesEarned(int limit) {
        return getTop(RankingType.LIFETIME_GOLD_LEAVES_EARNED, limit);
    }

    public Optional<RankingEntry> getPlayerRank(int characterId, RankingType rankingType) {
        return rankingDao.findPlayerRank(Objects.requireNonNull(rankingType), characterId);
    }

    public Optional<RankingEntry> getPlayerRank(String characterName, RankingType rankingType) {
        if (characterName == null || characterName.isBlank()) {
            return Optional.empty();
        }
        return rankingDao.findPlayerRank(Objects.requireNonNull(rankingType), characterName);
    }
}

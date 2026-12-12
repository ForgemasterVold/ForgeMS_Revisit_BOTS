package service;

import client.Character;
import database.rebirth.RebirthProgressDao;

import java.util.Objects;

public class RebirthProgressService {
    private static final RebirthProgressService INSTANCE = new RebirthProgressService(new RebirthProgressDao());

    private final RebirthProgressDao rebirthProgressDao;

    public RebirthProgressService() {
        this(new RebirthProgressDao());
    }

    public RebirthProgressService(RebirthProgressDao rebirthProgressDao) {
        this.rebirthProgressDao = Objects.requireNonNull(rebirthProgressDao);
    }

    public static RebirthProgressService getInstance() {
        return INSTANCE;
    }

    public long incrementRebirthCount(Character character) {
        Objects.requireNonNull(character);
        if (character.getClient() instanceof client.BotClient) {
            long count = Math.addExact(character.getReborns(), 1);
            character.setReborns(count);
            return count;
        }
        long rebirthCount = rebirthProgressDao.incrementAndGet(character.getId());
        character.setReborns(rebirthCount);
        return rebirthCount;
    }
}

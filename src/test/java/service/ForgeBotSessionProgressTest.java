package service;

import client.Character;
import client.BotClient;
import database.goldleaf.GoldLeafProgressDao;
import database.rebirth.RebirthProgressDao;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class ForgeBotSessionProgressTest {
    @Test void botRebirthNeverWritesSyntheticIdToDatabase() {
        Character bot = mock(Character.class);
        when(bot.getClient()).thenReturn(mock(BotClient.class));
        when(bot.getReborns()).thenReturn(15L);
        RebirthProgressDao dao = mock(RebirthProgressDao.class);
        assertEquals(16, new RebirthProgressService(dao).incrementRebirthCount(bot));
        verify(bot).setReborns(16);
        verifyNoInteractions(dao);
    }
    @Test void botLeavesNeverWriteSyntheticIdToDatabase() {
        Character bot = mock(Character.class);
        when(bot.getClient()).thenReturn(mock(BotClient.class));
        when(bot.getLifetimeGoldLeavesEarned()).thenReturn(5L);
        GoldLeafProgressDao dao = mock(GoldLeafProgressDao.class);
        assertEquals(6, new GoldLeafProgressService(dao).recordSuccessfulExchange(bot, 1));
        verify(bot).setLifetimeGoldLeavesEarned(6);
        verifyNoInteractions(dao);
    }
}

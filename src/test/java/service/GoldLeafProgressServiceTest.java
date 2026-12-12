package service;

import client.Character;
import database.goldleaf.GoldLeafProgressDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GoldLeafProgressServiceTest {
    @Mock
    private GoldLeafProgressDao progressDao;

    @Mock
    private Character character;

    private GoldLeafProgressService progressService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        progressService = new GoldLeafProgressService(progressDao);
    }

    @Test
    void recordsActualMultiLeafAmountAfterSuccessfulExchange() {
        when(character.getId()).thenReturn(42);
        when(progressDao.incrementLifetimeEarned(42, 20)).thenReturn(230L);

        long lifetimeTotal = progressService.recordSuccessfulExchange(character, 20);

        assertEquals(230L, lifetimeTotal);
        verify(progressDao).incrementLifetimeEarned(42, 20);
        verify(character).setLifetimeGoldLeavesEarned(230L);
    }
}

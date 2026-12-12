package service;

import client.Character;
import database.rebirth.RebirthProgressDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RebirthProgressServiceTest {
    @Mock
    private RebirthProgressDao progressDao;

    @Mock
    private Character character;

    private RebirthProgressService progressService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        progressService = new RebirthProgressService(progressDao);
    }

    @Test
    void appliesTheDatabaseTotalToTheLiveCharacter() {
        when(character.getId()).thenReturn(42);
        when(progressDao.incrementAndGet(42)).thenReturn(5_000_000_001L);

        long result = progressService.incrementRebirthCount(character);

        assertEquals(5_000_000_001L, result);
        verify(progressDao).incrementAndGet(42);
        verify(character).setReborns(5_000_000_001L);
    }
}

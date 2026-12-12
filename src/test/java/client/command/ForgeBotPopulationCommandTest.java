package client.command;

import client.Client;
import client.Character;
import client.command.commands.gm4.ForgeBotPopulationCommands;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import server.progression.ForgeBotPopulationService;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ForgeBotPopulationCommandTest {
    private Client gm() {
        Client c = mock(Client.class);
        when(c.getPlayer()).thenReturn(mock(Character.class));
        when(c.getWorld()).thenReturn(0);
        when(c.getChannel()).thenReturn(1);
        return c;
    }
    @Test void spawnAndRespawnUseTheSameGuardedQueue() {
        Client c = gm();
        try (MockedStatic<ForgeBotPopulationService> population = mockStatic(ForgeBotPopulationService.class)) {
            population.when(() -> ForgeBotPopulationService.request(false)).thenReturn(true);
            population.when(() -> ForgeBotPopulationService.request(true)).thenReturn(true);
            new ForgeBotPopulationCommands.Spawn().execute(c, new String[0]);
            new ForgeBotPopulationCommands.Respawn().execute(c, new String[0]);
            population.verify(() -> ForgeBotPopulationService.request(false));
            population.verify(() -> ForgeBotPopulationService.request(true));
        }
    }
    @Test void rejectsOtherChannelsRatherThanSpawningBotsWithWrongClientRouting() {
        Client c = gm();
        when(c.getChannel()).thenReturn(2);
        try (MockedStatic<ForgeBotPopulationService> population = mockStatic(ForgeBotPopulationService.class)) {
            new ForgeBotPopulationCommands.Spawn().execute(c, new String[0]);
            population.verifyNoInteractions();
        }
        verify(c.getPlayer()).dropMessage(eq(5), contains("world 0/channel 1"));
    }
    @Test void statusDoesNotSpawnAnything() {
        Client c = gm();
        try (MockedStatic<ForgeBotPopulationService> population = mockStatic(ForgeBotPopulationService.class)) {
            population.when(ForgeBotPopulationService::status).thenReturn("test status");
            new ForgeBotPopulationCommands().execute(c, new String[0]);
            population.verify(ForgeBotPopulationService::status);
            population.verifyNoMoreInteractions();
        }
    }
}

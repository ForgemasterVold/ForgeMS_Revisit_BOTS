package client.command;
import client.Character;
import client.Client;
import client.Job;
import config.YamlConfig;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class RebirthPathCommandTest {
    boolean oldEnabled;
    @BeforeEach void setup(){oldEnabled=YamlConfig.config.server.USE_REBIRTH_SYSTEM;YamlConfig.config.server.USE_REBIRTH_SYSTEM=true;}
    @AfterEach void restore(){YamlConfig.config.server.USE_REBIRTH_SYSTEM=oldEnabled;}
    @ParameterizedTest @CsvSource({"rebirtha,LEGEND","rba,LEGEND","rebirthk,NOBLESSE","rbk,NOBLESSE"})
    void aliasesDispatchForOrdinaryPlayers(String alias,Job target) {
        Client c=mock(Client.class);Character p=mock(Character.class);when(c.getPlayer()).thenReturn(p);when(c.tryacquireClient()).thenReturn(true);
        when(p.getLevel()).thenReturn(200);when(p.getRebirthRequiredLevel()).thenReturn(200);when(p.executeReborn(target)).thenReturn(true);
        CommandsExecutor.getInstance().handle(c,"@"+alias);
        verify(p).executeReborn(target);verify(c).releaseClient();
    }
    @Test void belowCapDoesNotInvokeRebirth() {
        Client c=mock(Client.class);Character p=mock(Character.class);when(c.getPlayer()).thenReturn(p);when(c.tryacquireClient()).thenReturn(true);
        when(p.getLevel()).thenReturn(119);when(p.getRebirthRequiredLevel()).thenReturn(120);
        CommandsExecutor.getInstance().handle(c,"@rba");verify(p,never()).executeReborn(any());verify(p).dropMessage(5,"You must be level 120 to rebirth.");
    }
}

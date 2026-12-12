package client.command;
import client.Client;
import client.Character;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
class PlayerRecoveryCommandTest {
 @Test void selfRecoveryWorksEvenWhenTheCommandSemaphoreIsStuck(){
  Client c=mock(Client.class);Character player=mock(Character.class);when(c.getPlayer()).thenReturn(player);when(c.tryacquireClient()).thenReturn(false);
  CommandsExecutor.getInstance().handle(c,"@unstuck");verify(c).disconnect(false,false);verify(c,never()).tryacquireClient();
 }
 @Test void selfRecoveryCannotChooseAnotherPlayer(){
  Client c=mock(Client.class);Character player=mock(Character.class);when(c.getPlayer()).thenReturn(player);when(c.tryacquireClient()).thenReturn(true);
  CommandsExecutor.getInstance().handle(c,"@unstuck somebody");verify(c,never()).disconnect(anyBoolean(),anyBoolean());
 }
 @Test void ordinaryPlayersCannotInvokeTheInternReset(){
  Client c=mock(Client.class);Character player=mock(Character.class);when(c.getPlayer()).thenReturn(player);when(c.tryacquireClient()).thenReturn(true);
  CommandsExecutor.getInstance().handle(c,"!resetfm");verify(c,never()).getChannelServer();
 }
}

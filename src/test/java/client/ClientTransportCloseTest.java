package client;
import io.netty.channel.embedded.EmbeddedChannel;
import net.server.Server;
import net.server.coordinator.session.SessionCoordinator;
import org.junit.jupiter.api.Test;
import java.lang.reflect.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class ClientTransportCloseTest {
    Client fixture(EmbeddedChannel ch)throws Exception {
        Client c=mock(Client.class,CALLS_REAL_METHODS);Field f=Client.class.getDeclaredField("ioChannel");f.setAccessible(true);f.set(c,ch);return c;
    }
    @Test void ordinaryDisconnectClosesTheActualNettyTransport()throws Exception {
        EmbeddedChannel ch=new EmbeddedChannel();Client c=fixture(ch);SessionCoordinator coordinator=mock(SessionCoordinator.class);Server server=mock(Server.class);
        when(server.hasCharacteridInTransition(c)).thenReturn(true);
        try(var sessions=mockStatic(SessionCoordinator.class);var servers=mockStatic(Server.class)) {
            sessions.when(SessionCoordinator::getInstance).thenReturn(coordinator);servers.when(Server::getInstance).thenReturn(server);
            c.forceDisconnect();assertFalse(ch.isOpen());verify(coordinator).closeSession(c,false);
        }
    }
    @Test void cleanupFailureStillClosesTheTransport()throws Exception {
        EmbeddedChannel ch=new EmbeddedChannel();Client c=fixture(ch);SessionCoordinator coordinator=mock(SessionCoordinator.class);
        doThrow(new IllegalStateException("simulated registry failure")).when(coordinator).closeSession(c,false);
        try(var sessions=mockStatic(SessionCoordinator.class)) {
            sessions.when(SessionCoordinator::getInstance).thenReturn(coordinator);
            assertThrows(IllegalStateException.class,c::forceDisconnect);assertFalse(ch.isOpen());
        }
    }
}

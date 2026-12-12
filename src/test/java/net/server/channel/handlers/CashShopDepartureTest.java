package net.server.channel.handlers;
import client.Character;
import client.Client;
import net.packet.Packet;
import net.server.Server;
import org.junit.jupiter.api.Test;
import server.CashShop;
import server.maps.MapleMap;
import tools.PacketCreator;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class CashShopDepartureTest {
    @Test void removesTheOldAvatarBeforeSendingTheCashShopScene()throws Exception {
        Client c=mock(Client.class,RETURNS_DEEP_STUBS);Character p=mock(Character.class);MapleMap map=mock(MapleMap.class);CashShop shop=mock(CashShop.class);Server server=mock(Server.class,RETURNS_DEEP_STUBS);
        when(c.getPlayer()).thenReturn(p);when(c.tryacquireClient()).thenReturn(true);when(p.getMapId()).thenReturn(910000000);when(p.getMap()).thenReturn(map);when(p.getCashShop()).thenReturn(shop);
        Packet open=mock(Packet.class);
        try(var packets=mockStatic(PacketCreator.class);var servers=mockStatic(Server.class)) {
            packets.when(()->PacketCreator.openCashShop(c,false)).thenReturn(open);servers.when(Server::getInstance).thenReturn(server);
            new EnterCashShopHandler().handlePacket(null,c);
            var order=inOrder(map,c);order.verify(map).removePlayer(p);order.verify(c).sendPacket(open);verify(shop).open(true);verify(c).releaseClient();
        }
    }
    @Test void failedSerializationLeavesPlayerInTheOriginalMap()throws Exception {
        Client c=mock(Client.class,RETURNS_DEEP_STUBS);Character p=mock(Character.class);MapleMap map=mock(MapleMap.class);CashShop shop=mock(CashShop.class);
        when(c.getPlayer()).thenReturn(p);when(c.tryacquireClient()).thenReturn(true);when(p.getMap()).thenReturn(map);when(p.getCashShop()).thenReturn(shop);
        try(var packets=mockStatic(PacketCreator.class)) {
            packets.when(()->PacketCreator.openCashShop(c,false)).thenThrow(new IllegalStateException("serialization failure"));
            new EnterCashShopHandler().handlePacket(null,c);verify(map,never()).removePlayer(any());verify(shop,never()).open(true);verify(c,never()).disconnect(anyBoolean(),anyBoolean());verify(c).releaseClient();
        }
    }
    @Test void failedSendAfterDepartureDisconnectsInsteadOfLeavingGhostState()throws Exception {
        Client c=mock(Client.class,RETURNS_DEEP_STUBS);Character p=mock(Character.class);MapleMap map=mock(MapleMap.class);CashShop shop=mock(CashShop.class);Server server=mock(Server.class,RETURNS_DEEP_STUBS);Packet open=mock(Packet.class);
        when(c.getPlayer()).thenReturn(p);when(c.tryacquireClient()).thenReturn(true);when(p.getMap()).thenReturn(map);when(p.getCashShop()).thenReturn(shop);doThrow(new IllegalStateException("closed transport")).when(c).sendPacket(open);
        try(var packets=mockStatic(PacketCreator.class);var servers=mockStatic(Server.class)) {
            packets.when(()->PacketCreator.openCashShop(c,false)).thenReturn(open);servers.when(Server::getInstance).thenReturn(server);
            new EnterCashShopHandler().handlePacket(null,c);verify(map).removePlayer(p);verify(c).disconnect(false,true);verify(c).releaseClient();
        }
    }
}

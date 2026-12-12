package net.server.guild;
import client.Character;
import client.Client;
import io.netty.buffer.Unpooled;
import net.packet.*;
import net.server.Server;
import net.server.channel.handlers.GuildOperationHandler;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class GuildEmblemFreeTest {
    private InPacket packet() {
        OutPacket out=new ByteBufOutPacket();out.writeByte(0x0f);out.writeShort(100);out.writeByte(2);out.writeShort(200);out.writeByte(3);
        return new ByteBufInPacket(Unpooled.wrappedBuffer(out.getBytes()));
    }
    @Test void leaderCanChangeBothBorderAndEmblemWithZeroMesosOutsideGuildHq() {
        Client c=mock(Client.class);Character player=mock(Character.class);Guild guild=mock(Guild.class);Server server=mock(Server.class);
        when(c.getPlayer()).thenReturn(player);when(player.getGuildId()).thenReturn(7);when(player.getGuildRank()).thenReturn(1);
        when(player.getGuild()).thenReturn(guild);when(player.getMapId()).thenReturn(100000000);when(player.getMeso()).thenReturn(0);
        try(var servers=mockStatic(Server.class)) {
            servers.when(Server::getInstance).thenReturn(server);
            new GuildOperationHandler().handlePacket(packet(),c);
            verify(server).setGuildEmblem(7,(short)100,(byte)2,(short)200,(byte)3);
            verify(player,never()).gainMeso(anyInt(),anyBoolean(),anyBoolean(),anyBoolean());
            verify(player,never()).trySpendMeso(anyInt());verify(player,never()).getMeso();
            verify(guild).broadcastEmblemChanged();
        }
    }
    @Test void nonLeaderCannotChangeEmblemOrBorder() {
        Client c=mock(Client.class);Character player=mock(Character.class);Server server=mock(Server.class);
        when(c.getPlayer()).thenReturn(player);when(player.getGuildId()).thenReturn(7);when(player.getGuildRank()).thenReturn(2);
        try(var servers=mockStatic(Server.class)) {
            servers.when(Server::getInstance).thenReturn(server);new GuildOperationHandler().handlePacket(packet(),c);
            verify(server,never()).setGuildEmblem(anyInt(),anyShort(),anyByte(),anyShort(),anyByte());
        }
    }
}

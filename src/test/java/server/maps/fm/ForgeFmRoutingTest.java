package server.maps.fm;

import client.Character;
import client.Client;
import net.packet.InPacket;
import net.server.Server;
import net.server.channel.handlers.NPCTalkHandler;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import scripting.npc.NPCScriptManager;
import server.life.NPC;
import server.maps.MapleMap;
import client.command.CommandsExecutor;
import client.command.Command;
import client.command.commands.gm0.QShopCommand;
import java.lang.reflect.Field;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ForgeFmRoutingTest {
    @Test void fmClicksUseTheExplicitSharedJobShopAndStorageScripts() {
        for(var definition: new ForgeMainFmServiceNpc[]{ForgeMainFmServiceNpc.JOB_ADVANCEMENT,
                ForgeMainFmServiceNpc.QUICK_SHOP,ForgeMainFmServiceNpc.STORAGE,ForgeMainFmServiceNpc.CHAIR_MOUNT_TEST_SHOP}) {
            Client c=mock(Client.class);Character player=mock(Character.class);
            MapleMap map=mock(MapleMap.class);NPC npc=mock(NPC.class);InPacket packet=mock(InPacket.class);
            Server server=mock(Server.class);NPCScriptManager manager=mock(NPCScriptManager.class);
            when(c.getPlayer()).thenReturn(player);when(player.isAlive()).thenReturn(true);
            when(player.getMap()).thenReturn(map);when(player.getMapId()).thenReturn(910000000);
            when(packet.readInt()).thenReturn(99);when(map.getMapObject(99)).thenReturn(npc);
            when(npc.getId()).thenReturn(definition.npcId());when(server.getCurrentTime()).thenReturn(100000L);
            try(MockedStatic<Server> servers=mockStatic(Server.class);MockedStatic<NPCScriptManager> scripts=mockStatic(NPCScriptManager.class)) {
                servers.when(Server::getInstance).thenReturn(server);scripts.when(NPCScriptManager::getInstance).thenReturn(manager);
                new NPCTalkHandler().handlePacket(packet,c);
                verify(manager).start(c,definition.npcId(),99,definition.scriptName(),player);
            }
        }
    }
    @Test void serviceRoutingIsLimitedToTheMainFmAndOverridesOnlyRequestedClientDialogues() {
        assertNull(ForgeMainFmServiceNpc.find(100000000,9200000));
        assertNull(ForgeMainFmServiceNpc.find(910000000,9030100));
        assertEquals(Map.of(9200000,"Job Advancement",1002101,"Olaf / Quick Shop",1061008,"Mr. Oh / Storage",1012103,"Natalie / Boss Spawner",22000,"Shanks / Chair and Mount Test Shop"),ForgeMainFmServiceNpc.clientScriptOverrides());
    }
    @Test void installerRemovesScroogeAndPlacesMrOhAtTheFormerStorageSpot() {
        MapleMap map=mock(MapleMap.class);when(map.getId()).thenReturn(910000000);
        when(map.getNPCById(9030100)).thenReturn(mock(NPC.class));
        when(map.getNPCById(9000069)).thenReturn(mock(NPC.class));
        ForgeMainFmServiceNpcInstaller.installIfConfigured(map,id->new NPC(id,new server.life.NPCStats("available")));
        verify(map).destroyNPC(9030100);
        verify(map).destroyNPC(9000069);
        assertEquals(1061008,ForgeMainFmServiceNpc.STORAGE.npcId());
        assertEquals(new java.awt.Point(288,-176),ForgeMainFmServiceNpc.STORAGE.position());
        assertEquals(35,ForgeMainFmServiceNpc.STORAGE.foothold());
        verify(map,times(9)).addMapObject(any(NPC.class));
    }
    @Test void installerLeavesOtherMapsUntouched() {
        MapleMap map=mock(MapleMap.class);when(map.getId()).thenReturn(100000000);
        ForgeMainFmServiceNpcInstaller.installIfConfigured(map,id->{throw new AssertionError("Must not spawn outside FM");});
        verify(map,never()).destroyNPC(anyInt());
    }
    @Test void shopAliasUsesTheExistingOlafQuickShopAndKeepsAioSeparate() throws Exception {
        Field f=CommandsExecutor.class.getDeclaredField("registeredCommands");f.setAccessible(true);
        @SuppressWarnings("unchecked") Map<String,Command> commands=(Map<String,Command>)f.get(CommandsExecutor.getInstance());
        assertInstanceOf(QShopCommand.class,commands.get("shop"));
        assertInstanceOf(QShopCommand.class,commands.get("qshop"));
        assertEquals("AioShopCommand",commands.get("aio").getClass().getSimpleName());
    }
}

package server.maps.fm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.life.LifeFactory;
import server.life.NPC;
import server.maps.MapleMap;
import tools.PacketCreator;

import java.awt.Point;
import java.util.function.IntFunction;

/** Installs the main-FM service layout once per world/channel map instance. */
public final class ForgeMainFmServiceNpcInstaller {
    private static final Logger log = LoggerFactory.getLogger(ForgeMainFmServiceNpcInstaller.class);

    private ForgeMainFmServiceNpcInstaller() {
    }

    public static void installIfConfigured(MapleMap map) {
        installIfConfigured(map, LifeFactory::getNPC);
    }

    static void installIfConfigured(MapleMap map, IntFunction<NPC> factory) {
        if (map.getId() != ForgeMainFmServiceNpc.MAIN_FREE_MARKET) {
            return;
        }

        synchronized (map) {
        // Remove retired main-FM NPCs even when loading older WZ data.
        if (map.getNPCById(9000069) != null) map.destroyNPC(9000069);
        if (map.getNPCById(9030100) != null) map.destroyNPC(9030100);
        for (ForgeMainFmServiceNpc definition : ForgeMainFmServiceNpc.layout()) {
            NPC existing = map.getNPCById(definition.npcId());
            if (existing != null && definition.position().equals(existing.getPosition())
                    && existing.getFh() == definition.foothold()) {
                continue;
            }

            NPC npc = factory.apply(definition.npcId());
            if (npc == null || "MISSINGNO".equals(npc.getName())) {
                throw new IllegalStateException("Missing ForgeMS service NPC data " + definition.npcId());
            }

            Point position = definition.position();
            npc.setPosition(position);
            npc.setCy(position.y);
            npc.setFh(definition.foothold());
            npc.setRx0(position.x - 50);
            npc.setRx1(position.x + 50);
            npc.setF(0);

            if (existing != null) map.destroyNPC(definition.npcId());
            map.addMapObject(npc);
            map.broadcastMessage(PacketCreator.spawnNPC(npc));
            log.info("Installed {} ({}) in main FM at {},{} on foothold {}",
                    definition.serviceName(), definition.npcId(), position.x, position.y,
                    definition.foothold());
        }
        }
    }
}

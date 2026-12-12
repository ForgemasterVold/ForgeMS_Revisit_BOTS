package client.command.commands.gm4;

import client.Client;
import client.command.Command;
import server.maps.MapleMap;
import server.maps.fm.ForgeMainFmServiceNpc;
import server.maps.fm.ForgeMainFmServiceNpcInstaller;
import server.progression.ForgeBotPopulationService;

import java.util.Locale;

/** GM4+ recovery controls; cannot start the legacy merchant/casino population. */
public class ForgeBotPopulationCommands extends Command {
    public ForgeBotPopulationCommands() { setDescription("Bot population: bots status|spawn|respawn."); }
    @Override
    public void execute(Client client, String[] params) {
        if (params.length > 1) { client.getPlayer().dropMessage(5, "Usage: !bots status|spawn|respawn"); return; }
        String action = params.length == 0 ? "status" : params[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "status" -> client.getPlayer().dropMessage(5, ForgeBotPopulationService.status());
            case "spawn" -> request(client, false);
            case "respawn" -> request(client, true);
            default -> client.getPlayer().dropMessage(5, "Usage: !bots status|spawn|respawn");
        }
    }
    private static void request(Client client, boolean respawn) {
        if (client.getWorld() != 0 || client.getChannel() != 1) {
            client.getPlayer().dropMessage(5, "Bot population is currently world 0/channel 1 only. Switch there to manage it.");
            return;
        }
        if (!ForgeBotPopulationService.request(respawn)) {
            client.getPlayer().dropMessage(5, "A population wave is already running. Use !bots status.");
            return;
        }
        client.getPlayer().dropMessage(5, respawn
                ? "Bot respawn queued: return to spawn points and restart brains, preserving levels/items/progression. Partied/busy bots are skipped. Missing slots are filled."
                : "Bot spawn queued: fill missing slots only. FM first, then towns/fields; one bot every 3 seconds. Use !bots status.");
    }
    public static final class Spawn extends Command {
        public Spawn() { setDescription("Fill missing bots without duplicating existing population."); }
        @Override public void execute(Client c, String[] p) {
            if (p.length != 0) { c.getPlayer().dropMessage(5, "Usage: !spawnbots"); return; }
            request(c, false);
        }
    }
    public static final class Respawn extends Command {
        public Respawn() { setDescription("Recover population bots in place and fill missing slots."); }
        @Override public void execute(Client c, String[] p) {
            if (p.length != 0) { c.getPlayer().dropMessage(5, "Usage: !respawnbots"); return; }
            request(c, true);
        }
    }
    public static final class RestoreFmNpcs extends Command {
        public RestoreFmNpcs() { setDescription("Restore the original seven main-FM service placements on this channel."); }
        @Override public void execute(Client c, String[] p) {
            if (p.length != 0) { c.getPlayer().dropMessage(5, "Usage: !restorefmnpcs"); return; }
            MapleMap fm = c.getChannelServer().getMapFactory().getMap(ForgeMainFmServiceNpc.MAIN_FREE_MARKET);
            ForgeMainFmServiceNpcInstaller.installIfConfigured(fm);
            c.getPlayer().dropMessage(5, "Restored the seven main-FM service NPC placements on this channel.");
        }
    }
}

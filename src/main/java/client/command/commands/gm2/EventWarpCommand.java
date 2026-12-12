package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import server.events.gm.Event;
import server.maps.MapleMap;

/** Warps only the acting Spark to the active event map on their channel. */
public final class EventWarpCommand extends Command {
    {
        setDescription("Warp yourself to the active event on this channel.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character actor = client.getPlayer();
        if (params.length != 0) {
            actor.dropMessage(5, "Syntax: !eventwarp");
            return;
        }
        Event event = client.getChannelServer().getEvent();
        if (event == null) {
            actor.dropMessage(5, "There is no active event on this channel.");
            return;
        }
        if (actor.getMapId() == event.getMapId()) {
            actor.dropMessage(5, "You are already in the active event map.");
            return;
        }
        MapleMap destination = client.getChannelServer().getMapFactory().getMap(event.getMapId());
        if (destination == null) {
            actor.dropMessage(5, "The active event map is unavailable.");
            return;
        }
        actor.saveLocation("EVENT");
        actor.saveLocationOnWarp();
        actor.changeMap(destination, destination.getRandomPlayerSpawnpoint());
        StaffCommandSupport.audit(actor, "EVENT_WARP", null,
                "map=" + event.getMapId() + " channel=" + client.getChannel());
    }
}

package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import constants.game.GameConstants;

/** Staff-safe character lookup that deliberately omits account and session secrets. */
public final class WhoIsCommand extends Command {
    {
        setDescription("Look up safe character, job, map, channel, and online details.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character actor = client.getPlayer();
        if (params.length != 1) {
            actor.dropMessage(5, "Syntax: !whois <player>");
            return;
        }
        StaffCommandSupport.StaffProfile profile = StaffCommandSupport.findProfile(params[0]);
        if (profile == null) {
            actor.dropMessage(5, "Character not found.");
            return;
        }
        actor.dropMessage(6, "[Who Is: " + profile.name() + "]");
        actor.dropMessage(6, "Character ID: " + profile.characterId());
        actor.dropMessage(6, "Level / Job: " + profile.level() + " / "
                + GameConstants.getJobName(profile.jobId()) + " (" + profile.jobId() + ")");
        actor.dropMessage(6, "Status: " + (profile.online() ? "ONLINE" : "OFFLINE"));
        actor.dropMessage(6, "World / Channel: " + profile.worldId() + " / "
                + (profile.online() ? profile.channelId() : "N/A"));
        actor.dropMessage(6, "Map: " + profile.mapId());
        StaffCommandSupport.audit(actor, "WHOIS", StaffCommandSupport.findOnlineCharacter(profile.name()),
                "targetId=" + profile.characterId());
    }
}

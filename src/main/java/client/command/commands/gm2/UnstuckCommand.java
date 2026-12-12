package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import client.command.commands.CommandMapConstants;
import server.maps.MapleMap;

/** Narrow player recovery: moves one online lower-rank target to the Free Market. */
public final class UnstuckCommand extends Command {
    {
        setDescription("Recover one stuck player to the Free Market.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character actor = client.getPlayer();
        if (params.length != 1) {
            actor.dropMessage(5, "Syntax: !unstuck <player>");
            return;
        }
        Character target = StaffCommandSupport.findOnlineCharacter(params[0]);
        if (target == null || target.getClient() == null) {
            actor.dropMessage(5, "Player is not currently online.");
            return;
        }
        if (target.getId() == actor.getId() || target.gmLevel() >= actor.gmLevel()) {
            actor.dropMessage(5, "You cannot recover yourself or equal/higher staff with this command.");
            return;
        }
        MapleMap safeMap = target.getClient().getChannelServer().getMapFactory()
                .getMap(CommandMapConstants.FREE_MARKET);
        if (safeMap == null) {
            actor.dropMessage(5, "The configured recovery map is unavailable.");
            return;
        }
        int previousMap = target.getMapId();
        target.saveLocationOnWarp();
        target.changeMap(safeMap, safeMap.getRandomPlayerSpawnpoint());
        target.dropMessage(5, "You were moved to the Free Market by " + actor.getName() + " for stuck-map recovery.");
        actor.dropMessage(6, target.getName() + " was recovered to the Free Market.");
        StaffCommandSupport.audit(actor, "UNSTUCK", target,
                "fromMap=" + previousMap + " toMap=" + CommandMapConstants.FREE_MARKET);
    }
}

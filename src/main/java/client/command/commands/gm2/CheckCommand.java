package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import constants.game.GameConstants;

public class CheckCommand extends Command {
    {
        setDescription("Show basic progression and session information for an online player.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character staff = client.getPlayer();
        if (params.length != 1) {
            staff.dropMessage(5, "Syntax: !check <player>");
            return;
        }

        Character target = StaffCommandSupport.findOnlineCharacter(params[0]);
        if (target == null || target.getClient() == null) {
            staff.dropMessage(5, "Player is not currently online.");
            return;
        }

        Client targetClient = target.getClient();
        long pongAge = targetClient.getLastPongAgeMillis();
        staff.dropMessage(6, "[Player Check: " + target.getName() + "]");
        staff.dropMessage(6, "Character ID: " + target.getId());
        staff.dropMessage(6, "Level / Job: " + target.getLevel() + " / "
                + GameConstants.getJobName(target.getJob().getId()) + " (" + target.getJob().getId() + ")");
        staff.dropMessage(6, "Rebirths: " + target.getReborns());
        staff.dropMessage(6, "Map / Channel: " + target.getMapId() + " / " + targetClient.getChannel());
        staff.dropMessage(6, "Session: " + (target.isLoggedinWorld() ? "ONLINE" : "TRANSITIONING")
                + (targetClient.isInTransition() ? " (transition flag set)" : ""));
        staff.dropMessage(6, "Last pong: " + (pongAge < 0 ? "not recorded" : pongAge + " ms ago"));
        StaffCommandSupport.audit(staff, "CHECK", target,
                "map=" + target.getMapId() + " channel=" + targetClient.getChannel());
    }
}

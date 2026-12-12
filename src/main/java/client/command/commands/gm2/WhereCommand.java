package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;

import java.awt.Point;

public class WhereCommand extends Command {
    {
        setDescription("Look up an online player's location without teleporting.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character staff = client.getPlayer();
        if (params.length != 1) {
            staff.dropMessage(5, "Syntax: !where <player>");
            return;
        }

        Character target = StaffCommandSupport.findOnlineCharacter(params[0]);
        if (target == null || target.getMap() == null) {
            staff.dropMessage(5, "Player is not currently online.");
            return;
        }

        Point position = target.getPosition();
        staff.dropMessage(6, "[Location: " + target.getName() + "]");
        staff.dropMessage(6, "World / Channel: " + target.getWorld() + " / " + target.getClient().getChannel());
        staff.dropMessage(6, "Map: " + target.getMapId() + " — " + target.getMap().getMapName());
        staff.dropMessage(6, "Area: " + target.getMap().getStreetName());
        staff.dropMessage(6, "Position: x=" + position.x + ", y=" + position.y);
        StaffCommandSupport.audit(staff, "WHERE", target, "map=" + target.getMapId());
    }
}

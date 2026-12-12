package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.command.Command;

public class GetRbCommand extends Command {

    {
        setDescription("Display your total rebirth count.");
    }

    @Override
    public void execute(Client c, String[] params) {
        Character player = c.getPlayer();

        if (player == null) {
            return;
        }

        long rebirths = player.getReborns();

        if (rebirths == 1) {
            player.yellowMessage("You have 1 rebirth.");
        } else {
            player.yellowMessage("You have " + rebirths + " rebirths.");
        }
    }
}

package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.command.Command;
import tools.PacketCreator;

public class ChalkCommand extends Command {

    {
        setDescription("Display a chalkboard message above your character.");
    }

    @Override
    public void execute(Client c, String[] params) {

        Character player = c.getPlayer();

        if (params.length < 1) {
            player.dropMessage(5, "Usage: @chalk <message>");
            return;
        }

        String message = String.join(" ", params);

        player.setChalkboard(message);

        player.getMap().broadcastMessage(
                PacketCreator.useChalkboard(player, false)
        );
    }
}
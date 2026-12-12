package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.command.Command;
import scripting.npc.NPCScriptManager;

public class AioShopCommand extends Command {

    {
        setDescription("Open the ForgeMS All-in-One Shop.");
    }

    @Override
    public void execute(Client c, String[] params) {
        Character player = c.getPlayer();

        if (player == null) {
            return;
        }

        NPCScriptManager.getInstance().start(c, 9030000, player);
    }
}
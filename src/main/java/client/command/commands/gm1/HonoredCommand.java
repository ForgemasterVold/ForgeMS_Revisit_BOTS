package client.command.commands.gm1;

import client.Character;
import client.Client;
import client.command.Command;

/** Entry point for the non-staff Honored supporter tier. */
public final class HonoredCommand extends Command {
    {
        setDescription("Show the Honored supporter perks menu.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character player = client.getPlayer();
        player.dropMessage(6, "========== ForgeMS Honored ==========");
        player.dropMessage(6, "Honored is a prestige/supporter rank. It does not grant staff authority.");
        player.dropMessage(6, "@rename <new-name> - request a confirmed character rename.");
        player.dropMessage(6, "Honored cosmetic shop: awaiting an approved, non-progression item list.");
        player.dropMessage(6, "Honored chat palette: awaiting a client-compatible implementation.");
        player.dropMessage(6, "=====================================");
    }
}

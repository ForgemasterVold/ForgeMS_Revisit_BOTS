package client.command.commands.gm1;

import client.Character;
import client.Client;
import client.command.Command;

/** Self-only v83 chat presentation toggle for Honored (GM1+) accounts. */
public class ChatTextCommand extends Command {
    {
        setDescription("Sets your own chat text style: normal or honored.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character player = client.getPlayer();
        if (params.length == 0) {
            player.yellowMessage("Usage: @text <normal|honored> (aliases: @changetext, @textcolor)");
            return;
        }

        String style = params[0].trim().toLowerCase();
        switch (style) {
            case "normal":
            case "default":
            case "off":
            case "0":
                player.setWhiteChat(false);
                player.yellowMessage("Your chat text style is now Normal.");
                break;
            case "honored":
            case "white":
            case "on":
            case "1":
                player.setWhiteChat(true);
                player.yellowMessage("Your chat text style is now Honored White.");
                break;
            default:
                player.yellowMessage("Available chat text styles: normal, honored.");
                break;
        }
    }
}

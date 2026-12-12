package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.command.Command;
import config.YamlConfig;

public class AutoGlCommand extends Command {
    {
        setDescription("Toggle automatic Gold Leaf exchange at maximum mesos.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character player = client.getPlayer();
        if (!YamlConfig.config.server.USE_AUTO_GOLD_LEAF) {
            player.dropMessage(5, "AutoGL is currently disabled.");
            return;
        }

        player.setAutoGoldLeaf(!player.isAutoGoldLeaf());
        player.dropMessage(5, "AutoGL is now " + (player.isAutoGoldLeaf() ? "ON" : "OFF") + ".");

        if (player.isAutoGoldLeaf()) {
            player.tryAutoGoldLeafExchange();
        }
    }
}

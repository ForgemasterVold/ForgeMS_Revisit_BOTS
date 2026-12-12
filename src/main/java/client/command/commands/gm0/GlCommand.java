package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.command.Command;
import client.command.commands.ForgeEconomyConstants;
import service.GoldLeafExchangeService;
import service.GoldLeafExchangeService.ExchangeResult;

public class GlCommand extends Command {

    public GlCommand() {
        setDescription(
                "Convert 2 billion mesos into one Golden Maple Leaf."
        );
    }

    @Override
    public void execute(Client c, String[] params) {
        Character player = c.getPlayer();

        int exchangeCost = ForgeEconomyConstants.MESOS_PER_GOLDEN_MAPLE_LEAF;
        ExchangeResult result = GoldLeafExchangeService.getInstance().exchangeOne(player);

        if (result == ExchangeResult.INSUFFICIENT_MESOS) {
            player.dropMessage(
                    5,
                    "You need "
                            + String.format("%,d", exchangeCost)
                            + " mesos to receive one Golden Maple Leaf."
            );

            player.dropMessage(
                    5,
                    "Current mesos: "
                            + String.format("%,d", player.getMeso())
            );

            return;
        }
        if (result == ExchangeResult.INVENTORY_FULL) {
            player.dropMessage(
                    5,
                    "Your ETC inventory is full. Make room before using @gl."
            );
            return;
        }
        if (result == ExchangeResult.ITEM_AWARD_FAILED) {
            player.dropMessage(5, "The Gold Leaf exchange failed. Please contact a staff member.");
            return;
        }

        player.dropMessage(
                5,
                "Converted "
                        + String.format("%,d", exchangeCost)
                        + " mesos into 1 Golden Maple Leaf."
        );

        if (result == ExchangeResult.SUCCESS_TRACKING_FAILED) {
            player.dropMessage(5, "Lifetime Gold Leaf tracking failed. Please contact a staff member.");
        }

        player.dropMessage(
                5,
                "Remaining mesos: "
                        + String.format("%,d", player.getMeso())
        );
    }
}

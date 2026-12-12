package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.command.Command;
import server.Shop;
import server.ShopFactory;

public class AranShopCommand extends Command {

    {
        setDescription("Open the ForgeMS Aran Equipment Shop.");
    }

    @Override
    public void execute(Client c, String[] params) {
        Character player = c.getPlayer();

        if (player == null) {
            return;
        }

        Shop shop = ShopFactory.getInstance().getShop(9901006);

        if (shop == null) {
            player.yellowMessage("The Aran Equipment Shop is currently unavailable.");
            return;
        }

        shop.sendShop(c);
    }
}
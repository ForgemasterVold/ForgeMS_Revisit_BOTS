package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.command.Command;
import server.Shop;
import server.ShopFactory;

public class ThiefShopCommand extends Command {

    {
        setDescription("Open the ForgeMS Thief Equipment Shop.");
    }

    @Override
    public void execute(Client c, String[] params) {
        Character player = c.getPlayer();

        if (player == null) {
            return;
        }

        Shop shop = ShopFactory.getInstance().getShop(9901002);

        if (shop == null) {
            player.yellowMessage("The Thief Equipment Shop is currently unavailable.");
            return;
        }

        shop.sendShop(c);
    }
}
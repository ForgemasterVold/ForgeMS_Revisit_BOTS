package client.command.commands.gm0;
import client.Client;
import client.command.Command;
import server.Shop;
import server.ShopFactory;
/** Temporary 1,000-meso shop for the installed event cosmetic catalog. */
public final class ChairShopCommand extends Command {
    { setDescription("Open Shanks's chair and mount test shop (1,000 mesos each)."); }
    @Override public void execute(Client c,String[] params) {
        if(c.getPlayer()==null)return;
        scripting.npc.NPCScriptManager.getInstance().start(c,22000,"forge_chair_shop",c.getPlayer());
    }
}

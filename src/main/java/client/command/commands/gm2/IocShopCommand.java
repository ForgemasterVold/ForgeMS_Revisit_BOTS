package client.command.commands.gm2;
import client.Client;import client.command.Command;import scripting.npc.NPCScriptManager;import server.ForgeIocShopService;
public final class IocShopCommand extends Command {
 {setDescription("Open Vicious's categorized IOC test shop: 1,000 mesos per item.");}
 @Override public void execute(Client c,String[] args){if(c.getPlayer()==null||c.getPlayer().gmLevel()<2)return;NPCScriptManager.getInstance().start(c,ForgeIocShopService.NPC_ID,"forge_ioc_shop",c.getPlayer());}
}

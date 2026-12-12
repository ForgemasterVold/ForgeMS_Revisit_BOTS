package client.command.commands.gm3;
import client.Client;
import client.command.Command;
import scripting.npc.NPCScriptManager;
public class ScrollForgeCommand extends Command {
    { setDescription("Open the in-game GM reward scrolling forge (1-9999 applications; no slot use)."); }
    @Override public void execute(Client c,String[] params) {
        if(c.getPlayer().gmLevel()<3)return;
        NPCScriptManager.getInstance().start(c,9200000,"gm_scroll_forge",c.getPlayer());
    }
}

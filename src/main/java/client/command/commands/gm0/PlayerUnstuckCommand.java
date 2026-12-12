package client.command.commands.gm0;
import client.Client;
import client.command.Command;

/** Self-only recovery through the normal saving/session teardown path. */
public final class PlayerUnstuckCommand extends Command {
    { setDescription("Disconnect yourself and clear stuck interaction/session state."); }
    @Override public void execute(Client client,String[] params) {
        if(params.length!=0){client.getPlayer().dropMessage(5,"Syntax: @unstuck (self only)");return;}
        client.getPlayer().dropMessage(5,"Disconnecting for recovery. You can log back in normally.");
        client.disconnect(false,false); // normal cleanup disposes NPC/session state
    }
}

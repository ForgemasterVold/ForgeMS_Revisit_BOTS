package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;

/** Concise Spark procedure and escalation guide. */
public final class StaffHelpCommand extends Command {
    {
        setDescription("Show Spark procedures and safe staff commands.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character actor = client.getPlayer();
        actor.dropMessage(6, "========== Spark Staff Help ==========");
        actor.dropMessage(6, "Observe: !where !whois !check !watch !history !notes !reports !reportinfo");
        actor.dropMessage(6, "Document: !note <player> <text> and !follow <senior-staff>");
        actor.dropMessage(6, "Assist: !reach !warp !unstuck !unbug !cleardrops");
        actor.dropMessage(6, "Events: !startevent !stopevent !eventwarp !dq");
        actor.dropMessage(6, "Spark does not warn, jail, disconnect, spawn items, edit stats, or mass-warp.");
        actor.dropMessage(6, "Preserve evidence and escalate punishment or server changes to Ember+.");
        actor.dropMessage(6, "======================================");
    }
}

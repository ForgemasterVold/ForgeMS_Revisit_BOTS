package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;

public class FollowCommand extends Command {
    {
        setDescription("Log that you are following an online Ember-or-higher supervisor.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character intern = client.getPlayer();
        if (params.length != 1) {
            intern.dropMessage(5, "Syntax: !follow <gm-name>");
            return;
        }

        Character supervisor = StaffCommandSupport.findOnlineCharacter(params[0]);
        if (supervisor == null) {
            intern.dropMessage(5, "That GM is not currently online.");
            return;
        }
        if (supervisor.getId() == intern.getId() || supervisor.gmLevel() < 3) {
            intern.dropMessage(5, "The follow target must be a different Ember-or-higher staff member.");
            return;
        }

        StaffCommandSupport.audit(intern, "FOLLOW", supervisor, "intern following supervisor");
        intern.dropMessage(6, "You are now logged as following " + supervisor.getName() + ".");
        supervisor.dropMessage(6, intern.getName() + " is now logged as following you.");
    }
}

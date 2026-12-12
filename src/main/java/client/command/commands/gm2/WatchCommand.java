package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import server.console.model.ConsoleActor;
import server.console.service.ChatObservationService;

/** Starts a targeted, session-only observation using the Admin Console observation service. */
public final class WatchCommand extends Command {
    {
        setDescription("Observe an online player's chat without applying punishment.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character actor = client.getPlayer();
        if (params.length != 1) {
            actor.dropMessage(5, "Syntax: !watch <player>");
            return;
        }
        Character target = StaffCommandSupport.findOnlineCharacter(params[0]);
        if (target == null) {
            actor.dropMessage(5, "Player is not currently online.");
            return;
        }
        if (target.getId() == actor.getId() || target.gmLevel() >= actor.gmLevel()) {
            actor.dropMessage(5, "You cannot watch yourself or equal/higher staff.");
            return;
        }
        var result = ChatObservationService.getInstance().startObservation(
                ConsoleActor.fromOnlineCharacter(actor),
                new ChatObservationService.ObservationTarget(
                        ChatObservationService.TargetType.PLAYER, 0, target.getName()),
                ChatObservationService.allCategories());
        actor.dropMessage(result.success() ? 6 : 5, result.message());
    }
}

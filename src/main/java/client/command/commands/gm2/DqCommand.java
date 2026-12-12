package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import service.GmEventService;

/** Removes an online player through the authoritative event exit flow. */
public class DqCommand extends Command {
    private static final int MAX_REASON_LENGTH = 240;

    {
        setDescription("Disqualify an online player from the current event.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character staff = client.getPlayer();
        if (params.length < 2) {
            staff.dropMessage(5, "Syntax: !dq <player> <reason>");
            return;
        }

        Character target = StaffCommandSupport.findOnlineCharacter(params[0]);
        if (target == null) {
            staff.dropMessage(5, "Player is not currently online.");
            return;
        }
        if (target.gmLevel() >= staff.gmLevel()) {
            staff.dropMessage(5, "You cannot disqualify a staff member of equal or higher rank.");
            return;
        }

        String original = StaffCommandSupport.sanitize(staff.getLastCommandMessage());
        int firstSpace = original.indexOf(' ');
        String reason = firstSpace < 0 ? "" : original.substring(firstSpace + 1).trim();
        if (reason.isBlank()) {
            staff.dropMessage(5, "Syntax: !dq <player> <reason>");
            return;
        }
        if (reason.length() > MAX_REASON_LENGTH) {
            reason = reason.substring(0, MAX_REASON_LENGTH);
        }

        GmEventService.EventResult result = GmEventService.getInstance().leaveParticipant(target);
        if (!result.success()) {
            staff.dropMessage(5, result.message());
            return;
        }

        StaffCommandSupport.audit(staff, "EVENT_DISQUALIFY", target,
                "reason=" + reason + " destinationMap=" + result.mapId()
                        + " channel=" + result.channelId());
        target.dropMessage(1, "You were removed from the event by " + staff.getName() + ": " + reason);
        staff.dropMessage(6, target.getName() + " was removed from the event. " + result.message());
    }
}

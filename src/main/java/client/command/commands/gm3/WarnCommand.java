package client.command.commands.gm3;

import client.Character;
import client.Client;
import client.command.Command;
import client.command.commands.gm2.StaffCommandSupport;

public class WarnCommand extends Command {
    private static final int MAX_REASON_LENGTH = 240;

    {
        setDescription("Issue and audit a staff warning to an online player.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character staff = client.getPlayer();
        if (params.length < 2) {
            staff.dropMessage(5, "Syntax: !warn <player> <reason>");
            return;
        }

        Character target = StaffCommandSupport.findOnlineCharacter(params[0]);
        if (target == null) {
            staff.dropMessage(5, "Player is not currently online.");
            return;
        }
        if (target.gmLevel() >= staff.gmLevel()) {
            staff.dropMessage(5, "You cannot warn a staff member of equal or higher rank.");
            return;
        }

        String original = StaffCommandSupport.sanitize(staff.getLastCommandMessage());
        int firstSpace = original.indexOf(' ');
        String reason = firstSpace < 0 ? "" : original.substring(firstSpace + 1).trim();
        if (reason.isBlank()) {
            staff.dropMessage(5, "Syntax: !warn <player> <reason>");
            return;
        }
        if (reason.length() > MAX_REASON_LENGTH) {
            reason = reason.substring(0, MAX_REASON_LENGTH);
        }

        StaffCommandSupport.audit(staff, "WARN", target, reason);
        target.dropMessage(1, "[Staff Warning from " + staff.getName() + "] " + reason);
        staff.dropMessage(6, "Warning logged and sent to " + target.getName() + ".");
    }
}

package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import service.GmEventService;

public class InternStartEventCommand extends Command {
    {
        setDescription("Start registration in the X/O event room and warp there.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character staff = client.getPlayer();
        if (params.length > 1) {
            staff.dropMessage(5, "Syntax: !startevent [player-limit]");
            return;
        }
        int playerLimit = GmEventService.DEFAULT_PLAYER_LIMIT;
        if (params.length == 1) {
            try {
                playerLimit = Integer.parseInt(params[0]);
            } catch (NumberFormatException e) {
                staff.dropMessage(5, "The player limit must be a number.");
                return;
            }
        }
        GmEventService.EventResult result = GmEventService.getInstance().startCurrentMap(staff, playerLimit);
        staff.dropMessage(5, result.message());
        if (result.success()) {
            StaffCommandSupport.audit(staff, "START_EVENT", null,
                    "map=" + result.mapId() + " channel=" + result.channelId() + " limit=" + playerLimit);
        }
    }
}

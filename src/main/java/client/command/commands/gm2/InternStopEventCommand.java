package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import service.GmEventService;

public class InternStopEventCommand extends Command {
    {
        setDescription("Stop entry for the active event on this channel.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character staff = client.getPlayer();
        if (params.length != 0) {
            staff.dropMessage(5, "Syntax: !stopevent");
            return;
        }
        GmEventService.EventResult result = GmEventService.getInstance().stop(staff);
        staff.dropMessage(5, result.message());
        if (result.success()) {
            StaffCommandSupport.audit(staff, "STOP_EVENT", null,
                    "map=" + result.mapId() + " channel=" + result.channelId());
        }
    }
}

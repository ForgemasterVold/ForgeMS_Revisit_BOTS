package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import model.PlayerReportEntry;
import service.ReportService;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/** Shows one report without exposing report chat logs or account information. */
public final class ReportInfoCommand extends Command {
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    {
        setDescription("Show detailed information for a report ID or reported player.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character actor = client.getPlayer();
        if (params.length != 1) {
            actor.dropMessage(5, "Syntax: !reportinfo <id/player>");
            return;
        }
        try {
            Optional<PlayerReportEntry> match;
            try {
                match = ReportService.getInstance().findReport(Long.parseLong(params[0]));
            } catch (NumberFormatException ignored) {
                match = ReportService.getInstance().findLatestForTarget(params[0]);
            }
            if (match.isEmpty()) {
                actor.dropMessage(5, "No matching report was found.");
                return;
            }
            PlayerReportEntry report = match.orElseThrow();
            actor.dropMessage(6, "[Report #" + report.reportId() + "]");
            actor.dropMessage(6, "Time: " + TIME.format(report.reportedAt()));
            actor.dropMessage(6, "Reporter -> Target: " + report.reporterName() + " -> " + report.targetName());
            actor.dropMessage(6, "Reason code: " + report.reason());
            actor.dropMessage(6, "Description: " + report.description());
            StaffCommandSupport.audit(actor, "REPORT_INFO", null, "reportId=" + report.reportId());
        } catch (RuntimeException exception) {
            actor.dropMessage(5, "Report details are currently unavailable.");
        }
    }
}

package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import model.PlayerReportEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.ReportService;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReportsCommand extends Command {
    private static final Logger log = LoggerFactory.getLogger(ReportsCommand.class);
    private static final int REPORT_LIMIT = 10;
    private static final int DESCRIPTION_LIMIT = 100;
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(ZoneId.systemDefault());

    {
        setDescription("Show the most recent DB-backed player reports.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character staff = client.getPlayer();
        try {
            List<PlayerReportEntry> reports = ReportService.getInstance().getRecentReports(REPORT_LIMIT);
            staff.dropMessage(6, "[Recent Outstanding Player Reports]");
            if (reports.isEmpty()) {
                staff.dropMessage(6, "No player reports are currently recorded.");
                return;
            }

            for (PlayerReportEntry report : reports) {
                staff.dropMessage(6, "#" + report.reportId()
                        + " [" + TIME_FORMAT.format(report.reportedAt()) + "] "
                        + report.reporterName() + " -> " + report.targetName()
                        + " (reason " + report.reason() + "): "
                        + abbreviate(report.description()));
            }
            staff.dropMessage(6, "Showing the latest " + reports.size() + " report(s). Report resolution is not implemented yet.");
            StaffCommandSupport.audit(staff, "REPORTS", null, "count=" + reports.size());
        } catch (RuntimeException e) {
            log.error("Failed to load player reports for staff member {}", staff.getName(), e);
            staff.dropMessage(5, "Player reports could not be loaded. Check the server log.");
        }
    }

    private String abbreviate(String description) {
        if (description.length() <= DESCRIPTION_LIMIT) {
            return description;
        }
        return description.substring(0, DESCRIPTION_LIMIT - 3) + "...";
    }
}

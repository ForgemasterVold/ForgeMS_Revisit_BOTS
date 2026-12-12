package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import database.moderation.ModerationHistoryDao;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Read-only moderation/history view for Spark staff. */
public final class HistoryCommand extends Command {
    private static final int LIMIT = 15;
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(ZoneId.systemDefault());

    {
        setDescription("View read-only moderation history for a player.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character actor = client.getPlayer();
        if (params.length != 1) {
            actor.dropMessage(5, "Syntax: !history <player>");
            return;
        }
        StaffCommandSupport.StaffProfile profile = StaffCommandSupport.findProfile(params[0]);
        if (profile == null) {
            actor.dropMessage(5, "Character not found.");
            return;
        }
        if (!StaffCommandSupport.canActOn(actor, profile)) {
            actor.dropMessage(5, "You cannot inspect moderation history for yourself or equal/higher staff.");
            return;
        }
        try {
            List<ModerationHistoryDao.ModerationRow> rows =
                    StaffCommandSupport.recentHistory(profile.characterId(), LIMIT);
            actor.dropMessage(6, "[Moderation History: " + profile.name() + "]");
            if (rows.isEmpty()) {
                actor.dropMessage(6, "No moderation history is recorded.");
            }
            for (ModerationHistoryDao.ModerationRow row : rows) {
                actor.dropMessage(6, "[" + TIME.format(row.timestamp()) + "] " + row.actionType()
                        + " by " + row.actorName() + formatReason(row.reason()));
            }
            StaffCommandSupport.audit(actor, "VIEW_HISTORY", null,
                    "target=" + profile.name() + " targetId=" + profile.characterId());
        } catch (RuntimeException exception) {
            actor.dropMessage(5, "Moderation history is currently unavailable.");
        }
    }

    private static String formatReason(String reason) {
        return reason == null || reason.isBlank() ? "" : " - " + reason;
    }
}

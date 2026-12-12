package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import database.moderation.ModerationHistoryDao;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Read-only staff-note view. */
public final class NotesCommand extends Command {
    private static final int LIMIT = 15;
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(ZoneId.systemDefault());

    {
        setDescription("Read persistent staff notes for a player.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character actor = client.getPlayer();
        if (params.length != 1) {
            actor.dropMessage(5, "Syntax: !notes <player>");
            return;
        }
        StaffCommandSupport.StaffProfile profile = StaffCommandSupport.findProfile(params[0]);
        if (profile == null) {
            actor.dropMessage(5, "Character not found.");
            return;
        }
        if (!StaffCommandSupport.canActOn(actor, profile)) {
            actor.dropMessage(5, "You cannot inspect notes for yourself or equal/higher staff.");
            return;
        }
        try {
            List<ModerationHistoryDao.ModerationRow> notes =
                    StaffCommandSupport.recentNotes(profile.characterId(), LIMIT);
            actor.dropMessage(6, "[Staff Notes: " + profile.name() + "]");
            if (notes.isEmpty()) {
                actor.dropMessage(6, "No staff notes are recorded.");
            }
            for (ModerationHistoryDao.ModerationRow note : notes) {
                actor.dropMessage(6, "[" + TIME.format(note.timestamp()) + "] "
                        + note.actorName() + ": " + note.reason());
            }
            StaffCommandSupport.audit(actor, "VIEW_NOTES", null,
                    "target=" + profile.name() + " targetId=" + profile.characterId());
        } catch (RuntimeException exception) {
            actor.dropMessage(5, "Staff notes are currently unavailable.");
        }
    }
}

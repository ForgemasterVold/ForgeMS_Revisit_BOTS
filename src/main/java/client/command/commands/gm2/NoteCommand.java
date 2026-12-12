package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;

/** Adds a durable staff note through the existing moderation-history ledger. */
public final class NoteCommand extends Command {
    {
        setDescription("Add a persistent staff note to a player.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character actor = client.getPlayer();
        if (params.length < 2) {
            actor.dropMessage(5, "Syntax: !note <player> <text>");
            return;
        }
        StaffCommandSupport.StaffProfile profile = StaffCommandSupport.findProfile(params[0]);
        if (profile == null) {
            actor.dropMessage(5, "Character not found.");
            return;
        }
        if (!StaffCommandSupport.canActOn(actor, profile)) {
            actor.dropMessage(5, "You cannot add notes to yourself or equal/higher staff.");
            return;
        }

        String original = StaffCommandSupport.sanitize(actor.getLastCommandMessage());
        int firstSpace = original.indexOf(' ');
        String note = firstSpace < 0 ? "" : StaffCommandSupport.sanitize(original.substring(firstSpace + 1));
        if (note.isBlank()) {
            actor.dropMessage(5, "Syntax: !note <player> <text>");
            return;
        }
        try {
            StaffCommandSupport.recordNote(actor, profile, note);
            actor.dropMessage(6, "Staff note recorded for " + profile.name() + ".");
        } catch (RuntimeException exception) {
            actor.dropMessage(5, "The staff note could not be persisted.");
        }
    }
}

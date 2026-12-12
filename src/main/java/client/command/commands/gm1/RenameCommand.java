package client.command.commands.gm1;

import client.Character;
import client.Client;
import client.command.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** Confirmation-backed Honored name-change request using Cosmic's existing name-change queue. */
public final class RenameCommand extends Command {
    private static final Logger log = LoggerFactory.getLogger("honored.actions");
    private static final Duration CONFIRMATION_WINDOW = Duration.ofMinutes(2);
    private static final Pattern LEGAL_NAME = Pattern.compile("[A-Za-z0-9]{3,12}");
    private static final Pattern RESERVED_NAME = Pattern.compile(
            "(?i)(gm|admin|administrator|moderator|mod|staff|system|server|herald|forgems).*"
    );
    private static final Map<Integer, PendingRename> PENDING = new ConcurrentHashMap<>();

    {
        setDescription("Request a confirmed Honored character rename.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character player = client.getPlayer();
        if (params.length < 1 || params.length > 2) {
            usage(player);
            return;
        }

        String requestedName = params[0].trim();
        String validation = validate(requestedName, player.getName());
        if (validation != null) {
            player.dropMessage(5, validation);
            return;
        }

        if (params.length == 1) {
            PENDING.put(player.getId(), new PendingRename(requestedName, Instant.now()));
            player.dropMessage(6, "Rename requested: " + player.getName() + " -> " + requestedName + ".");
            player.dropMessage(6, "Confirm within two minutes with: @rename " + requestedName + " confirm");
            return;
        }

        if (!"confirm".equalsIgnoreCase(params[1])) {
            usage(player);
            return;
        }

        PendingRename pending = PENDING.remove(player.getId());
        if (pending == null
                || !pending.newName().equalsIgnoreCase(requestedName)
                || pending.createdAt().plus(CONFIRMATION_WINDOW).isBefore(Instant.now())) {
            player.dropMessage(5, "That rename confirmation is missing or expired. Start again with @rename <new-name>.");
            return;
        }

        validation = validate(requestedName, player.getName());
        if (validation != null) {
            player.dropMessage(5, validation);
            return;
        }
        if (!Character.canCreateChar(requestedName) || !player.registerNameChange(requestedName)) {
            player.dropMessage(5, "The rename could not be queued. The name may be taken or your rename cooldown may still be active.");
            return;
        }

        log.info("Honored rename queued characterId={} oldName={} newName={}",
                player.getId(), player.getName(), requestedName);
        player.dropMessage(6, "Rename queued successfully. It will be applied through the existing name-change flow on logout/restart.");
    }

    private static String validate(String requestedName, String currentName) {
        if (!LEGAL_NAME.matcher(requestedName).matches()) {
            return "Names must contain 3-12 letters or numbers.";
        }
        if (requestedName.equalsIgnoreCase(currentName)) {
            return "Choose a name different from your current character name.";
        }
        if (RESERVED_NAME.matcher(requestedName.toLowerCase(Locale.ROOT)).matches()) {
            return "That name is reserved for ForgeMS staff or system use.";
        }
        return null;
    }

    private static void usage(Character player) {
        player.dropMessage(5, "Usage: @rename <new-name>");
        player.dropMessage(5, "Confirmation: @rename <new-name> confirm");
    }

    private record PendingRename(String newName, Instant createdAt) {
    }
}

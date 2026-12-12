package client.command.commands.gm5;

import client.Character;
import client.Client;
import client.command.Command;
import net.server.Server;
import net.server.world.World;
import server.TimerManager;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Confirmation-backed controlled server shutdown for ForgeKeeper administrators. */
public final class ShutdownCommand extends Command {
    private static final Duration CONFIRMATION_WINDOW = Duration.ofMinutes(2);
    private static final long MAX_DELAY_MINUTES = 7L * 24L * 60L;
    private static final Map<Integer, PendingShutdown> PENDING = new ConcurrentHashMap<>();

    {
        setDescription("Schedule a confirmed server shutdown.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character actor = client.getPlayer();
        if (params.length < 1 || params.length > 2) {
            usage(actor);
            return;
        }

        Long delayMillis = parseDelay(params[0]);
        if (delayMillis == null) {
            actor.dropMessage(5, "Shutdown delay must be NOW or 1-10080 minutes.");
            return;
        }

        if (params.length == 1) {
            PENDING.put(actor.getId(), new PendingShutdown(delayMillis, Instant.now()));
            actor.dropMessage(5, "Shutdown is NOT scheduled yet.");
            actor.dropMessage(5, "Confirm within two minutes with: !shutdown " + params[0] + " confirm");
            return;
        }

        if (!"confirm".equalsIgnoreCase(params[1])) {
            usage(actor);
            return;
        }
        PendingShutdown pending = PENDING.remove(actor.getId());
        if (pending == null || pending.createdAt().plus(CONFIRMATION_WINDOW).isBefore(Instant.now())
                || pending.delayMillis() != delayMillis) {
            actor.dropMessage(5, "That shutdown confirmation is missing, changed, or expired.");
            return;
        }

        announce(delayMillis);
        TimerManager.getInstance().schedule(Server.getInstance().shutdown(false), Math.max(1L, delayMillis));
        actor.dropMessage(6, delayMillis <= 1
                ? "Confirmed: server shutdown is starting now."
                : "Confirmed: server shutdown has been scheduled.");
    }

    private static Long parseDelay(String value) {
        if ("now".equalsIgnoreCase(value)) {
            return 1L;
        }
        try {
            long minutes = Long.parseLong(value);
            if (minutes < 1 || minutes > MAX_DELAY_MINUTES) {
                return null;
            }
            return Duration.ofMinutes(minutes).toMillis();
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static void announce(long delayMillis) {
        String message = delayMillis <= 1
                ? "Server maintenance shutdown is starting now."
                : "Server maintenance shutdown is scheduled in " + formatDuration(delayMillis)
                + ". Please log out safely.";
        for (World world : Server.getInstance().getWorlds()) {
            for (Character character : world.getPlayerStorage().getAllCharacters()) {
                character.dropMessage(message);
            }
        }
    }

    private static String formatDuration(long delayMillis) {
        Duration duration = Duration.ofMillis(delayMillis);
        long days = duration.toDays();
        long hours = duration.minusDays(days).toHours();
        long minutes = duration.minusDays(days).minusHours(hours).toMinutes();
        StringBuilder value = new StringBuilder();
        if (days > 0) value.append(days).append(" day(s), ");
        if (hours > 0) value.append(hours).append(" hour(s), ");
        return value.append(minutes).append(" minute(s)").toString();
    }

    private static void usage(Character actor) {
        actor.dropMessage(5, "Usage: !shutdown <minutes|NOW>");
        actor.dropMessage(5, "Confirmation: !shutdown <minutes|NOW> confirm");
    }

    private record PendingShutdown(long delayMillis, Instant createdAt) {
    }
}

package server.console.service;

import client.Character;
import constants.id.MapId;
import database.moderation.ModerationHistoryDao;
import net.server.Server;
import net.server.world.World;
import server.console.ConsoleActivityService;
import server.console.ConsoleAuditService;
import server.console.ConsolePermissions;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;
import server.maps.MapleMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/** Permission-controlled online moderation adapter over current Character/Cosmic APIs. */
public final class ConsoleModerationService {
    private static final ConsoleModerationService INSTANCE = new ConsoleModerationService();
    private static final Logger log = LoggerFactory.getLogger(ConsoleModerationService.class);
    private final ModerationHistoryDao historyDao = new ModerationHistoryDao();
    private ConsoleModerationService() {}
    public static ConsoleModerationService getInstance() { return INSTANCE; }

    public ConsoleActionResult execute(ConsoleActor actor, int targetId, ModerationAction action, String reason, int jailMinutes) {
        if (!ConsolePermissions.canViewModeration(actor)) {
            return ConsoleActionResult.failure("The acting staff member cannot use moderation controls.");
        }
        if (action == null) {
            return ConsoleActionResult.failure("A moderation action is required.");
        }
        if (!allowed(actor, action)) {
            return ConsoleActionResult.failure("Your staff level cannot perform " + action.displayName + ".");
        }
        Character target = findOnline(targetId);
        if (target == null) return ConsoleActionResult.failure("The selected player is no longer online.");
        if (target.getId() == actor.characterId()) return ConsoleActionResult.failure("You cannot moderate your own acting character.");
        if (target.gmLevel() >= actor.gmLevel()) return ConsoleActionResult.failure("You cannot moderate staff of equal or higher rank.");

        String clean = sanitize(reason);
        if ((action == ModerationAction.WARN || action == ModerationAction.BAN || action == ModerationAction.NOTE)
                && clean.isBlank()) {
            return ConsoleActionResult.failure("A reason or note is required for this action.");
        }
        String result;
        switch (action) {
            case NOTE -> result = "RECORDED";
            case WARN -> { result = "APPLIED"; target.dropMessage(1, "[Staff Warning from " + actor.name() + "] " + clean); }
            case JAIL -> {
                if (jailMinutes < 1 || jailMinutes > 10_080) return ConsoleActionResult.failure("Jail time must be between 1 and 10080 minutes.");
                target.addJailExpirationTime(TimeUnit.MINUTES.toMillis(jailMinutes));
                if (target.getMapId() != MapId.JAIL) {
                    MapleMap jail = target.getClient().getChannelServer().getMapFactory().getMap(MapId.JAIL);
                    target.saveLocationOnWarp(); target.changeMap(jail, jail.getPortal(0));
                }
                target.dropMessage(1, "You were jailed by " + actor.name() + " for " + jailMinutes + " minute(s)."
                        + (clean.isBlank() ? "" : " Reason: " + clean));
                result = "APPLIED";
            }
            case UNJAIL -> { target.removeJailExpirationTime(); target.dropMessage(5, "You have been released from jail by " + actor.name() + "."); result = "APPLIED"; }
            case DISCONNECT -> { target.saveCharToDB(); result = "APPLIED"; }
            case BAN -> { target.ban(actor.name() + " banned " + target.getName() + " for " + clean); target.dropMessage(1, "You were banned by " + actor.name() + ". Reason: " + clean); target.saveCharToDB(); result = "APPLIED"; }
            default -> throw new IllegalStateException("Unhandled moderation action " + action);
        }

        String details = "action=" + action.name() + " reason=" + clean + (action == ModerationAction.JAIL ? " minutes=" + jailMinutes : "");
        ConsoleAuditService.getInstance().record(actor, "CONSOLE_MODERATION_" + action.name(), target, details);
        recordHistory(actor, target, action, clean, result, action == ModerationAction.JAIL ? jailMinutes : 0);
        ConsoleActivityService.getInstance().action(actor, action.displayName + " player " + target.getName() + ".");
        if (action == ModerationAction.BAN || action == ModerationAction.DISCONNECT) target.getClient().disconnect(false, false);
        return ConsoleActionResult.success(action.displayName + " completed for " + target.getName() + ".");
    }
    public List<ModerationHistoryEntry> recentHistory(int targetId, int limit) {
        try {
            return historyDao.findRecentForTarget(targetId, limit).stream()
                    .map(row -> new ModerationHistoryEntry(row.timestamp(), row.actorId(), row.actorName(),
                            row.actorGmLevel(), row.targetId(), row.targetName(), row.category(),
                            row.actionType(), row.reason(), row.result(), row.durationMinutes()))
                    .toList();
        } catch (RuntimeException exception) {
            log.warn("Moderation history unavailable for target {}", targetId, exception);
            return List.of();
        }
    }

    private void recordHistory(ConsoleActor actor, Character target, ModerationAction action,
                               String reason, String result, int durationMinutes) {
        try {
            historyDao.insert(new ModerationHistoryDao.ModerationRow(
                    0, Instant.now(), actor.characterId(), actor.name(), actor.gmLevel(),
                    target.getId(), target.getName(), action.category, action.name(),
                    reason, result, durationMinutes));
        } catch (RuntimeException exception) {
            log.error("Could not persist moderation history action={} target={}", action, target.getName(), exception);
            ConsoleActivityService.getInstance().warn("Moderation action applied, but durable case history is unavailable.");
        }
    }

    private static boolean allowed(ConsoleActor actor, ModerationAction action) {
        return switch (action) {
            case NOTE, WARN -> ConsolePermissions.canWarn(actor);
            case JAIL, UNJAIL, DISCONNECT -> ConsolePermissions.canJail(actor);
            case BAN -> ConsolePermissions.canBan(actor);
        };
    }

    private static String sanitize(String reason) {
        String clean = Objects.toString(reason, "").replace('\r', ' ').replace('\n', ' ').trim();
        return clean.length() > 500 ? clean.substring(0, 500) : clean;
    }

    private static Character findOnline(int characterId){for(World world:Server.getInstance().getWorlds()){Character character=world.getPlayerStorage().getCharacterById(characterId);if(character!=null&&character.isLoggedinWorld())return character;}return null;}
    public enum ModerationAction {
        NOTE("Note", "NOTE"), WARN("Warn", "WARNING"), JAIL("Jail", "PUNISHMENT"),
        UNJAIL("Unjail", "PUNISHMENT"), DISCONNECT("Disconnect", "SUPPORT"), BAN("Ban", "PUNISHMENT");
        private final String displayName;
        private final String category;
        ModerationAction(String displayName, String category) { this.displayName = displayName; this.category = category; }
        @Override public String toString() { return displayName; }
    }

    public record ModerationHistoryEntry(Instant timestamp, int actorId, String actorName, int actorGmLevel,
                                         int targetId, String targetName, String category, String actionType,
                                         String reason, String result, int durationMinutes) {}
}

package client.command.commands.gm2;

import client.Character;
import database.moderation.ModerationHistoryDao;
import net.server.Server;
import net.server.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.console.ConsoleAuditService;
import tools.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;

/** Shared, least-privilege lookup and audit helpers for ForgeMS staff commands. */
public final class StaffCommandSupport {
    private static final Logger log = LoggerFactory.getLogger(StaffCommandSupport.class);
    private static final Logger auditLog = LoggerFactory.getLogger("staff.audit");
    private static final ModerationHistoryDao MODERATION_HISTORY = new ModerationHistoryDao();

    private StaffCommandSupport() {
    }

    public static Character findOnlineCharacter(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        for (World world : Server.getInstance().getWorlds()) {
            Character character = world.getPlayerStorage().getCharacterByName(name);
            if (character != null && character.isLoggedinWorld()) {
                return character;
            }
        }
        return null;
    }

    public static StaffProfile findProfile(String name) {
        Character online = findOnlineCharacter(name);
        if (online != null) {
            return new StaffProfile(online.getId(), online.getName(), online.getLevel(),
                    online.getJob().getId(), online.getMapId(), online.getWorld(),
                    online.getClient().getChannel(), online.gmLevel(), true);
        }
        if (name == null || name.isBlank()) {
            return null;
        }
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT id, name, level, job, map, world, gm
                     FROM characters
                     WHERE LOWER(name) = LOWER(?)
                     ORDER BY id
                     LIMIT 1
                     """)) {
            statement.setString(1, name.trim());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                return new StaffProfile(result.getInt("id"), result.getString("name"),
                        result.getInt("level"), result.getInt("job"), result.getInt("map"),
                        result.getInt("world"), -1, result.getInt("gm"), false);
            }
        } catch (SQLException exception) {
            log.error("Failed to load staff-safe character profile for {}", name, exception);
            return null;
        }
    }

    public static boolean canActOn(Character actor, StaffProfile target) {
        return actor != null && target != null
                && actor.getId() != target.characterId()
                && target.gmLevel() < actor.gmLevel();
    }

    public static List<ModerationHistoryDao.ModerationRow> recentHistory(int targetId, int limit) {
        return MODERATION_HISTORY.findRecentForTarget(targetId, limit);
    }

    public static List<ModerationHistoryDao.ModerationRow> recentNotes(int targetId, int limit) {
        return MODERATION_HISTORY.findRecentForTarget(targetId, 100).stream()
                .filter(row -> "NOTE".equalsIgnoreCase(row.category())
                        || row.actionType().toUpperCase().contains("NOTE"))
                .limit(limit)
                .toList();
    }

    public static void recordNote(Character actor, StaffProfile target, String note) {
        MODERATION_HISTORY.insert(new ModerationHistoryDao.ModerationRow(
                0, Instant.now(), actor.getId(), actor.getName(), actor.gmLevel(),
                target.characterId(), target.name(), "NOTE", "STAFF_NOTE",
                sanitize(note), "RECORDED", 0));
        audit(actor, "STAFF_NOTE", findOnlineCharacter(target.name()),
                "targetId=" + target.characterId() + " note=" + sanitize(note));
    }

    public static void audit(Character actor, String action, Character target, String details) {
        try {
            ConsoleAuditService.getInstance().record(actor, action, target, sanitize(details));
        } catch (RuntimeException exception) {
            auditLog.info("action={} actor={} actorId={} actorGmLevel={} target={} targetId={} details={}",
                    action, actor.getName(), actor.getId(), actor.gmLevel(),
                    target == null ? "-" : target.getName(), target == null ? 0 : target.getId(),
                    sanitize(details));
            log.warn("Durable staff command audit was unavailable for action {}", action, exception);
        }
    }

    public static String sanitize(String text) {
        if (text == null) {
            return "";
        }
        String clean = text.replace('\r', ' ').replace('\n', ' ').trim();
        return clean.length() > 500 ? clean.substring(0, 500) : clean;
    }

    public record StaffProfile(int characterId, String name, int level, int jobId, int mapId,
                               int worldId, int channelId, int gmLevel, boolean online) {
    }
}

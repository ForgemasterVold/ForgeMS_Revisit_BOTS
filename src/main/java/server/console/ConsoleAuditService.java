package server.console;

import client.Character;
import database.admin.AdminLogDao;
import database.admin.AdminLogDao.AdminLogRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.console.model.ConsoleActor;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Authoritative console-action audit boundary. Entries are persisted to the
 * ForgeMS admin ledger, mirrored to staff.audit, and retained in a bounded live view.
 */
public final class ConsoleAuditService {
    private static final int MAX_IN_MEMORY_ENTRIES = 1_000;
    private static final Logger auditLog = LoggerFactory.getLogger("staff.audit");
    private static final ConsoleAuditService INSTANCE = new ConsoleAuditService();

    private final Deque<AuditEntry> entries = new ArrayDeque<>();
    private final AdminLogDao dao = new AdminLogDao();

    private ConsoleAuditService() {
    }

    public static ConsoleAuditService getInstance() {
        return INSTANCE;
    }

    public synchronized AuditEntry record(
            Character actor,
            String actionType,
            Character target,
            String details
    ) {
        if (actor == null) {
            throw new IllegalArgumentException("A console audit entry requires an acting staff member");
        }

        return record(new ConsoleActor(actor.getId(), actor.getName(), actor.gmLevel()), actionType, target, details);
    }

    public synchronized AuditEntry record(
            ConsoleActor actor,
            String actionType,
            Character target,
            String details
    ) {
        if (actor == null) {
            throw new IllegalArgumentException("A console audit entry requires an acting staff member");
        }

        AuditEntry entry = new AuditEntry(
                Instant.now(),
                actor.characterId(),
                actor.name(),
                actor.gmLevel(),
                sanitize(actionType),
                target == null ? 0 : target.getId(),
                target == null ? "" : target.getName(),
                sanitize(details));
        entries.addFirst(entry);
        while (entries.size() > MAX_IN_MEMORY_ENTRIES) {
            entries.removeLast();
        }

        auditLog.info("action={} actor={} actorId={} actorGmLevel={} target={} targetId={} details={}",
                entry.actionType(),
                entry.actorName(),
                entry.actorId(),
                entry.actorGmLevel(),
                entry.targetName().isBlank() ? "-" : entry.targetName(),
                entry.targetId(),
                entry.details());
        try {
            dao.insert(toRow(entry));
        } catch (RuntimeException exception) {
            auditLog.error("Failed to persist console audit entry action={} actor={}",
                    entry.actionType(), entry.actorName(), exception);
        }
        return entry;
    }

    public synchronized List<AuditEntry> recentEntries(int limit) {
        if (limit < 1 || limit > MAX_IN_MEMORY_ENTRIES) {
            throw new IllegalArgumentException("Audit limit must be between 1 and " + MAX_IN_MEMORY_ENTRIES);
        }
        try {
            List<AuditEntry> persisted = dao.findRecent(limit).stream()
                    .map(ConsoleAuditService::fromRow)
                    .toList();
            if (!persisted.isEmpty()) {
                return persisted;
            }
        } catch (RuntimeException exception) {
            auditLog.debug("Database Admin Log unavailable; using current in-memory entries", exception);
        }
        List<AuditEntry> result = new ArrayList<>(Math.min(limit, entries.size()));
        int count = 0;
        for (AuditEntry entry : entries) {
            if (count++ == limit) {
                break;
            }
            result.add(entry);
        }
        return List.copyOf(result);
    }

    public PersistenceStatus persistenceStatus() {
        return PersistenceStatus.DATABASE_LOGGER_AND_MEMORY;
    }

    private static AdminLogRow toRow(AuditEntry entry) {
        return new AdminLogRow(0, entry.timestamp(), entry.actorId(), entry.actorName(),
                entry.actorGmLevel(), entry.actionType(), entry.targetId(), entry.targetName(), entry.details());
    }

    private static AuditEntry fromRow(AdminLogRow row) {
        return new AuditEntry(row.timestamp(), row.actorId(), row.actorName(), row.actorGmLevel(),
                row.actionType(), row.targetId(), row.targetName(), row.details());
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.replace('\r', ' ').replace('\n', ' ').trim();
    }

    public enum PersistenceStatus {
        DATABASE_LOGGER_AND_MEMORY
    }

    public record AuditEntry(
            Instant timestamp,
            int actorId,
            String actorName,
            int actorGmLevel,
            String actionType,
            int targetId,
            String targetName,
            String details
    ) {
    }
}

package server.console.service;

import client.Character;
import database.event.EventWinnerDao;
import database.event.EventWinnerDao.EventRow;
import server.console.ConsoleActivityService;
import server.console.ConsoleAuditService;
import server.console.ConsolePermissions;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;

import java.time.Instant;
import java.util.List;

/** Database-backed ForgeMS event and winner history. */
public final class EventWinnerService {
    private static final EventWinnerService INSTANCE = new EventWinnerService();
    private final EventWinnerDao dao = new EventWinnerDao();

    private EventWinnerService() {
    }

    public static EventWinnerService getInstance() {
        return INSTANCE;
    }

    public PersistenceStatus persistenceStatus() {
        return PersistenceStatus.DATABASE;
    }

    public ConsoleActionResult recordEvent(Character actor, EventWinnerDraft draft) {
        if (actor == null) {
            return ConsoleActionResult.failure("The acting staff member is no longer online.");
        }
        return recordEvent(ConsoleActor.fromOnlineCharacter(actor), draft);
    }

    public ConsoleActionResult recordEvent(ConsoleActor actor, EventWinnerDraft draft) {
        if (!ConsolePermissions.canControlEvents(actor)) {
            return ConsoleActionResult.failure("The acting staff member cannot record event winners.");
        }
        if (draft == null || draft.winners().isEmpty()) {
            return ConsoleActionResult.failure("At least one event winner is required.");
        }
        if (draft.eventType().isBlank() || draft.eventType().length() > 128) {
            return ConsoleActionResult.failure("Event type must contain 1 to 128 characters.");
        }
        if (draft.winners().size() > 50 || draft.winners().stream().anyMatch(EventWinnerService::invalidWinner)) {
            return ConsoleActionResult.failure("Winner names must contain 1 to 64 characters (maximum 50 winners).");
        }
        if (draft.rewards().stream().anyMatch(reward -> reward.length() > 512)) {
            return ConsoleActionResult.failure("Each reward description must be 512 characters or fewer.");
        }
        try {
            EventRow row = new EventRow(0, Instant.now(), actor.characterId(), actor.name(),
                    draft.eventType(), draft.winners(), draft.rewards());
            dao.insert(row);
            ConsoleAuditService.getInstance().record(actor, "CONSOLE_EVENT_WINNERS_RECORDED", null,
                    "event=" + draft.eventType() + " winners=" + String.join(",", draft.winners()));
            ConsoleActivityService.getInstance().action(actor,
                    "recorded " + draft.winners().size() + " winner(s) for " + draft.eventType() + ".");
            return ConsoleActionResult.success("Winner entry recorded for " + draft.eventType() + ".");
        } catch (RuntimeException exception) {
            return ConsoleActionResult.failure("Winner entry could not be saved. See the server log.");
        }
    }

    public List<EventWinnerRecord> recentEvents(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("Winner history limit must be positive");
        }
        return dao.findRecent(limit).stream()
                .map(row -> new EventWinnerRecord(row.timestamp(), row.hostingGmId(), row.hostingGmName(),
                        row.eventType(), row.winners(), row.rewards()))
                .toList();
    }

    public enum PersistenceStatus {
        DATABASE
    }

    public record EventWinnerDraft(
            String eventType,
            List<String> winners,
            List<String> rewards
    ) {
        public EventWinnerDraft {
            eventType = eventType == null ? "" : eventType.trim();
            winners = winners == null ? List.of() : List.copyOf(winners);
            rewards = rewards == null ? List.of() : List.copyOf(rewards);
        }
    }

    public record EventWinnerRecord(
            Instant timestamp,
            int hostingGmId,
            String hostingGmName,
            String eventType,
            List<String> winners,
            List<String> rewards
    ) {
        public EventWinnerRecord {
            winners = List.copyOf(winners);
            rewards = List.copyOf(rewards);
        }
    }

    private static boolean invalidWinner(String winner) {
        return winner == null || winner.isBlank() || winner.length() > 64;
    }
}

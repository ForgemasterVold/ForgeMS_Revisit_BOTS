package server.console.service;

import client.Character;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.console.ConsoleActivityService;
import server.console.ConsoleAuditService;
import server.console.ConsolePermissions;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntConsumer;

/** Targeted, session-only chat observation. Observed chat is never persisted. */
public final class ChatObservationService {
    private static final Logger log = LoggerFactory.getLogger(ChatObservationService.class);
    private static final int MAX_MESSAGES_PER_OBSERVER = 500;
    private static final ChatObservationService INSTANCE = new ChatObservationService();

    private final Map<Integer, ObservationSession> sessions = new HashMap<>();
    private final List<IntConsumer> listeners = new CopyOnWriteArrayList<>();

    private ChatObservationService() {
    }

    public static ChatObservationService getInstance() {
        return INSTANCE;
    }

    public Availability availability() {
        return Availability.AVAILABLE;
    }

    public ConsoleActionResult startObservation(
            ConsoleActor actor,
            ObservationTarget target,
            Set<ChatCategory> categories
    ) {
        if (!ConsolePermissions.canObserveChat(actor)) {
            return ConsoleActionResult.failure("The acting staff member cannot observe chat.");
        }
        if (target == null || categories == null || categories.isEmpty()) {
            return ConsoleActionResult.failure("An observation target and at least one chat filter are required.");
        }
        ObservationSession session = new ObservationSession(target, EnumSet.copyOf(categories));
        synchronized (this) {
            sessions.put(actor.characterId(), session);
        }
        notifyChanged(actor.characterId());
        String description = target.description();
        ConsoleActivityService.getInstance().action(actor, "started observing " + description + ".");
        ConsoleAuditService.getInstance().record(actor, "CONSOLE_CHAT_OBSERVATION_STARTED", null,
                "target=" + description + " filters=" + session.categories);
        return ConsoleActionResult.success("Now observing " + description + ".");
    }

    public ConsoleActionResult stopObservation(ConsoleActor actor) {
        if (!ConsolePermissions.canObserveChat(actor)) {
            return ConsoleActionResult.failure("The acting staff member cannot observe chat.");
        }
        ObservationSession removed;
        synchronized (this) {
            removed = sessions.remove(actor.characterId());
        }
        if (removed == null) {
            return ConsoleActionResult.failure("This staff member has no active observation.");
        }
        notifyChanged(actor.characterId());
        ConsoleActivityService.getInstance().action(actor,
                "stopped observing " + removed.target.description() + ".");
        ConsoleAuditService.getInstance().record(actor, "CONSOLE_CHAT_OBSERVATION_STOPPED", null,
                "target=" + removed.target.description());
        return ConsoleActionResult.success("Chat observation stopped.");
    }

    public synchronized ObservationSnapshot snapshot(int actorCharacterId) {
        ObservationSession session = sessions.get(actorCharacterId);
        if (session == null) {
            return ObservationSnapshot.inactive();
        }
        return new ObservationSnapshot(true, session.target, Set.copyOf(session.categories),
                List.copyOf(new ArrayList<>(session.messages)));
    }

    public void observe(ChatCategory category, Character sender, String recipientName, String message) {
        if (category == null || sender == null || message == null) {
            return;
        }
        ObservedChat chat = new ObservedChat(
                Instant.now(), category, sender.getName(), recipientName == null ? "" : recipientName,
                sender.getClient().getChannel(), sender.getMapId(), sanitize(message));
        List<Integer> changedActors = new ArrayList<>();
        synchronized (this) {
            for (Map.Entry<Integer, ObservationSession> entry : sessions.entrySet()) {
                ObservationSession session = entry.getValue();
                if (session.categories.contains(category) && session.target.matches(chat)) {
                    session.messages.addLast(chat);
                    while (session.messages.size() > MAX_MESSAGES_PER_OBSERVER) {
                        session.messages.removeFirst();
                    }
                    changedActors.add(entry.getKey());
                }
            }
        }
        changedActors.forEach(this::notifyChanged);
    }

    public void addListener(IntConsumer listener) {
        if (listener != null) listeners.add(listener);
    }

    public void removeListener(IntConsumer listener) {
        listeners.remove(listener);
    }

    private void notifyChanged(int actorCharacterId) {
        for (IntConsumer listener : listeners) {
            try {
                listener.accept(actorCharacterId);
            } catch (RuntimeException exception) {
                log.warn("ForgeMS chat-observation listener failed", exception);
            }
        }
    }

    public enum Availability { AVAILABLE }
    public enum TargetType { PLAYER, MAP, CHANNEL }
    public enum ChatCategory { GENERAL, BUDDY, PARTY, SPOUSE, GUILD, ALLIANCE, WHISPER, PRIVATE_CHAT }

    public record ObservationTarget(TargetType type, int numericId, String playerName) {
        public ObservationTarget {
            if (type == null) throw new IllegalArgumentException("Observation target type is required");
            playerName = playerName == null ? "" : playerName.trim();
            if (type == TargetType.PLAYER && playerName.isBlank()) {
                throw new IllegalArgumentException("A player observation requires a player name");
            }
            if (type != TargetType.PLAYER && numericId < 0) {
                throw new IllegalArgumentException("Map and channel observations require a non-negative ID");
            }
        }

        boolean matches(ObservedChat chat) {
            return switch (type) {
                case PLAYER -> playerName.equalsIgnoreCase(chat.senderName())
                        || java.util.Arrays.stream(chat.recipientName().split(","))
                        .map(String::trim)
                        .anyMatch(playerName::equalsIgnoreCase);
                case MAP -> numericId == chat.mapId();
                case CHANNEL -> numericId == chat.channel();
            };
        }

        public String description() {
            return switch (type) {
                case PLAYER -> "player " + playerName;
                case MAP -> "map " + numericId;
                case CHANNEL -> "channel " + numericId;
            };
        }
    }

    public record ObservedChat(Instant timestamp, ChatCategory category, String senderName,
                               String recipientName, int channel, int mapId, String message) {}

    public record ObservationSnapshot(boolean active, ObservationTarget target,
                                      Set<ChatCategory> categories, List<ObservedChat> messages) {
        static ObservationSnapshot inactive() {
            return new ObservationSnapshot(false, null, Set.of(), List.of());
        }
    }

    public static Set<ChatCategory> allCategories() {
        return EnumSet.allOf(ChatCategory.class);
    }

    private static String sanitize(String message) {
        return message.replace('\r', ' ').replace('\n', ' ').trim();
    }

    private static final class ObservationSession {
        private final ObservationTarget target;
        private final Set<ChatCategory> categories;
        private final Deque<ObservedChat> messages = new ArrayDeque<>();

        private ObservationSession(ObservationTarget target, Set<ChatCategory> categories) {
            this.target = target;
            this.categories = categories;
        }
    }
}

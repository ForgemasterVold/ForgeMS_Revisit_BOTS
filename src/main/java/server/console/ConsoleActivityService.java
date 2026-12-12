package server.console;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.console.model.ConsoleActor;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Thread-safe, bounded live feed for meaningful Admin Console activity only. */
public final class ConsoleActivityService {
    public static final int DEFAULT_BUFFER_LIMIT = 2_000;
    private static final Logger log = LoggerFactory.getLogger(ConsoleActivityService.class);
    private static final ConsoleActivityService INSTANCE = new ConsoleActivityService(DEFAULT_BUFFER_LIMIT);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter
            .ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final int bufferLimit;
    private final Deque<ActivityEntry> entries = new ArrayDeque<>();
    private final CopyOnWriteArrayList<ActivityListener> listeners = new CopyOnWriteArrayList<>();

    public ConsoleActivityService(int bufferLimit) {
        if (bufferLimit < 1) {
            throw new IllegalArgumentException("Console activity buffer limit must be positive");
        }
        this.bufferLimit = bufferLimit;
    }

    public static ConsoleActivityService getInstance() {
        return INSTANCE;
    }

    public ActivityEntry info(String message) {
        return publish(ActivityLevel.INFO, "", message);
    }

    public ActivityEntry success(String message) {
        return publish(ActivityLevel.SUCCESS, "", message);
    }

    public ActivityEntry action(ConsoleActor actor, String message) {
        return publish(ActivityLevel.ACTION, actor == null ? "" : actor.name(), message);
    }

    public ActivityEntry action(String actorName, String message) {
        return publish(ActivityLevel.ACTION, actorName, message);
    }

    public ActivityEntry warn(String message) {
        return publish(ActivityLevel.WARN, "", message);
    }

    /** Records an actual server-side security signal for the Anti-Cheat activity view. */
    public ActivityEntry security(String message) {
        return publish(ActivityLevel.WARN, "", "[ANTI-CHEAT] " + sanitize(message));
    }

    public ActivityEntry error(String message) {
        return publish(ActivityLevel.ERROR, "", message);
    }

    public ActivityEntry error(String message, Throwable exception) {
        log.error("ForgeMS Admin Console activity error: {}", sanitize(message), exception);
        return error(message);
    }

    public synchronized List<ActivityEntry> entries() {
        return List.copyOf(new ArrayList<>(entries));
    }

    public synchronized int size() {
        return entries.size();
    }

    public int bufferLimit() {
        return bufferLimit;
    }

    public void clear() {
        synchronized (this) {
            entries.clear();
        }
        listeners.forEach(ActivityListener::onCleared);
    }

    public void addListener(ActivityListener listener) {
        if (listener != null) {
            listeners.addIfAbsent(listener);
        }
    }

    public void removeListener(ActivityListener listener) {
        listeners.remove(listener);
    }

    private ActivityEntry publish(ActivityLevel level, String actorName, String message) {
        ActivityEntry entry = new ActivityEntry(
                Instant.now(), level, sanitize(actorName), sanitize(message));
        boolean oldestRemoved;
        synchronized (this) {
            entries.addLast(entry);
            oldestRemoved = entries.size() > bufferLimit;
            if (oldestRemoved) {
                entries.removeFirst();
            }
        }
        for (ActivityListener listener : listeners) {
            listener.onEntry(entry, oldestRemoved);
        }
        return entry;
    }

    private static String sanitize(String value) {
        if (value == null) {
            return "";
        }
        String singleLine = value.replace('\r', ' ').replace('\n', ' ').trim();
        return singleLine.replaceAll(
                "(?i)(password|token|secret|authorization)\\s*[=:]\\s*\\S+",
                "$1=[REDACTED]");
    }

    public enum ActivityLevel {
        INFO,
        SUCCESS,
        ACTION,
        WARN,
        ERROR
    }

    public record ActivityEntry(
            Instant timestamp,
            ActivityLevel level,
            String actorName,
            String message
    ) {
        public String formattedLine() {
            String actorPrefix = actorName == null || actorName.isBlank() ? "" : actorName + " ";
            return "[" + TIME_FORMAT.format(timestamp) + "] [" + level + "] "
                    + actorPrefix + message;
        }
    }

    public interface ActivityListener {
        void onEntry(ActivityEntry entry, boolean oldestRemoved);

        void onCleared();
    }
}

package server.console;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Single background lane for console refreshes, database reads, and server actions. */
public final class ConsoleRefreshService implements AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(ConsoleRefreshService.class);

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "forgems-admin-console-refresh");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean started = new AtomicBoolean();

    public boolean start(Runnable refreshTask, long intervalSeconds) {
        if (intervalSeconds < 1) {
            throw new IllegalArgumentException("Console refresh interval must be positive");
        }
        if (started.compareAndSet(false, true)) {
            executor.scheduleWithFixedDelay(
                    () -> runSafely("automatic refresh", refreshTask),
                    0,
                    intervalSeconds,
                    TimeUnit.SECONDS);
            return true;
        }
        return false;
    }

    public void submit(String operation, Runnable task) {
        executor.execute(() -> runSafely(operation, task));
    }

    private static void runSafely(String operation, Runnable task) {
        try {
            task.run();
        } catch (RuntimeException exception) {
            log.error("ForgeMS admin console {} failed", operation, exception);
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}

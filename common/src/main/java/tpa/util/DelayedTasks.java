package tpa.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * The mod-wide daemon scheduler for delayed and repeating work.
 *
 * <p>Every task used to live on its own {@code Timer}, which allocates a fresh thread each time:
 * one pending teleport request held a thread for two minutes, and a delayed teleport held two more
 * until it resolved. Threads grew with the number of online players instead of staying constant.
 *
 * <p>Callers hand in a task that re-enters the server thread itself, usually through
 * {@code TpaMod.SERVER.execute}; nothing scheduled here may touch a world, a player or the
 * configuration directly.
 */
public final class DelayedTasks {

    private static final Logger LOGGER = LoggerFactory.getLogger("TPA DelayedTasks");

    private static final long NOTICE_INTERVAL_MILLIS = 30_000L;

    /**
     * Two threads rather than one: a repeating task that throws must not delay the tasks queued
     * behind it, and a scheduled executor only replaces a worker after the failed run returns.
     */
    private static final ScheduledExecutorService SCHEDULER =
            Executors.newScheduledThreadPool(
                    2,
                    runnable -> {
                        Thread thread = new Thread(runnable, "tpa-scheduled");
                        thread.setDaemon(true);
                        return thread;
                    });

    private static volatile long lastNoticeAt;

    private DelayedTasks() {}

    /** Runs {@code task} once after {@code delayMillis}; a negative delay runs it immediately. */
    public static ScheduledFuture<?> schedule(Runnable task, long delayMillis) {
        return SCHEDULER.schedule(guarded(task), Math.max(0L, delayMillis), TimeUnit.MILLISECONDS);
    }

    /** Runs {@code task} every {@code periodMillis}, the first run immediately. */
    public static ScheduledFuture<?> repeat(Runnable task, long periodMillis) {
        return SCHEDULER.scheduleAtFixedRate(
                guarded(task), 0L, Math.max(1L, periodMillis), TimeUnit.MILLISECONDS);
    }

    /**
     * Stops a task. A cancelled task never runs again, but a run already in progress is not
     * interrupted: it only submits work to the server thread, so letting it finish is harmless.
     */
    public static void cancel(ScheduledFuture<?> task) {
        if (task != null) {
            task.cancel(false);
        }
    }

    /**
     * Wraps a task so one failure cannot silently kill a repeating task for the rest of the server's
     * life. The notice is throttled, so a task failing twenty times a second still logs one line per
     * half minute instead of flooding the log.
     */
    private static Runnable guarded(Runnable task) {
        return () -> {
            try {
                task.run();
            } catch (RuntimeException exception) {
                long now = System.currentTimeMillis();
                if (now - lastNoticeAt >= NOTICE_INTERVAL_MILLIS) {
                    lastNoticeAt = now;
                    LOGGER.error(
                            "A scheduled TPA task failed; the same task may keep failing.",
                            exception);
                }
            }
        };
    }
}

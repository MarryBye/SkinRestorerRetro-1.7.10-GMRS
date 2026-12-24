package com.marrybye.skinrestorerretro.common;

import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.marrybye.skinrestorerretro.SkinRestorerRetro;

/** Background threads for network and disk work. Nothing here runs on the game threads. */
public final class Workers {

    private static final int THREADS = 4;
    private static final int[] RETRY_SECONDS = { 5, 30, 120 };
    private static final ScheduledThreadPoolExecutor POOL = createPool();

    /** Work that may fail for a while, for example without a connection. */
    public interface Task {

        void run() throws Exception;
    }

    private Workers() {}

    private static ScheduledThreadPoolExecutor createPool() {
        AtomicInteger counter = new AtomicInteger();
        ScheduledThreadPoolExecutor pool = new ScheduledThreadPoolExecutor(THREADS, runnable -> {
            Thread thread = new Thread(runnable, SkinRestorerRetro.NAME + " #" + counter.incrementAndGet());
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            return thread;
        });
        pool.setKeepAliveTime(30, TimeUnit.SECONDS);
        pool.allowCoreThreadTimeOut(true);
        return pool;
    }

    /** Runs the task, repeats it after a failure, and calls {@code onGiveUp} when every attempt failed. */
    public static void submit(String what, Task task, Runnable onGiveUp) {
        POOL.execute(() -> attempt(what, task, onGiveUp, 0));
    }

    private static void attempt(String what, Task task, Runnable onGiveUp, int failures) {
        try {
            task.run();
        } catch (Exception e) {
            if (failures < RETRY_SECONDS.length) {
                SkinRestorerRetro.debug("{} failed, will retry: {}", what, e.toString());
                POOL.schedule(
                    () -> attempt(what, task, onGiveUp, failures + 1),
                    RETRY_SECONDS[failures],
                    TimeUnit.SECONDS);
            } else {
                SkinRestorerRetro.LOG.warn("{} failed: {}", what, e.toString());
                onGiveUp.run();
            }
        }
    }
}

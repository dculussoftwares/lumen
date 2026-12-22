package com.softwares.bannari.whatstouch.utils;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Tiny replacement for AsyncTask: run work off the main thread, deliver the result on it. */
public final class Bg {
    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    /** Slow, low-value work (video frames) gets its own thread so it never delays keep or share. */
    private static final ExecutorService SLOW = Executors.newSingleThreadExecutor();
    /** Jobs of many minutes (backup), so they never take a slot others wait for. */
    private static final ExecutorService LONG = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Bg() {
    }

    public interface Work<T> {
        T run() throws Exception;
    }

    public interface Done<T> {
        void onDone(T result);
    }

    public static void run(Runnable r) {
        POOL.execute(() -> {
            try {
                r.run();
            } catch (RuntimeException e) {
                android.util.Log.w("Bg", "background task failed", e);
            }
        });
    }

    public static void post(Runnable r) {
        MAIN.post(r);
    }

    public static <T> void load(Work<T> work, Done<T> done) {
        load(POOL, work, done);
    }

    public static <T> void loadSlow(Work<T> work, Done<T> done) {
        load(SLOW, work, done);
    }

    public static <T> void loadLong(Work<T> work, Done<T> done) {
        load(LONG, work, done);
    }

    private static <T> void load(ExecutorService pool, Work<T> work, Done<T> done) {
        pool.execute(() -> {
            T result = null;
            try {
                result = work.run();
            } catch (Exception e) {
                android.util.Log.w("Bg", "background work failed", e);
            }
            final T r = result;
            MAIN.post(() -> done.onDone(r));
        });
    }
}

package com.softwares.bannari.whatstouch.tasks;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.softwares.bannari.whatstouch.data.LumenPrefs;

import java.util.concurrent.TimeUnit;

/** Schedules the background scan only while it has something to do. */
public final class BackgroundWork {
    private static final String NAME = "lumen_scan";

    private BackgroundWork() {
    }

    /** Call after launch and whenever auto-save or the alert is switched. */
    public static void sync(Context context) {
        Context app = context.getApplicationContext();
        LumenPrefs prefs = new LumenPrefs(app);
        WorkManager wm = WorkManager.getInstance(app);
        if (prefs.autoSave() || prefs.expiringAlert()) {
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP,
                    new PeriodicWorkRequest.Builder(ScanWorker.class, 15, TimeUnit.MINUTES)
                            .setConstraints(new Constraints.Builder().setRequiresStorageNotLow(true).build())
                            .build());
        } else {
            wm.cancelUniqueWork(NAME);
        }
    }

    /** Scan right now (used when a switch is turned on, so the person sees it work). */
    public static void scanNow(Context context) {
        WorkManager.getInstance(context.getApplicationContext()).enqueue(new OneTimeWorkRequest.Builder(ScanWorker.class).build());
    }
}

package com.softwares.bannari.whatstouch.tasks;

import androidx.work.OutOfQuotaPolicy;
import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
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
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE,
                    new PeriodicWorkRequest.Builder(ScanWorker.class, 15, TimeUnit.MINUTES)
                            .build());
        } else {
            wm.cancelUniqueWork(NAME);
        }
    }

    /** Scan right now (used when a switch is turned on, so the person sees it work). */
    public static void scanNow(Context context) {
        WorkManager.getInstance(context.getApplicationContext()).enqueueUniqueWork("lumen_scan_now",
                ExistingWorkPolicy.APPEND_OR_REPLACE, new OneTimeWorkRequest.Builder(ScanWorker.class).build());
    }

    /** Scan on a visit to the app; adds nothing while such a scan is still waiting or running. */
    public static void scanOnOpen(Context context) {
        WorkManager.getInstance(context.getApplicationContext()).enqueueUniqueWork("lumen_scan_open",
                ExistingWorkPolicy.KEEP, new OneTimeWorkRequest.Builder(ScanWorker.class).build());
    }

    /** Keeps the urgent statuses; a second tap while this is running adds nothing. */
    static void keepAll(Context context) {
        WorkManager.getInstance(context.getApplicationContext()).enqueueUniqueWork("lumen_keep_all",
                ExistingWorkPolicy.KEEP, new OneTimeWorkRequest.Builder(ScanWorker.class)
                        .setInputData(ScanWorker.keepAllInput())
                        // Someone tapped the button, so battery saver should not sit on it.
                        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST).build());
    }
}

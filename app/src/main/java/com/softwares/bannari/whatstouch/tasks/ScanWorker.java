package com.softwares.bannari.whatstouch.tasks;

import androidx.work.ForegroundInfo;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.firebase.crashlytics.FirebaseCrashlytics;

import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.KeepManager;
import com.softwares.bannari.whatstouch.data.KeptStore;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.notify.Notifications;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Runs in the background about every 15 minutes while auto-save or the expiring-soon alert is on:
 * copies new statuses (auto-save) and warns once per status when it is about to vanish.
 */
public class ScanWorker extends Worker {
    public static final String KEEP_ALL = "keep_all";
    private static final String TAG = "ScanWorker";
    private static final long MIN_ALERT_GAP_MS = 2L * 60 * 60 * 1000;

    public ScanWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static Data keepAllInput() {
        return new Data.Builder().putBoolean(KEEP_ALL, true).build();
    }

    @NonNull
    @Override
    public Result doWork() {
        // The periodic scan, "scan now" and "Keep all" must not copy at the same time.
        synchronized (ScanWorker.class) {
            return scan();
        }
    }

    /** Android 11 and older show a notification while urgent work runs. */
    @NonNull
    @Override
    public ForegroundInfo getForegroundInfo() {
        Context c = getApplicationContext();
        return new ForegroundInfo(Notifications.ID_WORKING,
                Notifications.working(c, R.string.working_keeping));
    }

    private Result scan() {
        Context c = getApplicationContext();
        LumenPrefs prefs = new LumenPrefs(c);
        boolean keepAll = getInputData().getBoolean(KEEP_ALL, false);
        try {
            List<StatusItem> all = StatusRepository.loadAll(c);
            long now = System.currentTimeMillis();

            if (prefs.autoSave() || keepAll) {
                List<StatusItem> fresh = new ArrayList<>();
                for (StatusItem item : all) {
                    if (!item.kept && (keepAll ? item.isUrgent(now) : true)) fresh.add(item);
                }
                if (keepAll) {
                    NotificationManagerCompat.from(c).cancel(Notifications.ID_EXPIRING);
                    if (!fresh.isEmpty()) {
                        KeepManager.Result r = KeepManager.keepAll(c, fresh, KeptStore.ORIGIN_MANUAL);
                        showKeepResult(c, r.kept, r.failed, r.noSpace);
                    }
                } else if (!fresh.isEmpty() && hasRoomFor(c, fresh)) {
                    KeepManager.Result r = KeepManager.keepAll(c, fresh, KeptStore.ORIGIN_AUTO);
                    if (r.kept > 0) prefs.addAway(r.kept, r.bytes);
                }
            }
            if (prefs.expiringAlert() && !keepAll) alertIfNeeded(c, prefs, all, now);
            prefs.setLastScan(now);
        } catch (Exception e) {
            Log.w(TAG, "scan failed", e);
            FirebaseCrashlytics.getInstance().recordException(e);
            if (!keepAll) return Result.retry();
            // The person is waiting for this one: say so and let them retry, instead of retrying unseen.
            showKeepResult(c, 0, -1, false);
            return Result.failure();
        }
        return Result.success();
    }

    /** Auto-save waits when the phone is nearly full; the alert does not need space. */
    private static boolean hasRoomFor(Context c, List<StatusItem> items) {
        long needed = 50L * 1024 * 1024;
        for (StatusItem item : items) needed += item.sizeBytes;
        return c.getFilesDir().getUsableSpace() > needed;
    }

    /** @param failed number of copies that failed, or -1 when the whole run failed */
    private void showKeepResult(Context c, int kept, int failed, boolean noSpace) {
        if (kept == 0 && failed == 0) return;
        Context text = Notifications.localized(c);
        String title;
        String body = null;
        PendingIntent tap;
        if (failed != 0) {
            title = failed > 0 ? text.getResources().getQuantityString(R.plurals.keep_result_failed, failed, failed)
                    : text.getString(R.string.keep_result_error);
            body = text.getString(noSpace ? R.string.studio_no_space : R.string.keep_result_retry);
            tap = keepAllIntent(c);
        } else {
            title = text.getResources().getQuantityString(R.plurals.keep_result_kept, kept, kept);
            tap = openIntent(c, MainActivity.TAB_KEPT, 2);
        }
        post(c, Notifications.ID_KEEP_RESULT, builder(c).setContentTitle(title).setContentText(body).setContentIntent(tap));
    }

    private void alertIfNeeded(Context c, LumenPrefs prefs, List<StatusItem> all, long now) {
        Set<String> urgent = new HashSet<>();
        Set<String> present = new HashSet<>();
        for (StatusItem item : all) {
            present.add(item.key());
            // Files older than a day can linger in the folder; they are not "about to vanish".
            if (!item.kept && item.isUrgent(now) && item.timeLeftMs(now) > 0) urgent.add(item.key());
        }
        if (urgent.isEmpty()) {
            NotificationManagerCompat.from(c).cancel(Notifications.ID_EXPIRING);
            return;
        }
        Set<String> alerted = prefs.alertedKeys();
        // Alert only for statuses not announced yet, and not too often.
        if (alerted.containsAll(urgent) || now - prefs.lastAlert() < MIN_ALERT_GAP_MS || !Notifications.canPost(c)) return;

        Context text = Notifications.localized(c);
        NotificationCompat.Builder b = builder(c)
                .setContentTitle(text.getResources().getQuantityString(R.plurals.alert_title, urgent.size(), urgent.size()))
                .setContentText(text.getString(R.string.alert_text))
                .setContentIntent(openIntent(c, MainActivity.TAB_TODAY, 0))
                .addAction(R.drawable.ic_bookmark, text.getString(R.string.alert_keep_all), keepAllIntent(c));
        if (post(c, Notifications.ID_EXPIRING, b)) {
            alerted.retainAll(present);
            alerted.addAll(urgent);
            prefs.setAlerted(alerted, now);
        }
    }

    private static NotificationCompat.Builder builder(Context c) {
        return new NotificationCompat.Builder(c, Notifications.CHANNEL_EXPIRING)
                .setSmallIcon(R.drawable.ic_stat_lumen)
                .setColor(0xFF2F9A3C)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true);
    }

    private static PendingIntent openIntent(Context c, int tab, int requestCode) {
        Intent open = new Intent(c, MainActivity.class)
                .putExtra(MainActivity.EXTRA_TAB, tab)
                .putExtra(MainActivity.EXTRA_FROM_NOTIFICATION, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, requestCode, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static PendingIntent keepAllIntent(Context c) {
        return PendingIntent.getBroadcast(c, 1, new Intent(c, KeepAllReceiver.class), PendingIntent.FLAG_IMMUTABLE);
    }

    private static boolean post(Context c, int id, NotificationCompat.Builder b) {
        if (!Notifications.canPost(c)) return false;
        Notifications.ensureChannels(c);
        try {
            NotificationManagerCompat.from(c).notify(id, b.build());
            return true;
        } catch (SecurityException e) {
            Log.w(TAG, "notifications not allowed", e);
            return false;
        }
    }
}

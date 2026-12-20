package com.softwares.bannari.whatstouch.tasks;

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

import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.KeepManager;
import com.softwares.bannari.whatstouch.data.KeptStore;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.notify.Notifications;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs in the background about every 15 minutes while auto-save or the expiring-soon alert is on:
 * copies new statuses (auto-save) and warns once when some are about to vanish.
 */
public class ScanWorker extends Worker {
    public static final String KEEP_ALL = "keep_all";
    private static final String TAG = "ScanWorker";

    public ScanWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static Data keepAllInput() {
        return new Data.Builder().putBoolean(KEEP_ALL, true).build();
    }

    @NonNull
    @Override
    public Result doWork() {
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
                if (!fresh.isEmpty()) {
                    KeepManager.Result r = KeepManager.keepAll(c, fresh, keepAll ? KeptStore.ORIGIN_MANUAL : KeptStore.ORIGIN_AUTO);
                    if (!keepAll && r.kept > 0) prefs.addAway(r.kept, r.bytes);
                    if (keepAll) NotificationManagerCompat.from(c).cancel(Notifications.ID_EXPIRING);
                }
            }
            if (prefs.expiringAlert() && !keepAll) alertIfNeeded(c, prefs, all, now);
            prefs.setLastScan(now);
        } catch (Exception e) {
            Log.w(TAG, "scan failed", e);
            return Result.retry();
        }
        return Result.success();
    }

    private void alertIfNeeded(Context c, LumenPrefs prefs, List<StatusItem> all, long now) {
        int urgent = 0;
        long soonest = Long.MAX_VALUE;
        for (StatusItem item : all) {
            if (item.kept || !item.isUrgent(now)) continue;
            urgent++;
            soonest = Math.min(soonest, item.expiresAtMs());
        }
        if (urgent == 0) {
            NotificationManagerCompat.from(c).cancel(Notifications.ID_EXPIRING);
            return;
        }
        // One alert per batch: if the soonest status is the one we already warned about, stay quiet.
        if (Math.abs(prefs.alertedFor() - soonest) < 60_000L || !Notifications.canPost(c)) return;

        Notifications.ensureChannels(c);
        Intent open = new Intent(c, MainActivity.class)
                .putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_TODAY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent keepPi = PendingIntent.getBroadcast(c, 1, new Intent(c, KeepAllReceiver.class), PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(c, Notifications.CHANNEL_EXPIRING)
                .setSmallIcon(R.drawable.ic_stat_lumen)
                .setColor(0xFF2F9A3C)
                .setContentTitle(c.getResources().getQuantityString(R.plurals.alert_title, urgent, urgent))
                .setContentText(c.getString(R.string.alert_text))
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .addAction(R.drawable.ic_bookmark, c.getString(R.string.alert_keep_all), keepPi);
        try {
            NotificationManagerCompat.from(c).notify(Notifications.ID_EXPIRING, b.build());
            prefs.setAlertedFor(soonest);
        } catch (SecurityException e) {
            Log.w(TAG, "notifications not allowed", e);
        }
    }
}

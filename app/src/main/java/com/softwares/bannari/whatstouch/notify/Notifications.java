package com.softwares.bannari.whatstouch.notify;

import androidx.core.app.NotificationCompat;
import android.app.Notification;
import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.softwares.bannari.whatstouch.R;


public final class Notifications {
    public static final String CHANNEL_EXPIRING = "expiring_soon";
    public static final String CHANNEL_AUTOSAVE = "auto_save";
    public static final int ID_EXPIRING = 301;
    public static final String CHANNEL_WORKING = "working";
    public static final int ID_WORKING = 303;
    /** Result of the "Keep all" button. */
    public static final int ID_KEEP_RESULT = 302;

    private Notifications() {
    }

    /** The background scan and channel names must use the language chosen in the app, not the phone's. */
    public static Context localized(Context context) {
        return ContextCompat.getContextForLanguage(context);
    }

    public static void ensureChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;
        Context text = localized(context);
        NotificationChannel expiring = new NotificationChannel(CHANNEL_EXPIRING,
                text.getString(R.string.channel_expiring), NotificationManager.IMPORTANCE_DEFAULT);
        expiring.setDescription(text.getString(R.string.channel_expiring_desc));
        nm.createNotificationChannel(expiring);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL_WORKING,
                text.getString(R.string.channel_working), NotificationManager.IMPORTANCE_LOW));
        // Auto-save never posted anything; drop the empty channel older builds created.
        nm.deleteNotificationChannel(CHANNEL_AUTOSAVE);
    }

    /** The quiet notification shown while Lumen is busy copying or cutting. */
    public static Notification working(Context context, int title) {
        ensureChannels(context);
        return new NotificationCompat.Builder(context, CHANNEL_WORKING)
                .setSmallIcon(R.drawable.ic_bookmark)
                .setContentTitle(localized(context).getString(title))
                .setProgress(0, 0, true)
                .setOngoing(true)
                .build();
    }

    /** False until the person allows notifications (Android 13+), or when the alert's channel is off. */
    public static boolean canPost(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true;
        NotificationChannel channel = NotificationManagerCompat.from(context).getNotificationChannel(CHANNEL_EXPIRING);
        return channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }
}

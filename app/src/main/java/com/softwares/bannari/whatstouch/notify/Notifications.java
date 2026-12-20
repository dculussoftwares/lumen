package com.softwares.bannari.whatstouch.notify;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

import com.softwares.bannari.whatstouch.R;

public final class Notifications {
    public static final String CHANNEL_EXPIRING = "expiring_soon";
    public static final String CHANNEL_AUTOSAVE = "auto_save";
    public static final int ID_EXPIRING = 301;

    private Notifications() {
    }

    public static void ensureChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel expiring = new NotificationChannel(CHANNEL_EXPIRING,
                context.getString(R.string.channel_expiring), NotificationManager.IMPORTANCE_DEFAULT);
        expiring.setDescription(context.getString(R.string.channel_expiring_desc));
        nm.createNotificationChannel(expiring);
        NotificationChannel auto = new NotificationChannel(CHANNEL_AUTOSAVE,
                context.getString(R.string.channel_auto_save), NotificationManager.IMPORTANCE_LOW);
        auto.setDescription(context.getString(R.string.channel_auto_save_desc));
        nm.createNotificationChannel(auto);
    }

    /** False on Android 13+ until the person allows notifications. */
    public static boolean canPost(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled();
    }
}

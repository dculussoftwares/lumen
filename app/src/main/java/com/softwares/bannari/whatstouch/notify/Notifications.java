package com.softwares.bannari.whatstouch.notify;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;

import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.LumenPrefs;

import java.util.Locale;

public final class Notifications {
    public static final String CHANNEL_EXPIRING = "expiring_soon";
    public static final String CHANNEL_AUTOSAVE = "auto_save";
    public static final int ID_EXPIRING = 301;
    /** Result of the "Keep all" button. */
    public static final int ID_KEEP_RESULT = 302;

    private Notifications() {
    }

    /** The background scan and channel names must use the language chosen in the app, not the phone's. */
    public static Context localized(Context context) {
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(new Locale(new LumenPrefs(context).language()));
        return context.createConfigurationContext(config);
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
        // Auto-save never posted anything; drop the empty channel older builds created.
        nm.deleteNotificationChannel(CHANNEL_AUTOSAVE);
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

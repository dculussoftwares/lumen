package com.softwares.bannari.whatstouch.tasks;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.notify.Notifications;

/**
 * Does no work itself: while it runs, Android keeps Lumen alive, so a long cut, save or backup carries
 * on when the person switches to another app.
 */
public class CutService extends Service {
    private static final String TAG = "CutService";

    private static final String EXTRA_TITLE = "title";
    /** Jobs that need protection now (a cut and a backup can overlap). Main thread only. */
    private static int jobs;

    /**
     * Call on the main thread while the app is on screen, and {@link #end} once for each call. If Android
     * refuses, the job still runs, just unprotected.
     */
    public static void begin(@NonNull Context context, @StringRes int title) {
        jobs++;
        try {
            // Not startForegroundService: a cut can end before the service starts, which that call does not allow.
            context.startService(new Intent(context, CutService.class).putExtra(EXTRA_TITLE, title));
        } catch (RuntimeException e) {
            Log.w(TAG, "not started", e);
        }
    }

    public static void end(@NonNull Context context) {
        if (--jobs > 0) return;
        context.stopService(new Intent(context, CutService.class));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            int title = intent == null ? R.string.working_cutting : intent.getIntExtra(EXTRA_TITLE, R.string.working_cutting);
            Notification working = Notifications.working(this, title);
            // Called directly: AndroidX's ServiceCompat drops the Android 15 media type, and the start is refused.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && title == R.string.working_cutting) {
                startForeground(Notifications.ID_WORKING, working, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(Notifications.ID_WORKING, working, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(Notifications.ID_WORKING, working);
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "could not go to the foreground", e);
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    /** Android 15 limits how long this may run; give up the protection rather than crash. */
    @Override
    public void onTimeout(int startId, int fgsType) {
        stopSelf();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

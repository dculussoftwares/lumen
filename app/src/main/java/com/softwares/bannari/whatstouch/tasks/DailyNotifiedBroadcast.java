package com.softwares.bannari.whatstouch.tasks;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Kept only so an alarm scheduled by an older version has somewhere to land. It no longer shows
 * anything: it removes the old repeating alarm. The expiring-soon alert is in {@link ScanWorker}.
 */
public class DailyNotifiedBroadcast extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            am.cancel(PendingIntent.getBroadcast(context, 0, new Intent(context, DailyNotifiedBroadcast.class),
                    PendingIntent.FLAG_IMMUTABLE));
        }
    }
}

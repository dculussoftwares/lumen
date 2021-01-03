package com.softwares.bannari.whatstouch.tasks;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.softwares.bannari.whatstouch.R;

public class DailyNotifiedBroadcast extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(context, "dailyNotify")
                .setSmallIcon(R.drawable.nav_house)
                .setContentTitle(context.getString(R.string.daily_notifi_title))
                .setContentText(context.getString(R.string.daily_notifi_title))
                .setPriority(NotificationCompat.PRIORITY_HIGH);
        NotificationManagerCompat notificationManager= NotificationManagerCompat.from(context);
        notificationManager.notify(200,notificationBuilder.build());
    }
}

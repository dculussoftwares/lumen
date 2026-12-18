package com.softwares.bannari.whatstouch.tasks;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;

public class DailyNotifiedBroadcast extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Bitmap myBitmap = BitmapFactory.decodeResource(context.getResources(),
                R.drawable.in_ads_today);

        Intent resultIntent = new Intent(context, MainActivity.class);
        resultIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent mainActivityPendingIntent = PendingIntent.getActivity(context, 0, resultIntent, PendingIntent.FLAG_IMMUTABLE);



        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(context, "dailyNotify")
                .setSmallIcon(R.drawable.touch)
                .setContentTitle(context.getString(R.string.daily_notifi_title))
                .setContentText(context.getString(R.string.daily_notifi_descrpi))
                .setLargeIcon(myBitmap)
                .setStyle(new NotificationCompat.BigPictureStyle()
                        .bigPicture(myBitmap)
                        .bigLargeIcon((Bitmap) null))
                .setContentIntent(mainActivityPendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        // POST_NOTIFICATIONS is a runtime permission on Android 13+; skip silently if not granted.
        if (!notificationManager.areNotificationsEnabled()) {
            return;
        }
        try {
            notificationManager.notify(200, notificationBuilder.build());
        } catch (SecurityException ignored) {
            // POST_NOTIFICATIONS revoked.
        }
    }
}

package com.softwares.bannari.whatstouch.tasks;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The "Keep all" button on the expiring-soon notification. */
public class KeepAllReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        BackgroundWork.keepAll(context);
    }
}

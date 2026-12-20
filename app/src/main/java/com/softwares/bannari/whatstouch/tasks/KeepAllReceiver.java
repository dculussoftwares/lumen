package com.softwares.bannari.whatstouch.tasks;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

/** The "Keep all" button on the expiring-soon notification. */
public class KeepAllReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        WorkManager.getInstance(context).enqueue(new OneTimeWorkRequest.Builder(ScanWorker.class)
                .setInputData(ScanWorker.keepAllInput()).build());
    }
}

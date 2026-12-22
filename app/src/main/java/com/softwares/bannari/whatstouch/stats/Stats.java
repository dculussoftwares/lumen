package com.softwares.bannari.whatstouch.stats;

import android.content.Context;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.BuildConfig;
import com.softwares.bannari.whatstouch.tasks.StatsWorker;

/**
 * Usage statistics: Google Analytics (Firebase) and our own OpenPanel at analytics.dculus.com, project `lumen`.
 * OpenPanel gets which screen was opened, the app and Android version, and nothing that is stored on the phone or
 * identifies it: there is no install id, so it can only count visits per day.
 */
public final class Stats {
    private static final String TAG = "lumen_stats";

    private Stats() {
    }

    /** To Google Analytics and OpenPanel. {@code gaEvent} keeps the name its reports already use. */
    public static void log(Context context, String gaEvent, Bundle gaParams, String event, @Nullable String value) {
        FirebaseAnalytics.getInstance(context).logEvent(gaEvent, gaParams);
        send(context, event, value);
    }

    /** To OpenPanel only. */
    public static void send(Context context, String event, @Nullable String value) {
        // Only builds made for a release tag report, so local and CI runs are not counted.
        if (!BuildConfig.SEND_STATS) return;
        String body = StatsPayload.track(event, value, BuildConfig.VERSION_NAME, System.currentTimeMillis());
        // WorkManager keeps the event while the phone is offline.
        WorkManager.getInstance(context.getApplicationContext()).enqueue(
                new OneTimeWorkRequest.Builder(StatsWorker.class)
                        .addTag(TAG)
                        .setInputData(new Data.Builder().putString(StatsWorker.BODY, body).build())
                        .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                        .build());
    }

    /** Names the app, so OpenPanel does not take it for a browser or a bot, and gives it the Android version. */
    public static String userAgent() {
        return "Lumen/" + BuildConfig.VERSION_NAME + " (Linux; Android " + Build.VERSION.RELEASE + ")";
    }
}

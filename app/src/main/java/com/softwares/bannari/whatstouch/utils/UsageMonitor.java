package com.softwares.bannari.whatstouch.utils;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Process;
import android.provider.Settings;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.softwares.bannari.whatstouch.models.AppItem;

import java.util.Locale;
import java.util.Map;

/**
 * Replacement for the discontinued "the.bot.box:appusagemonitor" library, backed by {@link UsageStatsManager}.
 */
public final class UsageMonitor {

    private UsageMonitor() {
    }

    public static boolean hasUsagePermission(Context context) {
        AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
        int mode;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            mode = appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.getPackageName());
        } else {
            mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.getPackageName());
        }
        if (mode == AppOpsManager.MODE_DEFAULT) {
            return context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED;
        }
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    public static void requestUsagePermission(Context context) {
        Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    /**
     * Returns today's usage for the given package, or null if it is not installed or has no usage data.
     */
    @Nullable
    public static AppItem getTodayUsage(Context context, String packageName) {
        UsageStatsManager usageStatsManager = (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
        if (usageStatsManager == null) {
            return null;
        }
        long[] range = AppUtil.getTodayRange();
        Map<String, UsageStats> stats = usageStatsManager.queryAndAggregateUsageStats(range[0], range[1]);
        UsageStats usageStats = stats.get(packageName);
        if (usageStats == null) {
            return null;
        }

        PackageManager packageManager = context.getPackageManager();
        String label;
        try {
            ApplicationInfo applicationInfo = packageManager.getApplicationInfo(packageName, 0);
            label = packageManager.getApplicationLabel(applicationInfo).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }

        int launchCount = 0;
        UsageEvents events = usageStatsManager.queryEvents(range[0], range[1]);
        UsageEvents.Event event = new UsageEvents.Event();
        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            if (packageName.equals(event.getPackageName()) && event.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) {
                launchCount++;
            }
        }

        AppItem appItem = new AppItem();
        appItem.mName = label;
        appItem.mPackageName = packageName;
        appItem.mEventTime = usageStats.getLastTimeUsed();
        appItem.mUsageTime = usageStats.getTotalTimeInForeground();
        appItem.mCount = launchCount;
        return appItem;
    }

    @Nullable
    public static Drawable getPackageIcon(Context context, String packageName, @DrawableRes int fallback) {
        try {
            return context.getPackageManager().getApplicationIcon(packageName);
        } catch (PackageManager.NameNotFoundException e) {
            return ContextCompat.getDrawable(context, fallback);
        }
    }

    public static String humanReadableByteCount(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        char prefix = "KMGTPE".charAt(exp - 1);
        return String.format(Locale.getDefault(), "%.1f %sB", bytes / Math.pow(1024, exp), prefix);
    }
}

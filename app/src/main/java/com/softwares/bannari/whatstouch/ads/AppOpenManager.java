package com.softwares.bannari.whatstouch.ads;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.appopen.AppOpenAd;
import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.utils.AppUtil;

import java.util.Date;

public class AppOpenManager implements DefaultLifecycleObserver, Application.ActivityLifecycleCallbacks {
    private static final String LOG_TAG = "AppOpenManager";

    private static String AD_UNIT_ID;
    private AppOpenAd appOpenAd = null;
    private long loadTime = 0;
    private Activity currentActivity;

    private final MyApplication myApplication;
    private static boolean isShowingAd = false;
    private static boolean skipNext = false;
    private boolean isLoading = false;
    private int sessions = 0;

    /** No ad in the first visits, and at most one every few hours after that. */
    private static final int FREE_SESSIONS = 3;
    private static final long MIN_AD_GAP_MS = 4L * 60 * 60 * 1000;

    /**
     * The next return to the app is the end of something the person was doing (picker, share,
     * settings, notification, ad tap): no ad for that one.
     */
    public static void skipNext() {
        skipNext = true;
    }

    public AppOpenManager(MyApplication myApplication) {
        this.myApplication = myApplication;
        if (AppUtil.isDebug()) {
            AD_UNIT_ID = myApplication.getString(R.string.ads_app_open_test_id);
        } else {
            AD_UNIT_ID = myApplication.getString(R.string.ads_open_screen_ads);
        }
        this.myApplication.registerActivityLifecycleCallbacks(this);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        sessions = new LumenPrefs(myApplication).countSession(System.currentTimeMillis());
        // Posted so that a notification tap (onNewIntent) is handled before we decide.
        new Handler(Looper.getMainLooper()).post(() -> {
            boolean skip = skipNext;
            skipNext = false;
            if (skip) fetchAd();
            else showAdIfAvailable();
        });
        Log.d(LOG_TAG, "onStart");
    }


    public void showAdIfAvailable() {

        // Only over the home tabs (never the viewer, Select, Folders, onboarding or Long video), and only with consent.
        final Activity activity = currentActivity;
        if (!(activity instanceof MainActivity) || activity.isFinishing() || activity.isDestroyed()
                || !((MainActivity) activity).allowsAppOpenAd()
                || !MyApplication.isAdsReady()) {
            fetchAd();
            return;
        }
        final LumenPrefs prefs = new LumenPrefs(myApplication);
        if (sessions <= FREE_SESSIONS || System.currentTimeMillis() - prefs.appOpenAdAt() < MIN_AD_GAP_MS) {
            fetchAd();
            return;
        }
        if (!isShowingAd && isAdAvailable()) {
            Log.d(LOG_TAG, "Will show ad.");

            FullScreenContentCallback fullScreenContentCallback =
                    new FullScreenContentCallback() {
                        @Override
                        public void onAdDismissedFullScreenContent() {
                            // Set the reference to null so isAdAvailable() returns false.
                            AppOpenManager.this.appOpenAd = null;
                            isShowingAd = false;
                            fetchAd();
                        }

                        @Override
                        public void onAdFailedToShowFullScreenContent(@NonNull AdError adError) {
                            AppOpenManager.this.appOpenAd = null;
                            isShowingAd = false;
                            fetchAd();
                        }

                        @Override
                        public void onAdShowedFullScreenContent() {
                            isShowingAd = true;
                            prefs.setAppOpenAdAt(System.currentTimeMillis());
                        }

                        @Override
                        public void onAdClicked() {
                            skipNext();
                        }
                    };

            appOpenAd.setFullScreenContentCallback(fullScreenContentCallback);
            appOpenAd.show(activity);

        } else {
            Log.d(LOG_TAG, "Can not show ad.");
            fetchAd();
        }
    }


    /**
     * Request an ad
     */
    public void fetchAd() {
        // We will implement this below.

        if (isLoading || isAdAvailable() || !MyApplication.isAdsReady()) {
            return;
        }

        // Handle the error.
        AppOpenAd.AppOpenAdLoadCallback loadCallback = new AppOpenAd.AppOpenAdLoadCallback() {


            @Override
            public void onAdLoaded(@NonNull AppOpenAd ad) {
                isLoading = false;
                AppOpenManager.this.appOpenAd = ad;
                AppOpenManager.this.loadTime = (new Date()).getTime();
            }


            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                isLoading = false;
            }

        };
        AdRequest request = getAdRequest();
        isLoading = true;
        AppOpenAd.load(myApplication, AD_UNIT_ID, request, loadCallback);
    }

    private AdRequest getAdRequest() {
        return new AdRequest.Builder().build();
    }


    /** Drops the cached ad, after the consent choice changed. */
    void clear() {
        appOpenAd = null;
    }

    public boolean isAdAvailable() {

        return appOpenAd != null && wasLoadTimeLessThanNHoursAgo(4);
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {

    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        currentActivity = activity;
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        currentActivity = activity;
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {

    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {

    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {

    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
        if (currentActivity == activity) currentActivity = null;
    }

    private boolean wasLoadTimeLessThanNHoursAgo(long numHours) {
        long dateDifference = (new Date()).getTime() - this.loadTime;
        long numMilliSecondsPerHour = 3600000;
        return (dateDifference < (numMilliSecondsPerHour * numHours));
    }
}
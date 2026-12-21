package com.softwares.bannari.whatstouch.ads;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.gms.ads.MobileAds;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.FormError;
import com.google.android.ump.UserMessagingPlatform;

import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicBoolean;

public class MyApplication extends Application {

    private static volatile boolean adsReady = false;
    private final AtomicBoolean mobileAdsInitStarted = new AtomicBoolean(false);
    private final AtomicBoolean consentRequested = new AtomicBoolean(false);
    private AppOpenManager appOpenManager;
    private WeakReference<Activity> latestActivity = new WeakReference<>(null);

    /** True once UMP consent (if required) allows ad requests and the Ads SDK is initialising. */
    public static boolean isAdsReady() {
        return adsReady;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        com.softwares.bannari.whatstouch.helpers.ThemeHelper.applyTheme(
                new com.softwares.bannari.whatstouch.data.LumenPrefs(this).theme());
        appOpenManager = new AppOpenManager(this);
        registerActivityLifecycleCallbacks(new SimpleCallbacks() {
            @Override
            public void onActivityStarted(@NonNull Activity activity) {
                if (!isOwnActivity(activity)) {
                    return;
                }
                applyEdgeToEdge(activity);
                requestConsent(activity);
            }
        });
    }

    private static boolean isOwnActivity(Activity activity) {
        return activity.getClass().getName().startsWith("com.softwares.bannari.whatstouch");
    }

    /**
     * Android 15+ forces edge-to-edge; older versions are switched to it too, so one layout serves all
     * and the status bar takes the screen's own colour. Pad the content root by system bars, cutout and
     * keyboard so toolbars / bottom nav / content are never drawn under them.
     */
    private static void applyEdgeToEdge(Activity activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        View content = activity.findViewById(android.R.id.content);
        if (content == null || content.getTag(com.softwares.bannari.whatstouch.R.id.tag_insets_applied) != null) {
            return;
        }
        if (activity instanceof com.softwares.bannari.whatstouch.helpers.HandlesInsets) {
            applyBarAppearance(activity);
            return;
        }
        content.setTag(com.softwares.bannari.whatstouch.R.id.tag_insets_applied, Boolean.TRUE);
        final int l = content.getPaddingLeft(), t = content.getPaddingTop(),
                r = content.getPaddingRight(), b = content.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, windowInsets) -> {
            Insets i = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(l + i.left, t + i.top, r + i.right, b + Math.max(i.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(content);

        applyBarAppearance(activity);
    }

    /** Bars are transparent; pick icon contrast from the current night mode. */
    private static void applyBarAppearance(Activity activity) {
        boolean night = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        boolean dark = night || activity instanceof com.softwares.bannari.whatstouch.helpers.DarkScreen;
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(
                activity.getWindow(), activity.getWindow().getDecorView());
        c.setAppearanceLightStatusBars(!dark);
        c.setAppearanceLightNavigationBars(!dark);
    }

    private void requestConsent(Activity activity) {
        latestActivity = new WeakReference<>(activity);
        final ConsentInformation info = UserMessagingPlatform.getConsentInformation(this);
        if (consentRequested.compareAndSet(false, true)) {
            ConsentRequestParameters params = new ConsentRequestParameters.Builder().build();
            info.requestConsentInfoUpdate(activity, params,
                    () -> {
                        // The screen that asked may be gone by now (welcome screen): use the current one.
                        Activity current = latestActivity.get();
                        if (current == null || current.isFinishing() || current.isDestroyed()) {
                            consentRequested.set(false);
                            return;
                        }
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(current,
                                formError -> onConsentDone(info, formError));
                    },
                    requestError -> onConsentDone(info, requestError));
        }
        // Consent obtained in a previous session.
        initAdsIfAllowed(info);
    }

    private void onConsentDone(ConsentInformation info, @Nullable FormError error) {
        // canRequestAds() is the source of truth. After an error with no usable consent, try again on the next screen.
        if (error != null && !info.canRequestAds()) consentRequested.set(false);
        initAdsIfAllowed(info);
    }

    /** True where the law requires a way to change the ad consent choice (UMP). */
    public static boolean privacyOptionsRequired(Context context) {
        return UserMessagingPlatform.getConsentInformation(context).getPrivacyOptionsRequirementStatus()
                == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
    }

    public void showPrivacyOptions(Activity activity, Runnable onError) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity, formError -> {
            if (formError != null) {
                onError.run();
                return;
            }
            // The choice may have changed: forget the cached ad and ask again only if still allowed.
            appOpenManager.clear();
            ConsentInformation info = UserMessagingPlatform.getConsentInformation(this);
            adsReady = info.canRequestAds() && mobileAdsInitStarted.get();
            initAdsIfAllowed(info);
            appOpenManager.fetchAd();
        });
    }

    private void initAdsIfAllowed(ConsentInformation info) {
        if (!info.canRequestAds()) return;
        if (!mobileAdsInitStarted.compareAndSet(false, true)) {
            adsReady = true;
            return;
        }
        adsReady = true;
        new Thread(() -> MobileAds.initialize(this, status -> {
            if (appOpenManager != null) {
                appOpenManager.fetchAd();
            }
        })).start();
    }

    private static class SimpleCallbacks implements ActivityLifecycleCallbacks {
        @Override public void onActivityCreated(@NonNull Activity a, @Nullable Bundle b) { }
        @Override public void onActivityStarted(@NonNull Activity a) { }
        @Override public void onActivityResumed(@NonNull Activity a) { }
        @Override public void onActivityPaused(@NonNull Activity a) { }
        @Override public void onActivityStopped(@NonNull Activity a) { }
        @Override public void onActivitySaveInstanceState(@NonNull Activity a, @NonNull Bundle b) { }
        @Override public void onActivityDestroyed(@NonNull Activity a) { }
    }
}

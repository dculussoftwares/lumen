package com.softwares.bannari.whatstouch.ui;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.nativead.NativeAd;
import com.softwares.bannari.whatstouch.BuildConfig;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.ads.AppOpenManager;
import com.softwares.bannari.whatstouch.ads.MyApplication;

import java.util.ArrayList;
import java.util.List;

/**
 * Native ads for long lists only (never in a viewer, never over a tile). Nothing is shown when
 * consent does not allow ads or when no ad loaded: the slot just does not exist.
 */
public final class AdSlots {
    public interface Callback {
        void onLoaded(List<NativeAd> ads);
    }

    private final List<NativeAd> loaded = new ArrayList<>();
    private AdLoader loader;
    private boolean destroyed;
    private int remaining;
    private int failures;

    public void load(Context context, int count, final Callback callback) {
        if (!MyApplication.isAdsReady() || loader != null) return;
        String unit = BuildConfig.DEBUG ? context.getString(R.string.ads_native_uid_demo) : context.getString(R.string.ads_native_uid_gallery);
        loader = new AdLoader.Builder(context, unit)
                .forNativeAd(ad -> {
                    if (destroyed) {
                        ad.destroy();
                        return;
                    }
                    loaded.add(ad);
                    callback.onLoaded(new ArrayList<>(loaded));
                    next();
                })
                .withAdListener(new AdListener() {
                    @Override
                    public void onAdClicked() {
                        AppOpenManager.skipNext();
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError error) {
                        Log.d("AdSlots", "no ad: " + error.getMessage());
                        if (++failures <= 2) next();
                    }
                })
                .build();
        remaining = Math.max(1, Math.min(count, 5));
        next();
    }

    /** One request at a time: a multi-ad request fails as a whole when any one of them does. */
    private void next() {
        if (destroyed || loader == null || remaining <= 0) return;
        remaining--;
        loader.loadAd(new AdRequest.Builder().build());
    }

    public void destroy() {
        destroyed = true;
        for (NativeAd ad : loaded) ad.destroy();
        loaded.clear();
    }
}

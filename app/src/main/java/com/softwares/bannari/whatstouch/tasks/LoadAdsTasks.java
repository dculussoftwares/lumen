package com.softwares.bannari.whatstouch.tasks;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.AsyncTask;
import android.view.View;

import com.google.android.ads.nativetemplates.NativeTemplateStyle;
import com.google.android.ads.nativetemplates.TemplateView;
import com.google.android.gms.ads.formats.UnifiedNativeAd;
import com.softwares.bannari.whatstouch.BuildConfig;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.utils.AdUnifiedListening;
import com.softwares.bannari.whatstouch.utils.AdsManager;

import java.util.Objects;

public class LoadAdsTasks extends AsyncTask<Void, Void, Void> {

    final Context context;
    final Activity activity;
    AdsManager adsManager;
    final TemplateView templateView;
    UnifiedNativeAd unifiedNativeAd;

    public LoadAdsTasks(TemplateView templateView, Context context, Activity activity) {
        this.context = context;
        this.activity = activity;
        this.templateView = templateView;
    }

    @Override
    protected void onPreExecute() {
        super.onPreExecute();
        adsManager = new AdsManager(context);
        templateView.setVisibility(View.GONE);
    }

    @Override
    protected Void doInBackground(Void... voids) {
        if (activity == null) {
            return null;
        }
        adsManager.createUnifiedAds(BuildConfig.DEBUG ? R.string.ads_native_uid_demo : R.string.ads_native_main_screen, new AdUnifiedListening() {
            @Override
            public void onUnifiedNativeAdLoaded(UnifiedNativeAd unifiedNativeAds) {
                unifiedNativeAd = unifiedNativeAds;
                if (activity != null && activity.isDestroyed()) {
                    unifiedNativeAd.destroy();
                    return;
                }
                Objects.requireNonNull(activity).runOnUiThread(() -> {


                    NativeTemplateStyle styles = new NativeTemplateStyle.Builder()
                            .withMainBackgroundColor(new ColorDrawable(Color.parseColor("#ffffff")))
                            .build();
                    templateView.setStyles(styles);
                    if (unifiedNativeAd != null) {
                        templateView.setNativeAd(unifiedNativeAd);
                        templateView.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
        return null;
    }
}

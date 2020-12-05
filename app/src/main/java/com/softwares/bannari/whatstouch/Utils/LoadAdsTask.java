package com.softwares.bannari.whatstouch.Utils;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.AsyncTask;
import android.view.View;

import com.google.android.ads.nativetemplates.NativeTemplateStyle;
import com.google.android.ads.nativetemplates.TemplateView;
import com.google.android.gms.ads.formats.UnifiedNativeAd;
import com.softwares.bannari.whatstouch.R;

public class LoadAdsTask extends AsyncTask<Void, Void, Void> {
    @SuppressLint("StaticFieldLeak")
    View view;
    @SuppressLint("StaticFieldLeak")
    Context context;
    @SuppressLint("StaticFieldLeak")
    Activity activity;
    AdsManager adsManager;
    UnifiedNativeAd unifiedNativeAd;


    public LoadAdsTask(View view, Context context, Activity activity) {
        this.view = view;
        this.context = context;
        this.activity = activity;
    }

    @Override
    protected void onPreExecute() {
        super.onPreExecute();
        adsManager = new AdsManager(context);
        TemplateView ads = view.findViewById(R.id.my_template);
        ads.setVisibility(View.GONE);
    }

    @Override
    protected Void doInBackground(Void... voids) {
        if (activity == null) {
            return null;
        }
        adsManager.createUnifiedAds(R.string.ads_native_uid, new AdUnifiedListening() {
            @Override
            public void onUnifiedNativeAdLoaded(UnifiedNativeAd unifiedNativeAds) {
                unifiedNativeAd = unifiedNativeAds;
                if (activity != null && activity.isDestroyed()) {
                    unifiedNativeAd.destroy();
                    return;
                }
                activity.runOnUiThread(() -> {
                    TemplateView ads = view.findViewById(R.id.my_template);

                    NativeTemplateStyle styles = new NativeTemplateStyle.Builder()
                            .withMainBackgroundColor(new ColorDrawable(Color.parseColor("#ffffff")))
                            .build();
                    ads.setStyles(styles);
                    if (unifiedNativeAd != null) {
                        ads.setNativeAd(unifiedNativeAd);
                        ads.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
        return null;
    }

    @Override
    protected void onPostExecute(Void aVoid) {
        super.onPostExecute(aVoid);
    }
}

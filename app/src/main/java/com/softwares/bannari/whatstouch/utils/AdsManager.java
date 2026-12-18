package com.softwares.bannari.whatstouch.utils;

import android.content.Context;

import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.softwares.bannari.whatstouch.ads.MyApplication;

public class AdsManager
{
    private final Context ctx;
    public AdsManager(Context ctx)
    {
        this.ctx = ctx;
        // MobileAds is initialised once in MyApplication after UMP consent.
    }



    public void createUnifiedAds(int unitid, AdUnifiedListening listening)
    {
        if (!MyApplication.isAdsReady()) {
            return;
        }
        AdLoader.Builder builder = new AdLoader.Builder(ctx,ctx.getString(unitid));
        builder.forNativeAd(listening);
        builder.withAdListener(listening);
        AdLoader adload= builder.build();
        adload.loadAd(new AdRequest.Builder().build());
    }

    public void createUnifiedAds(int numads, int unitid, AdUnifiedListening listening)
    {
        if (!MyApplication.isAdsReady()) {
            return;
        }
        AdLoader.Builder builder = new AdLoader.Builder(ctx,ctx.getString(unitid));
        builder.forNativeAd(listening);
        builder.withAdListener(listening);
        AdLoader adload= builder.build();
        adload.loadAds(new AdRequest.Builder().build(),numads);
        listening.setAdLoader(adload);
    }
}


package com.softwares.bannari.whatstouch.Utils;

import android.content.Context;

import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.MobileAds;

public class AdsManager
{
    private final Context ctx;
    public AdsManager(Context ctx)
    {
        this.ctx = ctx;
        MobileAds.initialize(ctx, initializationStatus -> {

        });
    }



    public void createUnifiedAds(int unitid, AdUnifiedListening listening)
    {
        AdLoader.Builder builder = new AdLoader.Builder(ctx,ctx.getString(unitid));
        builder.forUnifiedNativeAd(listening);
        builder.withAdListener(listening);
        AdLoader adload= builder.build();
        adload.loadAd(new AdRequest.Builder().build());
    }

    public void createUnifiedAds(int numads, int unitid, AdUnifiedListening listening)
    {
        AdLoader.Builder builder = new AdLoader.Builder(ctx,ctx.getString(unitid));
        builder.forUnifiedNativeAd(listening);
        builder.withAdListener(listening);
        AdLoader adload= builder.build();
        adload.loadAds(new AdRequest.Builder().build(),numads);
        listening.setAdLoader(adload);
    }
}


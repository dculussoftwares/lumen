package com.softwares.bannari.whatstouch.Api;

import com.google.gson.annotations.SerializedName;

import org.jetbrains.annotations.NotNull;

public class ApplicationAdsModel {
    @SerializedName("appName")
    public String appName;
    @SerializedName("appReview")
    public String appReview;
    @SerializedName("appIcon")
    public String appIcon;
    @SerializedName("adBackground")
    public String adBackground;
    @SerializedName("appDescription")
    public String appDescription;
    @SerializedName("buttonName")
    public String buttonName;
    @SerializedName("appLink")
    public String appLink;
    @SerializedName("isFullScreenAd")
    public boolean isFullScreenAd;
    @SerializedName("isGradientEnabled")
    public boolean isGradientEnabled;
    @SerializedName("appId")
    public String appId;

    @Override
    public @NotNull String toString() {
        return "ApplicationAdsModel{" +
                "appName='" + appName + '\'' +
                ", appReview='" + appReview + '\'' +
                ", appIcon='" + appIcon + '\'' +
                ", adBackground='" + adBackground + '\'' +
                ", appDescription='" + appDescription + '\'' +
                ", buttonName='" + buttonName + '\'' +
                ", appLink='" + appLink + '\'' +
                ", isFullScreenAd=" + isFullScreenAd +
                '}';
    }

    public String getAppLink() {
        return appLink;
    }

    public String getAppName() {
        return appName;
    }

    public String getAppReview() {
        return appReview;
    }

    public String getAppIcon() {
        return appIcon;
    }

    public String getAdBackground() {
        return adBackground;
    }

    public String getButtonName() {
        return buttonName;
    }

    public boolean isFullScreenAd() {
        return isFullScreenAd;
    }

    public String getAppId() {
        return appId;
    }

    public boolean isGradientEnabled() {
        return isGradientEnabled;
    }


}


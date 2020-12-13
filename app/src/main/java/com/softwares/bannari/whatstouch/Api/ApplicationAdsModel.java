package com.softwares.bannari.whatstouch.Api;

public class ApplicationAdsModel {
    private String appName;
    private String appReview;
    private String appIcon;
    private String adBackground;
    private String appDescription;
    private String buttonName;
    private String appLink;
    private boolean isFullScreenAd;
    String appId;

    @Override
    public String toString() {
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

}


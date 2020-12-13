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

    public void setAppLink(String appLink) {
        this.appLink = appLink;
    }

    public String getAppName() {
        return appName;
    }

    public void setAppName(String appName) {
        this.appName = appName;
    }

    public String getAppReview() {
        return appReview;
    }

    public void setAppReview(String appReview) {
        this.appReview = appReview;
    }

    public String getAppIcon() {
        return appIcon;
    }

    public void setAppIcon(String appIcon) {
        this.appIcon = appIcon;
    }

    public String getAdBackground() {
        return adBackground;
    }

    public void setAdBackground(String adBackground) {
        this.adBackground = adBackground;
    }

    public String getAppDescription() {
        return appDescription;
    }

    public void setAppDescription(String appDescription) {
        this.appDescription = appDescription;
    }

    public String getButtonName() {
        return buttonName;
    }

    public void setButtonName(String buttonName) {
        this.buttonName = buttonName;
    }

    public boolean isFullScreenAd() {
        return isFullScreenAd;
    }

    public void setFullScreenAd(boolean fullScreenAd) {
        isFullScreenAd = fullScreenAd;
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }
}


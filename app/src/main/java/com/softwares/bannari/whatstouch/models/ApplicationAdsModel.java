package com.softwares.bannari.whatstouch.models;

public class ApplicationAdsModel {
    String applicationName;
    String appId;
    String applicationReview;
    String applicationBkgImg;
    String applicationIcon;
    boolean isFullScreenAd;

    public boolean isGradientEnabled() {
        return isGradientEnabled;
    }

    public void setGradientEnabled(boolean gradientEnabled) {
        isGradientEnabled = gradientEnabled;
    }

    boolean isGradientEnabled;
    String buttonName;
    String appLink;

    public ApplicationAdsModel(String applicationName, String applicationReview, String applicationBkgImg, String applicationIcon, boolean isFullScreenAd, String buttonName, String appLink, String appId,boolean isGradientEnabled) {
        this.applicationName = applicationName;
        this.applicationReview = applicationReview;
        this.applicationBkgImg = applicationBkgImg;
        this.applicationIcon = applicationIcon;
        this.isFullScreenAd=isFullScreenAd;
        this.buttonName=buttonName;
        this.appLink=appLink;
        this.appId=appId;
        this.isGradientEnabled=isGradientEnabled;
    }

    public String getAppLink() {
        return appLink;
    }

    public String getApplicationName() {
        return applicationName;
    }

    public String getApplicationReview() {
        return applicationReview;
    }

    public String getApplicationBkgImg() {
        return applicationBkgImg;
    }

    public String getApplicationIcon() {
        return applicationIcon;
    }

    public boolean isFullScreenAd() {
        return isFullScreenAd;
    }

    public String getButtonName() {
        return buttonName;
    }

    public String getAppId() {
        return appId;
    }
}

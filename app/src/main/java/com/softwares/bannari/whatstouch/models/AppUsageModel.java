package com.softwares.bannari.whatstouch.models;

public class AppUsageModel {
    public final String mName;
    public final String mEventTime;
    public final String mUsageTime;
    public final int mCount;
    public final long mMobile;
    public final long mWifi;
    public final long mUsageTimeLong;

    public AppUsageModel(String mName, String mEventTime, String mUsageTime, int mCount, long mMobile, long mWifi, long mUsageTimeLong) {
        this.mName = mName;
        this.mEventTime = mEventTime;
        this.mUsageTime = mUsageTime;
        this.mCount = mCount;
        this.mMobile = mMobile;
        this.mWifi = mWifi;
        this.mUsageTimeLong = mUsageTimeLong;
    }
}

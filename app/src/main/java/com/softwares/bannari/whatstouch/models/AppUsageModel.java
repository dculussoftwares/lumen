package com.softwares.bannari.whatstouch.models;

public class AppUsageModel {
    public String mName;
    public String mEventTime;
    public String mUsageTime;
    public int mCount;
    public long mMobile;
    public long mWifi;
    public long mUsageTimeLong;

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

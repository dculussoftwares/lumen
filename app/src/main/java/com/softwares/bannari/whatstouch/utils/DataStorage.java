package com.softwares.bannari.whatstouch.utils;

public class DataStorage {
    private static final DataStorage ourInstance = new DataStorage();
    private int splitDuration = 30;
    private DataStorage() {
    }
    public static DataStorage getInstance() {
        return ourInstance;
    }
    public int getSplitDuration() {
        return this.splitDuration;
    }
    public void setSplitDuration(int i) {
        this.splitDuration = i;
    }
}
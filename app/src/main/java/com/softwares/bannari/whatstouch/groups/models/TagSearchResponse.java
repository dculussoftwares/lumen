package com.softwares.bannari.whatstouch.groups.models;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;

public class TagSearchResponse {
    @SerializedName("total")
    public int total;
    @SerializedName("tags")
    public ArrayList<String> tags;
}

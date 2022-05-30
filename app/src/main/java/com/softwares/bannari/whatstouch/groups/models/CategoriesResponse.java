package com.softwares.bannari.whatstouch.groups.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

public class CategoriesResponse {
    @SerializedName("id")
    @Expose
    public String id;

    @SerializedName("name")
    @Expose
    public String name;

    @SerializedName("imageId")
    @Expose
    public String imageId;

    @SerializedName("groupsCount")
    @Expose
    public int groupsCount;
}

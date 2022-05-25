package com.softwares.bannari.whatstouch.groups.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

public class GroupResponse {
    @SerializedName("id")
    @Expose
    public String id;
    @SerializedName("name")
    @Expose
    public String name;
    @SerializedName("imageKey")
    @Expose
    public String imageKey;
    @SerializedName("categoryName")
    @Expose
    public String categoryName;
    @SerializedName("categoryId")
    @Expose
    public String categoryId;

    @SerializedName("totalNumberOfJoins")
    @Expose
    public String totalNumberOfJoins;

}

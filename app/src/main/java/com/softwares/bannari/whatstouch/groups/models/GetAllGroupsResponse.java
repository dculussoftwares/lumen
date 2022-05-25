package com.softwares.bannari.whatstouch.groups.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class GetAllGroupsResponse {
    @SerializedName("total")
    @Expose
    public int total;

    @SerializedName("groups")
    @Expose
    public List<GroupResponse> groups = null;
}

package com.softwares.bannari.whatstouch.api;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class GroupDetailResponseModel {
    @SerializedName("groupId")
    public final String groupId = null;
    @SerializedName("groupName")
    public final String groupName = null;
    @SerializedName("category")
    public final String category = null;
    @SerializedName("imageKey")
    public final String imageKey = null;
    @SerializedName("announcement")
    public final String announcement = null;
    @SerializedName("totalNumberOfJoins")
    public final int totalNumberOfJoins = 0;
    @SerializedName("connections")
    public final List<ConnectionsResponseModel> connections = new ArrayList<>();
    @SerializedName("tags")
    public final List<String> tags = new ArrayList<>();
}

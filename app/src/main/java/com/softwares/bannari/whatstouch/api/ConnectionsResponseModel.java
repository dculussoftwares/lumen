package com.softwares.bannari.whatstouch.api;

import com.google.gson.annotations.SerializedName;

public class ConnectionsResponseModel {
    @SerializedName("id")
    public String id = null;
    @SerializedName("name")
    public String name = null;
    @SerializedName("link")
    public String link = null;
    @SerializedName("order")
    public int order = 0;
    @SerializedName("numberOfJoins")
    public int numberOfJoins = 0;
    @SerializedName("connectionType")
    public String connectionType = null;

    public ConnectionsResponseModel(String name, String link, int order, String connectionType) {
        this.name = name;
        this.link = link;
        this.order = order;
        this.connectionType = connectionType;
    }
}

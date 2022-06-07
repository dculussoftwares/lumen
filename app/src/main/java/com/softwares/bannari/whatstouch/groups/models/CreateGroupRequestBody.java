package com.softwares.bannari.whatstouch.groups.models;

import com.google.gson.annotations.SerializedName;
import com.softwares.bannari.whatstouch.api.ConnectionsResponseModel;

import java.util.List;

public class CreateGroupRequestBody {
    public CreateGroupRequestBody(String name, String categoryId, String announcement, String imageKey, List<String> tagNames, List<ConnectionsResponseModel> connections) {
        this.name = name;
        this.categoryId = categoryId;
        this.announcement = announcement;
        this.imageKey = imageKey;
        this.tagNames = tagNames;
        this.connections = connections;
    }

    @SerializedName("name")
    public String name;
    @SerializedName("categoryId")
    public String categoryId;
    @SerializedName("announcement")
    public String announcement;
    @SerializedName("imageKey")
    public String imageKey;
    @SerializedName("tagNames")
    public List<String> tagNames;
    @SerializedName("connections")
    public List<ConnectionsResponseModel> connections;

}

/*
* {
  "name": "string omm",
  "categoryId": "cat-0ecb31a2-592a-4f5b-a4f4-989cf04568ea",
  "tagNames": [
    "string"
  ],
  "connections": [
    {
      "name": "string",
      "link": "string",
      "order": 0,
      "connectionType": "WHATSAPP"
    }
  ],
  "announcement": "string",
  "imageKey": "string"
}
*
* */
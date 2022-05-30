package com.softwares.bannari.whatstouch.groups.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class GetAllCategoriesResponse {
    @SerializedName("total")
    @Expose
    public int total;

    @SerializedName("categories")
    @Expose
    public List<CategoriesResponse> categories = null;
}

package com.softwares.bannari.whatstouch.api;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class ApplicationAdsListModel {
  @SerializedName("applicationList")
  public final List<ApplicationAdsModel> applicationList=new ArrayList<>();
}

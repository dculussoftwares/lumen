package com.softwares.bannari.whatstouch.Api;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class ApplicationAdsListModel {
  @SerializedName("applicationList")
  public List<ApplicationAdsModel> applicationList=new ArrayList<>();
}

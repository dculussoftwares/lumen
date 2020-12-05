package com.softwares.bannari.whatstouch.Api;


import retrofit2.Call;
import retrofit2.http.GET;

public interface APIInterface {

    @GET("applicationads.json")
    Call<ApplicationAdsListModel> getApplicationAds();

}

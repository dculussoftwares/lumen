package com.softwares.bannari.whatstouch.api;


import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface APIInterface {

    @GET("applicationads.json")
    Call<ApplicationAdsListModel> getApplicationAds();


    @GET("group/{groupId}")
    Call<GroupDetailResponseModel> getGroupDetail(
            @Path("groupId") String groupId
    );

}

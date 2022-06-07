package com.softwares.bannari.whatstouch.api;


import com.softwares.bannari.whatstouch.groups.models.CreateGroupRequestBody;
import com.softwares.bannari.whatstouch.groups.models.CreateGroupResponseModel;
import com.softwares.bannari.whatstouch.groups.models.GetAllCategoriesResponse;
import com.softwares.bannari.whatstouch.groups.models.TagSearchResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface APIInterface {

    @GET("applicationads.json")
    Call<ApplicationAdsListModel> getApplicationAds();


    @GET("group/{groupId}")
    Call<GroupDetailResponseModel> getGroupDetail(
            @Path("groupId") String groupId
    );

    @GET("tags/search")
    Call<TagSearchResponse> getTagsBySearch(
            @Query("tagName") String tagName
    );

    @GET("Category")
    Call<GetAllCategoriesResponse> getCategories();

    @POST("group")
    Call<CreateGroupResponseModel> addGroup(@Body CreateGroupRequestBody createGroupRequestBody);

}

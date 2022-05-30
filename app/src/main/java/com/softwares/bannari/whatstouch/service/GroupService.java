package com.softwares.bannari.whatstouch.service;

import com.softwares.bannari.whatstouch.groups.models.GetAllCategoriesResponse;
import com.softwares.bannari.whatstouch.groups.models.GetAllGroupsResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface GroupService {

    @GET("group/search")
    Call<GetAllGroupsResponse> searchGroups(
            @Query("groupName") String groupName
    );

    @GET("group/search")
    Call<GetAllGroupsResponse> searchGroups(
            @Query("groupName") String groupName, @Query("categoryId") String categoryId
    );

    @GET("group/myGroups")
    Call<GetAllGroupsResponse> myGroups(
    );

    @GET("Category")
    Call<GetAllCategoriesResponse> getAllCategories(
    );
}

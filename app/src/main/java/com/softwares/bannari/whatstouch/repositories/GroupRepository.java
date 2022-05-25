package com.softwares.bannari.whatstouch.repositories;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.softwares.bannari.whatstouch.groups.models.GetAllGroupsResponse;
import com.softwares.bannari.whatstouch.service.GroupService;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.converter.gson.GsonConverterFactory;

public class GroupRepository {

    private static final String BOOK_SEARCH_SERVICE_BASE_URL = "http://172.105.55.122:30003/api/v1/";

    private GroupService groupService;
    private MutableLiveData<GetAllGroupsResponse> getAllGroupsResponseMutableLiveData;

    public GroupRepository() {
        getAllGroupsResponseMutableLiveData = new MutableLiveData<>();
        OkHttpClient client = new OkHttpClient.Builder().build();
        this.groupService = new retrofit2.Retrofit.Builder()
                .baseUrl(BOOK_SEARCH_SERVICE_BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GroupService.class);
    }

    public void searchGroups(String groupName) {
        groupService.searchGroups(groupName).enqueue(new Callback<GetAllGroupsResponse>() {
            @Override
            public void onResponse(Call<GetAllGroupsResponse> call, Response<GetAllGroupsResponse> response) {
                if (response.body() != null) {
                    Log.i("Sivam", "recived body");
                    getAllGroupsResponseMutableLiveData.postValue(response.body());
                }
            }

            @Override
            public void onFailure(Call<GetAllGroupsResponse> call, Throwable t) {

                Log.i("Sivam",t.toString());
                getAllGroupsResponseMutableLiveData.postValue(null);

            }
        });
    }

    public LiveData<GetAllGroupsResponse> getAllGroupsResponseLiveData() {
        return getAllGroupsResponseMutableLiveData;
    }
}

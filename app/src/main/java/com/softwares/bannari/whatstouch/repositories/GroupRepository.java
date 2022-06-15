package com.softwares.bannari.whatstouch.repositories;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.softwares.bannari.whatstouch.groups.models.GetAllCategoriesResponse;
import com.softwares.bannari.whatstouch.groups.models.GetAllGroupsResponse;
import com.softwares.bannari.whatstouch.groups.models.TagSearchResponse;
import com.softwares.bannari.whatstouch.service.GroupService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.converter.gson.GsonConverterFactory;

public class GroupRepository {

    private static final String BOOK_SEARCH_SERVICE_BASE_URL = "http://172.105.55.122:30003/api/v1/";

    private final GroupService groupService;
    private final MutableLiveData<GetAllGroupsResponse> getAllGroupsResponseMutableLiveData;
    private final MutableLiveData<Boolean> getAllGroupsResponseMutableStatusLiveData;
    private final MutableLiveData<GetAllGroupsResponse> myGroupsResponseMutableLiveData;
    private final MutableLiveData<GetAllCategoriesResponse> allCategoriesResponseMutableLiveData;

    private MutableLiveData<TagSearchResponse> tagsSearchResponseMutableLiveData;

    public GroupRepository() {
        getAllGroupsResponseMutableLiveData = new MutableLiveData<>();
        getAllGroupsResponseMutableStatusLiveData = new MutableLiveData<>();
        myGroupsResponseMutableLiveData = new MutableLiveData<>();
        allCategoriesResponseMutableLiveData = new MutableLiveData<>();
        tagsSearchResponseMutableLiveData = new MutableLiveData<>();
        OkHttpClient client = new OkHttpClient.Builder().build();
        this.groupService = new retrofit2.Retrofit.Builder()
                .baseUrl(BOOK_SEARCH_SERVICE_BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GroupService.class);
    }

    public void searchGroups(String groupName, String categoryId) {
        groupService.searchGroups(groupName, categoryId).enqueue(new Callback<GetAllGroupsResponse>() {
            @Override
            public void onResponse(@NonNull Call<GetAllGroupsResponse> call, @NonNull Response<GetAllGroupsResponse> response) {
                if (response.body() != null) {
                    Log.i("Sivam", "recived body");
                    getAllGroupsResponseMutableLiveData.postValue(response.body());
                }
            }

            @Override
            public void onFailure(@NonNull Call<GetAllGroupsResponse> call, Throwable t) {

                Log.i("Sivam", t.toString());
                getAllGroupsResponseMutableLiveData.postValue(null);

            }
        });
    }

    public void searchGroupsWithPagination(String groupName, int pageNo, int pageSize) {
//        getAllGroupsResponseMutableLiveData.postValue(null);
        getAllGroupsResponseMutableStatusLiveData.postValue(true);
        groupService.searchGroupsWithPagination(groupName, pageNo, pageSize).enqueue(new Callback<GetAllGroupsResponse>() {

            @Override
            public void onResponse(@NonNull Call<GetAllGroupsResponse> call, @NonNull Response<GetAllGroupsResponse> response) {
                if (response.body() != null) {
                    getAllGroupsResponseMutableLiveData.postValue(response.body());
                    getAllGroupsResponseMutableStatusLiveData.postValue(false);
                }
            }

            @Override
            public void onFailure(@NonNull Call<GetAllGroupsResponse> call, Throwable t) {
                getAllGroupsResponseMutableLiveData.postValue(null);
                getAllGroupsResponseMutableStatusLiveData.postValue(false);
            }
        });

    }

    public void searchGroupsAndCategoryWithPagination(String groupName, String categoryId, int pageNo, int pageSize) {
        getAllGroupsResponseMutableStatusLiveData.postValue(true);
        groupService.searchGroupsAndCategoryWithPagination(groupName, categoryId, pageNo, pageSize).enqueue(new Callback<GetAllGroupsResponse>() {
            @Override
            public void onResponse(@NonNull Call<GetAllGroupsResponse> call, @NonNull Response<GetAllGroupsResponse> response) {
                if (response.body() != null) {
                    getAllGroupsResponseMutableLiveData.postValue(response.body());
                    getAllGroupsResponseMutableStatusLiveData.postValue(false);
                }
            }

            @Override
            public void onFailure(@NonNull Call<GetAllGroupsResponse> call, Throwable t) {
                getAllGroupsResponseMutableLiveData.postValue(null);
                getAllGroupsResponseMutableStatusLiveData.postValue(false);
            }
        });

    }

    public void searchGroups(String groupName) {
        groupService.searchGroups(groupName).enqueue(new Callback<GetAllGroupsResponse>() {
            @Override
            public void onResponse(@NonNull Call<GetAllGroupsResponse> call, @NonNull Response<GetAllGroupsResponse> response) {
                if (response.body() != null) {
                    Log.i("Sivam", "recived body");
                    getAllGroupsResponseMutableLiveData.postValue(response.body());
                }
            }

            @Override
            public void onFailure(@NonNull Call<GetAllGroupsResponse> call, Throwable t) {

                Log.i("Sivam", t.toString());
                getAllGroupsResponseMutableLiveData.postValue(null);

            }
        });
    }

    public void myGroups() {

        groupService.myGroups().enqueue(new Callback<GetAllGroupsResponse>() {
            @Override
            public void onResponse(@NonNull Call<GetAllGroupsResponse> call, @NonNull Response<GetAllGroupsResponse> response) {
                if (response.body() != null) {
                    Log.i("Sivam", "myGroupsResponseMutableLiveData");
                    myGroupsResponseMutableLiveData.postValue(response.body());
                }
            }

            @Override
            public void onFailure(@NonNull Call<GetAllGroupsResponse> call, Throwable t) {

                Log.i("Sivam", t.toString());
                myGroupsResponseMutableLiveData.postValue(null);

            }
        });

    }

    public void getAllCategories() {

        groupService.getAllCategories().enqueue(new Callback<GetAllCategoriesResponse>() {
            @Override
            public void onResponse(@NonNull Call<GetAllCategoriesResponse> call, @NonNull Response<GetAllCategoriesResponse> response) {
                if (response.body() != null) {
                    Log.i("Sivam", "myGroupsResponseMutableLiveData");
                    allCategoriesResponseMutableLiveData.postValue(response.body());
                }
            }

            @Override
            public void onFailure(@NonNull Call<GetAllCategoriesResponse> call, Throwable t) {

                Log.i("Sivam", t.toString());
                allCategoriesResponseMutableLiveData.postValue(null);

            }
        });

    }

    public LiveData<GetAllGroupsResponse> getAllGroupsResponseLiveData() {
        return getAllGroupsResponseMutableLiveData;
    }

    public LiveData<Boolean> getAllGroupsResponseStatusLiveData() {
        return getAllGroupsResponseMutableStatusLiveData;
    }

    public LiveData<GetAllGroupsResponse> getMyGroupsResponseLiveData() {
        return myGroupsResponseMutableLiveData;
    }

    public LiveData<GetAllCategoriesResponse> getAllCategoriesResponseLiveData() {
        return allCategoriesResponseMutableLiveData;
    }

    public void searchTags(final String tagSearchKeyword) {
        List<String> tagSearchResponses = new ArrayList<>();
        groupService.getTagsBySearch(tagSearchKeyword).enqueue(new Callback<TagSearchResponse>() {
            @Override
            public void onResponse(Call<TagSearchResponse> call, Response<TagSearchResponse> response) {

                Executors.newSingleThreadScheduledExecutor().execute(new Runnable() {
                    @Override
                    public void run() {
                        tagsSearchResponseMutableLiveData.postValue(response.body());
                    }
                });
            }

            @Override
            public void onFailure(Call<TagSearchResponse> call, Throwable t) {

            }
        });
    }

    public LiveData<TagSearchResponse> getSearchTagsLiveData() {
        return tagsSearchResponseMutableLiveData;
    }
}

package com.softwares.bannari.whatstouch.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.softwares.bannari.whatstouch.groups.models.GetAllGroupsResponse;
import com.softwares.bannari.whatstouch.repositories.GroupRepository;

public class GroupSearchViewModel extends AndroidViewModel {

    public GroupSearchViewModel(@NonNull Application application) {
        super(application);
    }

    private GroupRepository groupRepository;
    private LiveData<GetAllGroupsResponse> getAllGroupsResponseLiveData;
    private LiveData<Boolean> getAllGroupsResponseLiveStatusData;

    public void init() {
        groupRepository = new GroupRepository();
        getAllGroupsResponseLiveData = groupRepository.getAllGroupsResponseLiveData();
        getAllGroupsResponseLiveStatusData = groupRepository.getAllGroupsResponseStatusLiveData();

    }

//    public void searchGroup(String groupName) {
//        Log.i("Sivam", "serach view model");
//        groupRepository.searchGroups(groupName);
//    }
//
//    public void searchGroup(String groupName, String categoryId) {
//        Log.i("Sivam", "serach view model");
//        groupRepository.searchGroups(groupName, categoryId);
//    }

    public void searchGroupWithPagination(String groupName, int pageNo, int pageSize) {
        groupRepository.searchGroupsWithPagination(groupName, pageNo, pageSize);
    }

    public void searchGroupsAndCategoryWithPagination(String groupName, String categoryId, int pageNo, int pageSize) {
        groupRepository.searchGroupsAndCategoryWithPagination(groupName, categoryId, pageNo, pageSize);
    }

    public LiveData<GetAllGroupsResponse> getAllGroupsResponseLiveData() {
        return getAllGroupsResponseLiveData;
    }

    public LiveData<Boolean> getAllGroupsResponseStatusLiveData() {
        return getAllGroupsResponseLiveStatusData;
    }
}

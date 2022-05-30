package com.softwares.bannari.whatstouch.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.softwares.bannari.whatstouch.groups.models.GetAllGroupsResponse;
import com.softwares.bannari.whatstouch.repositories.GroupRepository;

public class MyGroupsViewModel extends AndroidViewModel {

    public MyGroupsViewModel(@NonNull Application application) {
        super(application);
    }

    private GroupRepository groupRepository;
    private LiveData<GetAllGroupsResponse> myGroupsResponseLiveData;

    public void init() {
        groupRepository = new GroupRepository();
        myGroupsResponseLiveData = groupRepository.getMyGroupsResponseLiveData();
    }

    public void myGroups() {
        groupRepository.myGroups();
    }

    public LiveData<GetAllGroupsResponse> getAllGroupsResponseLiveData() {
        return myGroupsResponseLiveData;
    }
}
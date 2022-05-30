package com.softwares.bannari.whatstouch.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.softwares.bannari.whatstouch.groups.models.GetAllCategoriesResponse;
import com.softwares.bannari.whatstouch.repositories.GroupRepository;

public class CategoriesViewModel extends AndroidViewModel {
    public CategoriesViewModel(@NonNull Application application) {
        super(application);
    }

    private GroupRepository groupRepository;
    private LiveData<GetAllCategoriesResponse> getAllCategoriesResponseLiveData;

    public void init() {
        groupRepository = new GroupRepository();
        getAllCategoriesResponseLiveData = groupRepository.getAllCategoriesResponseLiveData();
    }

    public void getAllCategories() {
        groupRepository.getAllCategories();
    }

    public LiveData<GetAllCategoriesResponse> getAllCategoriesResponseLiveData() {
        return getAllCategoriesResponseLiveData;
    }
}

package com.softwares.bannari.whatstouch.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.softwares.bannari.whatstouch.groups.models.TagSearchResponse;
import com.softwares.bannari.whatstouch.repositories.GroupRepository;

public class TagsSearchViewModel extends AndroidViewModel {
    private GroupRepository groupRepository;

    private LiveData<TagSearchResponse> tagSearchLiveData;

    public TagsSearchViewModel(@NonNull Application application) {
        super(application);

        groupRepository = new GroupRepository();
        tagSearchLiveData = groupRepository.getSearchTagsLiveData();
    }

    public void searchTags(String tagKeyword) {
        groupRepository.searchTags(tagKeyword);
    }

    public LiveData<TagSearchResponse> getTagSearchLiveData() {
        return tagSearchLiveData;
    }
}

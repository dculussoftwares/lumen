package com.softwares.bannari.whatstouch.fragments.groupFragment;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.adapters.GroupSearchResultsAdapter;
import com.softwares.bannari.whatstouch.groups.models.GetAllGroupsResponse;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.viewmodels.GroupSearchViewModel;

public class GroupsFragment extends Fragment {

    private GroupSearchViewModel groupSearchViewModel;
    private GroupSearchResultsAdapter groupSearchResultsAdapter;
    private TextInputEditText keywordEditText;
    private Button searchButton;


    public GroupsFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        groupSearchResultsAdapter = new GroupSearchResultsAdapter(getContext());

        groupSearchViewModel = ViewModelProviders.of(this).get(GroupSearchViewModel.class);
        groupSearchViewModel.init();
        groupSearchViewModel.getAllGroupsResponseLiveData().observe(this, new Observer<GetAllGroupsResponse>() {
            @Override
            public void onChanged(GetAllGroupsResponse getAllGroupsResponse) {
                if (getAllGroupsResponse != null) {
                    groupSearchResultsAdapter.setResult(getAllGroupsResponse.groups);
                }
            }
        });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Log.i("Sivam", "Started");
        super.onCreateView(inflater, container, savedInstanceState);
        View view = inflater.inflate(R.layout.fragment_groups, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.fragment_group_search_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(groupSearchResultsAdapter);

        keywordEditText = view.findViewById(R.id.fragment_group_search_keyword);
        keywordEditText.setHint(getString(R.string.group_name));
        searchButton = view.findViewById(R.id.create_new_group_btn);

        searchButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performSearch();
            }
        });

        Bundle bundle = this.getArguments();
        String categoryId = null;
        String categoryName = null;
        int categoryGroupCount = 0;
        String categoryImageKey = null;
        if (bundle != null) {
            categoryId = bundle.getString(Constants.CATEGORY_KEY, null);
            categoryName = bundle.getString(Constants.CATEGORY_NAME, null);
            categoryGroupCount = bundle.getInt(Constants.CATEGORY_GROUP_COUNT, 0);
            categoryImageKey = bundle.getString(Constants.CATEGORY_IMAGE_KEY, null);

            if (categoryId != null) {
                performSearchWithCategoryId(null, categoryId);
                keywordEditText.setHint(getString(R.string.group_name_in) + " " + categoryName);
            }
        }


        return view;
    }

    public void performSearch() {
        String groups = keywordEditText.getEditableText().toString();
        groupSearchViewModel.searchGroup(groups);
    }

    public void performSearchWithCategoryId(String groupName, String categoryId) {

        groupSearchViewModel.searchGroup(groupName, categoryId);
    }
}

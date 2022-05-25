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
import com.softwares.bannari.whatstouch.viewmodels.GroupSearchViewModel;

public class GroupsFragment extends Fragment {
    //    private BookSearchViewModel viewModel;
    private GroupSearchViewModel viewModel;
    //    private BookSearchResultsAdapter adapter;
    private GroupSearchResultsAdapter groupSearchResultsAdapter;

    private TextInputEditText keywordEditText, authorEditText;
    private Button searchButton;

    public GroupsFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

//        adapter = new BookSearchResultsAdapter();
        groupSearchResultsAdapter = new GroupSearchResultsAdapter();

        viewModel = ViewModelProviders.of(this).get(GroupSearchViewModel.class);
        viewModel.init();
        viewModel.getAllGroupsResponseLiveData().observe(this, new Observer<GetAllGroupsResponse>() {
            @Override
            public void onChanged(GetAllGroupsResponse getAllGroupsResponse) {
                if (getAllGroupsResponse != null) {
                    groupSearchResultsAdapter.setResult(getAllGroupsResponse.groups);
                }
            }
        });
//        viewModel.getVolumesResponseLiveData().observe(this, new Observer<VolumesResponse>() {
//            @Override
//            public void onChanged(VolumesResponse volumesResponse) {
//                if (volumesResponse != null) {
//                    adapter.setResults(volumesResponse.getItems());
//                }
//            }
//        });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Log.i("Sivam", "Started");
        super.onCreateView(inflater, container, savedInstanceState);
        View view = inflater.inflate(R.layout.fragment_groups, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.fragment_booksearch_searchResultsRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(groupSearchResultsAdapter);

        keywordEditText = view.findViewById(R.id.fragment_booksearch_keyword);
        authorEditText = view.findViewById(R.id.fragment_booksearch_author);
        searchButton = view.findViewById(R.id.fragment_booksearch_search);

        searchButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performSearch();
            }
        });
        return view;
    }

    public void performSearch() {
        String groups = keywordEditText.getEditableText().toString();
        String author = authorEditText.getEditableText().toString();

        Log.i("Sivam", groups);

        viewModel.searchGroup(groups);
    }
}

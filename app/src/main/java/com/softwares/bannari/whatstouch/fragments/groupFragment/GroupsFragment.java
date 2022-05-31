package com.softwares.bannari.whatstouch.fragments.groupFragment;

import static com.softwares.bannari.whatstouch.models.Constants.GROUP_ID_KEY;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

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
import com.softwares.bannari.whatstouch.helpers.OpenGroupDetailListener;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.viewmodels.GroupSearchViewModel;

import java.util.Locale;

public class GroupsFragment extends Fragment {

    private GroupSearchViewModel groupSearchViewModel;
    private GroupSearchResultsAdapter groupSearchResultsAdapter;
    private TextInputEditText keywordEditText;
    private Button searchButton;
    private LinearLayout categoryCardLayout;
    private TextView groupCountInCategoryTextView, categoryNameTextView;
    private OpenGroupDetailListener openGroupDetailListener;


    public GroupsFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        openGroupDetailListener = new OpenGroupDetailListener() {
            @Override
            public void openGroupDetail(String groupId) {
                Bundle bundle = new Bundle();
                bundle.putString(GROUP_ID_KEY, groupId);
                GroupsFragment groupsFragment = new GroupsFragment();
                groupsFragment.setArguments(bundle);
                requireActivity().getSupportFragmentManager().beginTransaction()
                        .remove(GroupsFragment.this)
                        .replace(((ViewGroup) requireView().getParent()).getId(), groupsFragment)
                        .addToBackStack(null)
                        .commit();
            }
        };
        groupSearchResultsAdapter = new GroupSearchResultsAdapter(getContext(), openGroupDetailListener);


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
        categoryCardLayout = view.findViewById(R.id.category_card_layout);
        categoryCardLayout.setVisibility(View.GONE);
        groupCountInCategoryTextView = view.findViewById(R.id.category_group_count_2);
        categoryNameTextView = view.findViewById(R.id.category_name_2);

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
                categoryCardLayout.setVisibility(View.VISIBLE);
                performSearchWithCategoryId(null, categoryId);
                keywordEditText.setHint(getString(R.string.group_name_in) + " " + categoryName);
                categoryNameTextView.setText(categoryName);
                String groupCountText = categoryGroupCount + " " + (getString(R.string.groups)).toLowerCase(Locale.ROOT);
                groupCountInCategoryTextView.setText(groupCountText);


            }
        }


        return view;
    }

    public void performSearch() {
        String groupSearchKeyWord = keywordEditText.getEditableText().toString();
        Bundle bundle = this.getArguments();
        String categoryId = null;
        if (bundle != null) {
            categoryId = bundle.getString(Constants.CATEGORY_KEY, null);

            if (categoryId != null) {
                groupSearchViewModel.searchGroup(groupSearchKeyWord, categoryId);
            } else {
                groupSearchViewModel.searchGroup(groupSearchKeyWord);
            }
        } else {
            groupSearchViewModel.searchGroup(groupSearchKeyWord);
        }
    }

    public void performSearchWithCategoryId(String groupName, String categoryId) {

        groupSearchViewModel.searchGroup(groupName, categoryId);
    }
}

package com.softwares.bannari.whatstouch.fragments.groupFragment;

import static com.softwares.bannari.whatstouch.models.Constants.GROUP_ID_KEY;

import android.os.Build;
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
import androidx.annotation.RequiresApi;
import androidx.core.widget.NestedScrollView;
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
    private static final int PAGE_START = 1;
    private boolean isLoading = false;
    private boolean isLastPage = false;
    private int TOTAL_PAGES = 5;
    private int currentPage = PAGE_START;
    private NestedScrollView nestedScrollViewForSearchGroup;
    private NestedScrollView nestedScrollViewForSearchGroup2;


    public GroupsFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        openGroupDetailListener = groupId -> {
            Bundle bundle = new Bundle();
            bundle.putString(GROUP_ID_KEY, groupId);
            GroupDetailFragment groupDetailFragment = new GroupDetailFragment();
            groupDetailFragment.setArguments(bundle);
            requireActivity().getSupportFragmentManager().beginTransaction()
                    .remove(GroupsFragment.this)
                    .replace(((ViewGroup) requireView().getParent()).getId(), groupDetailFragment)
                    .addToBackStack(null)
                    .commit();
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

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Log.i("Sivam", "Started");
        super.onCreateView(inflater, container, savedInstanceState);
        View view = inflater.inflate(R.layout.fragment_groups, container, false);
        RecyclerView groupsRecyclerView = view.findViewById(R.id.fragment_group_search_recycler_view);
        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(getContext());
        groupsRecyclerView.setLayoutManager(linearLayoutManager);
        groupsRecyclerView.setAdapter(groupSearchResultsAdapter);

//        groupsRecyclerView.addOnScrollListener(new PaginationScrollListener(linearLayoutManager) {
//            @Override
//            protected void loadMoreItems() {
//                isLoading = true;
//                loadNextPage();
//                currentPage += 1;
//
//            }
//
//            @Override
//            public boolean isLastPage() {
//                return isLastPage;
//            }
//
//            @Override
//            public boolean isLoading() {
//                return isLoading;
//            }
//        });


        keywordEditText = view.findViewById(R.id.fragment_group_search_keyword);
        keywordEditText.setHint(getString(R.string.group_name));
        searchButton = view.findViewById(R.id.create_new_group_btn);
        categoryCardLayout = view.findViewById(R.id.category_card_layout);
        categoryCardLayout.setVisibility(View.GONE);
        groupCountInCategoryTextView = view.findViewById(R.id.category_group_count_2);
        categoryNameTextView = view.findViewById(R.id.category_name_2);
        nestedScrollViewForSearchGroup = view.findViewById(R.id.fragment_group_search_recycler_view_nested_scroll_view);
        nestedScrollViewForSearchGroup2 = view.findViewById(R.id.fragment_group_search_recycler_view_nested_scroll_view2);


        nestedScrollViewForSearchGroup.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            if (scrollY == v.getChildAt(0).getMeasuredHeight() - v.getMeasuredHeight()) {
                int c = 0;
//                groupSearchViewModel.searchGroupWithPagination(null, 2, 6);
            }

            Log.i("scrollY", String.valueOf(scrollY));
            Log.i("getChildAt", String.valueOf(v.getChildAt(0).getMeasuredHeight() - v.getMeasuredHeight()));
        });
        nestedScrollViewForSearchGroup2.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            if (scrollY == v.getChildAt(0).getMeasuredHeight() - v.getMeasuredHeight()) {
                int c = 0;
//                groupSearchViewModel.searchGroupWithPagination(null, 2, 6);

            }
            Log.i("scrollY2", String.valueOf(scrollY));
            Log.i("getChildAt2", String.valueOf(v.getChildAt(0).getMeasuredHeight() - v.getMeasuredHeight()));
        });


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

    private void loadNextPage() {
        String groupSearchKeyWord = keywordEditText.getEditableText().toString();
        groupSearchViewModel.searchGroupWithPagination(groupSearchKeyWord, currentPage, 6);
        isLastPage = false;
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
//                groupSearchViewModel.searchGroup(groupSearchKeyWord);
                groupSearchViewModel.searchGroupWithPagination(groupSearchKeyWord, currentPage, 6);
            }
        } else {
//            groupSearchViewModel.searchGroup(groupSearchKeyWord);
            groupSearchViewModel.searchGroupWithPagination(groupSearchKeyWord, currentPage, 6);
        }
    }

    public void performSearchWithCategoryId(String groupName, String categoryId) {

        groupSearchViewModel.searchGroup(groupName, categoryId);
    }
}

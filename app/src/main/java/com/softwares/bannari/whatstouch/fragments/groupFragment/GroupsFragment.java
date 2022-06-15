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
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.adapters.GroupSearchResultsAdapter;
import com.softwares.bannari.whatstouch.groups.models.GroupResponse;
import com.softwares.bannari.whatstouch.helpers.OpenGroupDetailListener;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.viewmodels.GroupSearchViewModel;

import java.util.List;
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
//    private ProgressBar accountLoadingView;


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

        groupSearchViewModel.getAllGroupsResponseLiveData().observe(this, getAllGroupsResponse -> {
            if (getAllGroupsResponse != null) {
                List<GroupResponse> groups = getAllGroupsResponse.groups;
//                groups.add(null);
                groupSearchResultsAdapter.updateResult(groups);
            }
        });

        groupSearchViewModel.getAllGroupsResponseStatusLiveData().observe(this, getAllGroupsResponseStatus -> {
            if (getAllGroupsResponseStatus) {
                groupSearchResultsAdapter.setLoadingResult();
                Log.i("LODAING", "+");
            } else {
                groupSearchResultsAdapter.clearLoadingResult();
                Log.i("LODAING", "-");
            }
        });


    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {

        super.onCreateView(inflater, container, savedInstanceState);
        View view = inflater.inflate(R.layout.fragment_groups, container, false);
        RecyclerView groupsRecyclerView = view.findViewById(R.id.fragment_group_search_recycler_view);
        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(getContext());
        groupsRecyclerView.setLayoutManager(linearLayoutManager);
        groupsRecyclerView.setAdapter(groupSearchResultsAdapter);
        groupsRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                if (!isLoading) {
                    if (linearLayoutManager != null && linearLayoutManager.findLastCompletelyVisibleItemPosition() == groupSearchResultsAdapter.getItemCount() - 1) {
                        //bottom of list!
//                        loadMore();
                        currentPage += 1;
                        isLoading = true;
//                        groupSearchResultsAdapter.setLoadingResult();
                        performSearch();
//                        groupSearchResultsAdapter.clearLoadingResult();
                        isLoading = false;
                    }
                }
            }
        });


        keywordEditText = view.findViewById(R.id.fragment_group_search_keyword);
        keywordEditText.setHint(getString(R.string.group_name));
        searchButton = view.findViewById(R.id.create_new_group_btn);
        categoryCardLayout = view.findViewById(R.id.category_card_layout);
        categoryCardLayout.setVisibility(View.GONE);
        groupCountInCategoryTextView = view.findViewById(R.id.category_group_count_2);
        categoryNameTextView = view.findViewById(R.id.category_name_2);
//        nestedScrollViewForSearchGroup = view.findViewById(R.id.fragment_group_search_recycler_view_nested_scroll_view);

//        accountLoadingView = view.findViewById(R.id.search_group_progress);
//        addNewAccountLoadingSpinViewKit = view.findViewById(R.id.add_new_account_loading_spin_view_kit);
//        accountLoadingView.setIndeterminateDrawable(new Wave());
//        addNewAccountLoadingSpinViewKit.setIndeterminateDrawable(new Wave());
//        accountLoadingView.setVisibility(View.GONE);

//        nestedScrollViewForSearchGroup.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
//            if (scrollY == v.getChildAt(0).getMeasuredHeight() - v.getMeasuredHeight()) {
//                int c = 0;
//                String groupSearchKeyWord = keywordEditText.getEditableText().toString();
//                currentPage += 1;
//                Log.i("DDD", String.valueOf(currentPage));
////                Bundle bundle = this.getArguments();
////
////                if (bundle != null) {
////                    String categoryId = bundle.getString(Constants.CATEGORY_KEY, null);
////                    if (categoryId != null) {
////
////                    }
////                }
////                groupSearchViewModel.searchGroupWithPagination(groupSearchKeyWord, currentPage, 6);
//                performSearch();
//            }
//        });


        searchButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                initialSearch();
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
                resetPaginationAndAdapterData();
                categoryCardLayout.setVisibility(View.VISIBLE);

//                String groupSearchKeyWord = keywordEditText.getEditableText().toString();
//                Log.i("PPM", categoryId);
//
//                groupSearchViewModel.searchGroupsAndCategoryWithPagination(groupSearchKeyWord, categoryId, currentPage, 6);
                performSearch();


                keywordEditText.setHint(getString(R.string.group_name_in) + " " + categoryName);
                categoryNameTextView.setText(categoryName);
                String groupCountText = categoryGroupCount + " " + (getString(R.string.groups)).toLowerCase(Locale.ROOT);
                groupCountInCategoryTextView.setText(groupCountText);


            }
        }


        return view;
    }


    public void initialSearch() {

        //RESET
        resetPaginationAndAdapterData();


        performSearch();
    }

    private void performSearch() {
//        accountLoadingView.setVisibility(View.VISIBLE);
        String groupSearchKeyWord = keywordEditText.getEditableText().toString();
        Bundle bundle = this.getArguments();
        String categoryId = null;
        if (bundle != null) {
            categoryId = bundle.getString(Constants.CATEGORY_KEY, null);

            if (categoryId != null) {
                groupSearchViewModel.searchGroupsAndCategoryWithPagination(groupSearchKeyWord, categoryId, currentPage, 6);
            } else {
                groupSearchViewModel.searchGroupWithPagination(groupSearchKeyWord, currentPage, 6);
            }
        } else {
            groupSearchViewModel.searchGroupWithPagination(groupSearchKeyWord, currentPage, 6);
        }
//        accountLoadingView.setVisibility(View.GONE);
    }

    private void resetPaginationAndAdapterData() {
        currentPage = PAGE_START;
        groupSearchResultsAdapter.clearResult();
    }

    @Override
    public void onStart() {
        super.onStart();
        currentPage = PAGE_START;
    }

    @Override
    public void onResume() {
        super.onResume();
        currentPage = PAGE_START;
    }
}

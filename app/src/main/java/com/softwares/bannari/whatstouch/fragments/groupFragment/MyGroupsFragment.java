package com.softwares.bannari.whatstouch.fragments.groupFragment;

import static com.softwares.bannari.whatstouch.models.Constants.GROUP_ID_KEY;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.adapters.MyGroupsAdapter;
import com.softwares.bannari.whatstouch.groups.models.GetAllGroupsResponse;
import com.softwares.bannari.whatstouch.helpers.GroupEditDetailListeners;
import com.softwares.bannari.whatstouch.viewmodels.MyGroupsViewModel;

public class MyGroupsFragment extends Fragment {
    private MyGroupsAdapter myGroupsAdapter;
    private MyGroupsViewModel myGroupsViewModel;
    private GroupEditDetailListeners groupEditDetailListeners;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {


        groupEditDetailListeners = new GroupEditDetailListeners() {
            @Override
            public void openEditWindow(String groupId) {


                Bundle bundle = new Bundle();
                bundle.putString(GROUP_ID_KEY, groupId);
                CreateNewGroupsFragment createNewGroupsFragment = new CreateNewGroupsFragment();
                createNewGroupsFragment.setArguments(bundle);

                loadFragment(createNewGroupsFragment);
            }
        };

        super.onCreate(savedInstanceState);
        myGroupsAdapter = new MyGroupsAdapter(getContext(), groupEditDetailListeners);
        myGroupsViewModel = ViewModelProviders.of(this).get(MyGroupsViewModel.class);
        myGroupsViewModel.init();
        myGroupsViewModel.getMyGroupsResponseLiveData().observe(this, new Observer<GetAllGroupsResponse>() {
            @Override
            public void onChanged(GetAllGroupsResponse getAllGroupsResponse) {
                if (getAllGroupsResponse != null) {
                    myGroupsAdapter.setResult(getAllGroupsResponse.groups);
                }
            }
        });
    }

    private void loadFragment(Fragment fragment) {

        if (fragment != null) {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.my_group_frame_container, fragment)
                    .commit();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        View view = inflater.inflate(R.layout.fragment_my_groups, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.my_group_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(myGroupsAdapter);
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        myGroupsViewModel.myGroups();
    }
}

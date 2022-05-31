package com.softwares.bannari.whatstouch.fragments.groupFragment;

import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.Fragment;

import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.api.APIClient;
import com.softwares.bannari.whatstouch.api.APIInterface;
import com.softwares.bannari.whatstouch.api.GroupDetailResponseModel;
import com.softwares.bannari.whatstouch.models.Constants;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link GroupDetailFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class GroupDetailFragment extends Fragment {

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";
    AsyncTask<Void, Void, String> loadGroupDetailTask;

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    public GroupDetailFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment GroupDetailFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static GroupDetailFragment newInstance(String param1, String param2) {
        GroupDetailFragment fragment = new GroupDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_group_detail, container, false);

        return view;
    }

    @Override
    public void onStart() {
        super.onStart();

        Bundle bundle = this.getArguments();
        String groupId = null;
        String categoryName = null;
        int categoryGroupCount = 0;
        String categoryImageKey = null;
        if (bundle != null) {
            groupId = bundle.getString(Constants.GROUP_ID_KEY, null);

            if (groupId != null) {

                loadGroupDetailTask = new LoadGroupDetailWebTask(groupId).execute();
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (loadGroupDetailTask != null) {
            loadGroupDetailTask.cancel(true);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (loadGroupDetailTask != null) {
            loadGroupDetailTask.cancel(true);
        }
    }

    public class LoadGroupDetailWebTask extends AsyncTask<Void, Void, String> {

        final String groupId;

        public LoadGroupDetailWebTask(String groupId) {
            this.groupId = groupId;
        }

        @Override
        protected String doInBackground(Void... voids) {
            APIInterface apiInterface;
            apiInterface = APIClient.getApiClient().create(APIInterface.class);
            Call<GroupDetailResponseModel> call = apiInterface.getGroupDetail("grp-f88cb7d4-ea30-4b0b-96d8-ea29a96ec0b8");

            call.enqueue(new Callback<GroupDetailResponseModel>() {
                @Override
                public void onResponse(Call<GroupDetailResponseModel> call, Response<GroupDetailResponseModel> response) {

                    if (response.body() != null) {
                        int x = 0;
                    } else {
                        int x = 0;
                    }

                }

                @Override
                public void onFailure(Call<GroupDetailResponseModel> call, Throwable t) {

                }
            });
            return null;
        }
    }
}
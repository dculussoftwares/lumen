package com.softwares.bannari.whatstouch.fragments.groupFragment;

import android.content.Intent;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.api.APIClient;
import com.softwares.bannari.whatstouch.api.APIInterface;
import com.softwares.bannari.whatstouch.api.ConnectionsResponseModel;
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
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";
    AsyncTask<Void, Void, String> loadGroupDetailTask;

    private ImageView groupImageView;
    private TextView groupNameTextView, noOfJoinsTextView;
    private Chip categoryChip;
    private ChipGroup tagsChipGroup;
    private CardView whatsAppCardView, telegramCardView;


    public GroupDetailFragment() {
        // Required empty public constructor
    }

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

        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_group_detail, container, false);

        groupImageView = view.findViewById(R.id.group_detail_group_image);
        groupNameTextView = view.findViewById(R.id.group_detail_grp_name);
        noOfJoinsTextView = view.findViewById(R.id.group_detail_grp_joins);
        categoryChip = view.findViewById(R.id.group_detail_category_chip);
        tagsChipGroup = view.findViewById(R.id.group_detail_tags_chip_group);
        whatsAppCardView = view.findViewById(R.id.group_detail_whatsapp);
        telegramCardView = view.findViewById(R.id.group_detail_telegram);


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
            Call<GroupDetailResponseModel> call = apiInterface.getGroupDetail(groupId);

            call.enqueue(new Callback<GroupDetailResponseModel>() {
                @Override
                public void onResponse(Call<GroupDetailResponseModel> call, Response<GroupDetailResponseModel> response) {

                    if (response.body() != null) {
                        GroupDetailResponseModel groupDetailResponseModel = response.body();
                        requireActivity().runOnUiThread(() -> {
                            groupNameTextView.setText(groupDetailResponseModel.groupName);
                            String noOfJoins = groupDetailResponseModel.totalNumberOfJoins + " " + getString(R.string.joins);
                            noOfJoinsTextView.setText(noOfJoins);
                            categoryChip.setText(groupDetailResponseModel.category);
                            for (String tag : groupDetailResponseModel.tags) {
                                Chip c = new Chip(requireContext());
                                c.setText(tag);
                                tagsChipGroup.addView(c);
                            }
                            boolean isWhatsAppLinkFound = false, isTelegramLinkFound = false;

                            for (ConnectionsResponseModel connectionsResponseModel : groupDetailResponseModel.connections) {
                                if (connectionsResponseModel.connectionType.equals("WHATSAPP")) {
                                    isWhatsAppLinkFound = true;
                                    whatsAppCardView.setOnClickListener(v -> {
                                        Intent intentWhatsapp = new Intent(Intent.ACTION_VIEW);
                                        String url = connectionsResponseModel.link;
                                        intentWhatsapp.setData(Uri.parse(url));
                                        intentWhatsapp.setPackage("com.whatsapp");
                                        startActivity(intentWhatsapp);
                                    });
                                }

                                if (connectionsResponseModel.connectionType.equals("TELEGRAM")) {
                                    isTelegramLinkFound = true;
                                    telegramCardView.setOnClickListener(v -> {
                                        Intent telegramIntent = new Intent(Intent.ACTION_VIEW);
                                        String url = connectionsResponseModel.link;
                                        telegramIntent.setData(Uri.parse(url));
                                        telegramIntent.setPackage("org.telegram.messenger");
                                        startActivity(telegramIntent);
                                    });
                                }

                            }

                            if (!isTelegramLinkFound) {
                                telegramCardView.setVisibility(View.GONE);
                            }
                            if (!isWhatsAppLinkFound) {
                                whatsAppCardView.setVisibility(View.GONE);
                            }

                            Glide.with(requireContext())
                                    .load(groupDetailResponseModel.imageKey)
                                    .into(groupImageView);

//                            Glide.with(holder.itemView)
//                                    .load(groupResponse.imageKey)
//                                    .into(holder.thumbnailImageView);
//                            Glide.with(context)
//                                    .load(application_ads.getApplicationIcon())
//                                    .override(holder.applicationIcon.getWidth(), holder.applicationIcon.getHeight())
//                                    .into(holder.applicationIcon);

                        });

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
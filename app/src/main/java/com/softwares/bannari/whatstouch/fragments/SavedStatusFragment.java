package com.softwares.bannari.whatstouch.fragments;

import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_ACTION_STATUS;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_PROGRESS_ACTION;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_PROGRESS_COUNT;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.ybq.android.spinkit.style.Wave;
import com.google.android.ads.nativetemplates.TemplateView;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.Activity.ViewPagerActivity;
import com.softwares.bannari.whatstouch.Interface.OnClick;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.Utils.GalleryManager;
import com.softwares.bannari.whatstouch.Utils.Util;
import com.softwares.bannari.whatstouch.adapters.GalleryAdapter;
import com.softwares.bannari.whatstouch.helpers.DeleteActionDialog;
import com.softwares.bannari.whatstouch.helpers.MultiSelectionListners;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.models.ViewPagerModel;
import com.softwares.bannari.whatstouch.models.WhatsappType;
import com.softwares.bannari.whatstouch.tasks.DeleteService;
import com.softwares.bannari.whatstouch.tasks.LoadAdsTasks;

import java.io.File;
import java.util.ArrayList;

public class SavedStatusFragment extends Fragment {
    private DeleteActionDialog deleteActionDialog;
    GalleryAdapter galleryAdapter;
    ChipGroup mediaTypeChipGroup;
    ProgressBar galleryLoadingProgressBar;
    private RecyclerView galleryRecyclerView;
    private TextView shotsCount;
    private LayoutAnimationController animationController;
    private View savedStatusEmpty;
    TextView emptyMsgForSavedStatus, noOfSelectedItem;
    ImageButton shareBtn;
    LoadAdsTasks loadAdsTask;
    LoadGalleryTask loadGalleryTask;
    TemplateView templateAdsView;
    private FirebaseAnalytics mFirebaseAnalytics;
    CardView removeAllSection, deleteAllSelection, downloadAllSection, shareAllSelection;
    MultiSelectionListners multiSelectionListners;
    public ArrayList<String> selectedMediaPath = new ArrayList<>();
    View selectionActionBar;

    public SavedStatusFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mFirebaseAnalytics = FirebaseAnalytics.getInstance(getContext());
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, "SavedScreen");
        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);
        getActivity().registerReceiver(deleteBroadcastReciver, new IntentFilter(DELETE_JOB_PROGRESS_ACTION));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        return inflater.inflate(R.layout.fragment_saved_status, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        galleryRecyclerView = view.findViewById(R.id.galleryViewRecyclerView);
        galleryLoadingProgressBar = view.findViewById(R.id.galleryViewProgress);
        shotsCount = view.findViewById(R.id.shots_count);
        animationController = AnimationUtils.loadLayoutAnimation(getActivity(), R.anim.layout_animation_from_bottom);
        mediaTypeChipGroup = view.findViewById(R.id.media_chip_group);
        savedStatusEmpty = view.findViewById(R.id.application_saved_status_list_empty);
        emptyMsgForSavedStatus = view.findViewById(R.id.empty_message);
        shareBtn = view.findViewById(R.id.share_button);
        templateAdsView = view.findViewById(R.id.my_template);
        templateAdsView.setVisibility(View.GONE);
        removeAllSection = view.findViewById(R.id.remove_all_selected);
        deleteAllSelection = view.findViewById(R.id.delete_all_selected);
        shareAllSelection = view.findViewById(R.id.share_all_selected);
        downloadAllSection = view.findViewById(R.id.download_all_selected);
        selectionActionBar = view.findViewById(R.id.selection_action_bar);
        noOfSelectedItem = view.findViewById(R.id.no_of_selected_item);
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        galleryLoadingProgressBar.setIndeterminateDrawable(new Wave());
        galleryRecyclerView.setHasFixedSize(true);
        galleryRecyclerView.setLayoutManager(new GridLayoutManager(getActivity(), 3));
        savedStatusEmpty.setVisibility(View.GONE);
        emptyMsgForSavedStatus.setText(R.string.saved_empty_msg);
        shareBtn.setOnClickListener(v -> {
            Util.shareText(getActivity(), getActivity().getResources().getString(R.string.sharing_msg));
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_application_link_share", buttonBundles);
        });
        mediaTypeChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, savedStatusEmpty, selectionActionBar);
            loadGalleryTask.execute();
        });

        removeAllSection.setOnClickListener(v -> {
            galleryAdapter.removeAllItems();
            selectedMediaPath.clear();
            loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, savedStatusEmpty, selectionActionBar);
            loadGalleryTask.execute();
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_remove_all_in_saved_status", buttonBundles);

        });
        downloadAllSection.setVisibility(View.GONE);
        shareAllSelection.setOnClickListener(v -> {


            Util.shareMultipleWithPath(selectedMediaPath, getActivity());
            selectedMediaPath.clear();

            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_share_all_in_today_status", buttonBundles);
        });
        deleteAllSelection.setOnClickListener(v -> {
            if (selectedMediaPath.size() != 0) {
                new DeleteService(selectedMediaPath, getContext()).delete();

                deleteActionDialog = new DeleteActionDialog(getString(R.string.deleting), selectedMediaPath.size() + " " + getString(R.string.items_selected), selectedMediaPath.size(), getActivity());

                deleteActionDialog.showDialog();

                galleryAdapter.notifyDataSetChanged();

                selectedMediaPath.clear();
                Toast.makeText(getContext(), getResources().getString(R.string.delete_msg), Toast.LENGTH_SHORT).show();
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
                mFirebaseAnalytics.logEvent("btn_delete_all_in_saved_status", buttonBundles);

            }

        });

        multiSelectionListners = new MultiSelectionListners() {

            @SuppressLint("SetTextI18n")
            @Override
            public void selectedItem(String path) {

                selectedMediaPath.add(path);
                noOfSelectedItem.setText(selectedMediaPath.size() + " " + getString(R.string.selected));

            }

            @SuppressLint("SetTextI18n")
            @Override
            public void removedItem(String path) {
                selectedMediaPath.remove(path);
                noOfSelectedItem.setText(selectedMediaPath.size() + " " + getString(R.string.selected));
            }

            @Override
            public void selectActionBar(boolean visiblity) {
                if (selectionActionBar != null) {
                    if (visiblity) {
                        selectionActionBar.setVisibility(View.VISIBLE);
                    } else {
                        selectionActionBar.setVisibility(View.GONE);
                    }
                }
            }
        };
    }

    @Override
    public void onStart() {
        super.onStart();
    }

    @Override
    public void onResume() {
        super.onResume();
        selectionActionBar.setVisibility(View.GONE);
        loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, savedStatusEmpty, selectionActionBar);
        loadGalleryTask.execute();
        loadAdsTask = new LoadAdsTasks(templateAdsView, getContext(), getActivity());
        loadAdsTask.execute();
        getActivity().registerReceiver(deleteBroadcastReciver, new IntentFilter(DELETE_JOB_PROGRESS_ACTION));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (loadGalleryTask != null) {
            loadGalleryTask.cancel(true);
        }
        if (loadAdsTask != null) {
            loadAdsTask.cancel(true);
        }
        try {
            getActivity().unregisterReceiver(deleteBroadcastReciver);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SuppressLint("StaticFieldLeak")
    public class LoadGalleryTask extends AsyncTask<Void, Void, Void> {
        ChipGroup mediaTypeChipGroup;
        RecyclerView galleryRecyclerView;
        ProgressBar galleryLoadingProgressBar;
        TextView shotsCount;
        ArrayList galleryList = new ArrayList<>();
        View todayStatusEmpty, selectionAction;
        OnClick onClick = (OnClick) position -> {

            Bundle bundle = new Bundle();
            bundle.putSerializable("galleryList", galleryList);
            Intent intent = new Intent(getActivity(), ViewPagerActivity.class);
            intent.putExtra("GL", galleryList);
            intent.putExtra("position", position);
            intent.putExtra(Constants.VIEW_PAGER_MODEL, new ViewPagerModel(true, true, false, true));
            startActivity(intent);
        };
        Method method = new Method(((getActivity())), onClick);


        public LoadGalleryTask(ChipGroup mediaTypeChipGroup, RecyclerView galleryRecyclerView, ProgressBar galleryLoadingProgressBar, TextView shotsCount, View todayStatusEmpty, View selectionAction) {
            this.mediaTypeChipGroup = mediaTypeChipGroup;

            this.galleryRecyclerView = galleryRecyclerView;
            this.galleryLoadingProgressBar = galleryLoadingProgressBar;
            this.shotsCount = shotsCount;
            this.todayStatusEmpty = todayStatusEmpty;
            this.selectionAction = selectionAction;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            galleryLoadingProgressBar.setVisibility(View.VISIBLE);
            selectionAction.setVisibility(View.GONE);
        }

        @Override
        protected Void doInBackground(Void... voids) {
            String STATUS_PATH = Constants.OLD_STATUS_SAVING_PATH;

            galleryList = mediaTypeChipGroupCheckedAction(mediaTypeChipGroup.getCheckedChipId(), STATUS_PATH);

            return null;
        }

        @Override
        protected void onPostExecute(Void aVoid) {
            super.onPostExecute(aVoid);
            galleryLoadingProgressBar.setVisibility(View.GONE);
            galleryAdapter = new GalleryAdapter(method, getContext(), multiSelectionListners);
            galleryAdapter.setGallery(galleryList);
            shotsCount.setText(String.valueOf(galleryList.size()));
            if (galleryList.size() == 0) {
                todayStatusEmpty.setVisibility(View.VISIBLE);
            } else {
                todayStatusEmpty.setVisibility(View.GONE);
            }
            galleryRecyclerView.setAdapter(galleryAdapter);
            SharedPreferences sharedPref =
                    PreferenceManager.getDefaultSharedPreferences(getContext());
            boolean animationOption = sharedPref.getBoolean
                    (getResources().getString(R.string.disable_animation_key), false);
            if (animationOption) {
                galleryRecyclerView.setLayoutAnimation(animationController);
            }
            galleryAdapter.notifyDataSetChanged();

        }
    }


    private ArrayList mediaTypeChipGroupCheckedAction(int id, String STATUS_PATH) {
        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();
        if (R.id.all_media_type == id) {
            Log.i("omm", "**");
            galleryArrayList = GalleryManager.getSavedAllStatus();
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
            mFirebaseAnalytics.logEvent("btn_in_saved_status_all_media_type", buttonBundles);
        }
        if (R.id.photos_media_type == id) {
            galleryArrayList = GalleryManager.getSavedPhotoStatus();
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
            mFirebaseAnalytics.logEvent("btn_in_saved_status_photos_media_type", buttonBundles);
        }
        if (R.id.vedio_media_type == id) {
            galleryArrayList = GalleryManager.getSavedVideoStatus();
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
            mFirebaseAnalytics.logEvent("btn_in_saved_status_video_media_type", buttonBundles);
        }
        return galleryArrayList;
    }

    private BroadcastReceiver deleteBroadcastReciver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent.getExtras() != null) {
                int deletedItemCount = intent.getIntExtra(DELETE_JOB_PROGRESS_COUNT, 0);
                boolean deleteState = intent.getBooleanExtra(DELETE_JOB_ACTION_STATUS, false);
                if (deleteActionDialog != null) {
                    deleteActionDialog.setProgressValue(deletedItemCount);
                    if (deleteState == false) {
                        deleteActionDialog.dismiss();
                        loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, savedStatusEmpty, selectionActionBar);
                        loadGalleryTask.execute();
                        galleryAdapter.notifyDataSetChanged();
                    }
                }
            }
        }
    };

    @Override
    public void onPause() {
        super.onPause();
        try {
            getActivity().unregisterReceiver(deleteBroadcastReciver);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}


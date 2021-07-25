package com.softwares.bannari.whatstouch.fragments;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Environment;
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
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.ybq.android.spinkit.style.Wave;
import com.google.android.ads.nativetemplates.TemplateView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.Activity.ViewPagerActivity;
import com.softwares.bannari.whatstouch.Interface.OnClick;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.Utils.GalleryManager;
import com.softwares.bannari.whatstouch.Utils.Util;
import com.softwares.bannari.whatstouch.adapters.GalleryAdapter;
import com.softwares.bannari.whatstouch.helpers.MultiSelectionListners;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.models.ViewPagerModel;
import com.softwares.bannari.whatstouch.tasks.DownloadService;
import com.softwares.bannari.whatstouch.tasks.LoadAdsTasks;

import org.aviran.cookiebar2.CookieBar;

import java.io.File;
import java.util.ArrayList;

import static com.softwares.bannari.whatstouch.Utils.Util.openBrowser;

public class TodayStatusFragment extends Fragment {
    GalleryAdapter galleryAdapter;
    ChipGroup mediaTypeChipGroup;
    ChipGroup whatsUpTypeChipGroup;
    ProgressBar galleryLoadingProgressBar;
    private RecyclerView galleryRecyclerView;
    private TextView shotsCount;
    private LayoutAnimationController animationController;
    private View todayStatusEmpty;
    TextView emptyMsgForTodayUpdates, noOfSelectedItem;
    LoadAdsTasks loadAdsTask;
    LoadGalleryTask loadGalleryTask;
    ImageButton shareBtn;
    Chip businessWhatsupChip, normalWhatsupChip, gbWhatsupChip;
    TemplateView templateAdsView;
    private FirebaseAnalytics mFirebaseAnalytics;
    CardView removeAllSection, deleteAllSelection, downloadAllSection, shareAllSelection;
    public ArrayList<String> selectedMediaPath = new ArrayList<>();
    View selectionActionBar;
    MultiSelectionListners multiSelectionListners;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mFirebaseAnalytics = FirebaseAnalytics.getInstance(getContext());
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, "TodayStatusScreen");
        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);
    }

    public TodayStatusFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        return inflater.inflate(R.layout.fragment_today_status, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        galleryRecyclerView = view.findViewById(R.id.galleryViewRecyclerView);
        galleryLoadingProgressBar = view.findViewById(R.id.galleryViewProgress);
        shotsCount = view.findViewById(R.id.shots_count);
        whatsUpTypeChipGroup = view.findViewById(R.id.whatsUpChipGroup);
        mediaTypeChipGroup = view.findViewById(R.id.media_chip_group);
        todayStatusEmpty = view.findViewById(R.id.application_today_status_list_empty);
        emptyMsgForTodayUpdates = view.findViewById(R.id.empty_message);
        shareBtn = view.findViewById(R.id.share_button);
        businessWhatsupChip = whatsUpTypeChipGroup.findViewById(R.id.business_whatsup_type);
        normalWhatsupChip = whatsUpTypeChipGroup.findViewById(R.id.normal_whatsup_type);
        gbWhatsupChip = whatsUpTypeChipGroup.findViewById(R.id.gb_whatsup_type);
        templateAdsView = view.findViewById(R.id.my_template);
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
        animationController = AnimationUtils.loadLayoutAnimation(getActivity(), R.anim.layout_animation_from_bottom);
        todayStatusEmpty.setVisibility(View.GONE);
        emptyMsgForTodayUpdates.setText(R.string.today_empty_msg);
        shareBtn.setOnClickListener(v -> {
            Util.shareText(getActivity(), getActivity().getResources().getString(R.string.sharing_msg));
            Bundle bundle = new Bundle();
            bundle.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_application_link_share", bundle);
        });

        if (!Constants.getConstants((getContext())).isNormalWhatsupInstalled) {
            normalWhatsupChip.setActivated(false);
            normalWhatsupChip.setOnClickListener(v -> CookieBar.build(getActivity())
                    .setTitle(R.string.toast_n_wh_tittle)
                    .setMessage(R.string.toast_body)
                    .setIcon(R.drawable.whatsapp_normal)
                    .setIconAnimation(R.animator.iconspin)
                    .setTitleColor(R.color.fancyTitle)
                    .setActionColor(R.color.fancyAction)
                    .setMessageColor(R.color.white)
                    .setBackgroundColor(R.color.fancyBackground)
                    .setDuration(5000)
                    .setCookiePosition(CookieBar.BOTTOM)
                    .setAction(R.string.toast_install, () -> openBrowser(getResources().getString(R.string.n_whatsup_link), getContext()))
                    .show());
            normalWhatsupChip.setChipBackgroundColor(ColorStateList.valueOf(Color.GRAY));
            normalWhatsupChip.setTextColor(ColorStateList.valueOf(Color.WHITE));
        }
        if (!Constants.getConstants(getContext()).isWhatsupBusinessInstalled) {
            businessWhatsupChip.setActivated(false);
            businessWhatsupChip.setOnClickListener(v -> CookieBar.build(getActivity())
                    .setTitle(R.string.toast_b_wh_tittle)
                    .setMessage(R.string.toast_body)
                    .setIcon(R.drawable.whatsapp_business)
                    .setIconAnimation(R.animator.iconspin)
                    .setTitleColor(R.color.fancyTitle)
                    .setActionColor(R.color.fancyAction)
                    .setMessageColor(R.color.white)
                    .setBackgroundColor(R.color.fancyBackground)
                    .setDuration(5000)
                    .setCookiePosition(CookieBar.BOTTOM)
                    .setAction(R.string.toast_install, () -> openBrowser(getResources().getString(R.string.b_whatsup_link), getContext()))
                    .show());
            businessWhatsupChip.setChipBackgroundColor(ColorStateList.valueOf(Color.GRAY));
            businessWhatsupChip.setTextColor(ColorStateList.valueOf(Color.WHITE));
        }
        if (!Constants.getConstants(getContext()).isGBWhatsupInstalled) {
            gbWhatsupChip.setActivated(false);
            gbWhatsupChip.setOnClickListener(v -> CookieBar.build(getActivity())
                    .setTitle(R.string.toast_gb_wh_tittle)
                    .setMessage(R.string.toast_gb_wh_body)
                    .setIcon(R.drawable.whatsapp_gb)
                    .setIconAnimation(R.animator.iconspin)
                    .setTitleColor(R.color.fancyTitle)
                    .setActionColor(R.color.fancyAction)
                    .setMessageColor(R.color.white)
                    .setBackgroundColor(R.color.fancyBackground)
                    .setDuration(5000)
                    .setCookiePosition(CookieBar.BOTTOM)
                    .setAction(R.string.toast_install, () -> openBrowser(getResources().getString(R.string.gb_whatsup_link), getContext()))
                    .show());
            gbWhatsupChip.setChipBackgroundColor(ColorStateList.valueOf(Color.GRAY));
            gbWhatsupChip.setTextColor(ColorStateList.valueOf(Color.WHITE));
        }
        whatsUpTypeChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar);
            loadGalleryTask.execute();
        });

        mediaTypeChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar);
            loadGalleryTask.execute();
        });

        removeAllSection.setOnClickListener(v -> {
            galleryAdapter.removeAllItems();
            selectedMediaPath.clear();
            loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar);
            loadGalleryTask.execute();
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_remove_all_in_today_status", buttonBundles);

        });
        downloadAllSection.setOnClickListener(v -> {
            if (selectedMediaPath.size() != 0) {
                new DownloadService(selectedMediaPath, getContext()).download();
                loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar);
                loadGalleryTask.execute();
                selectedMediaPath.clear();
            }
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_download_all_in_today_status", buttonBundles);
        });
        shareAllSelection.setOnClickListener(v -> {
            Util.shareMultipleWithPath(selectedMediaPath, getActivity());
            selectedMediaPath.clear();
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_share_all_in_today_status", buttonBundles);
        });
        deleteAllSelection.setOnClickListener(v -> {
            if (selectedMediaPath.size() != 0) {
                for (String path : selectedMediaPath) {
                    Util.deleteFiles(new File(path));
                }
            }
            loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar);
            loadGalleryTask.execute();
            selectedMediaPath.clear();
            Toast.makeText(getContext(), getResources().getString(R.string.delete_msg), Toast.LENGTH_SHORT).show();
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_delete_all_in_today_status", buttonBundles);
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
        loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar);
        loadGalleryTask.execute();
        loadAdsTask = new LoadAdsTasks(templateAdsView, getContext(), getActivity());
        loadAdsTask.execute();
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
    }

    @SuppressLint("StaticFieldLeak")
    public class LoadGalleryTask extends AsyncTask<Void, Void, Void> {
        ChipGroup mediaTypeChipGroup;
        ChipGroup whatsUpTypeChipGroup;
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
            intent.putExtra(Constants.VIEW_PAGER_MODEL, new ViewPagerModel(true, true, true, true));
            startActivity(intent);
        };
        Method method = new Method(((getActivity())), onClick);


        public LoadGalleryTask(ChipGroup mediaTypeChipGroup, ChipGroup whatsUpTypeChipGroup, RecyclerView galleryRecyclerView, ProgressBar galleryLoadingProgressBar, TextView shotsCount, View todayStatusEmpty, View selectionAction) {
            this.mediaTypeChipGroup = mediaTypeChipGroup;
            this.whatsUpTypeChipGroup = whatsUpTypeChipGroup;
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
            String STATUS_PATH = whatsUpTypeChipGroupCheckedAction(whatsUpTypeChipGroup.getCheckedChipId());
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


        private String whatsUpTypeChipGroupCheckedAction(int id) {
            String STATUS_PATH = null;
            if (R.id.normal_whatsup_type == id) {
                STATUS_PATH = Constants.NORMAL_WHATSUP_PATHs;
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_N_status_whatsup", buttonBundles);
            }
            if (R.id.business_whatsup_type == id) {
                STATUS_PATH = Constants.BUSINESS_WHATSUP_PATHs;
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_B_status_whatsup", buttonBundles);
            }
            if (R.id.gb_whatsup_type == id) {
                STATUS_PATH = Constants.GB_WHATSUP_PATHs;
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_GB_status_whatsup", buttonBundles);
            }
            return STATUS_PATH;
        }

        private ArrayList mediaTypeChipGroupCheckedAction(int id, String STATUS_PATH) {
            ArrayList galleryArrayList = new ArrayList<>();
            if (R.id.all_media_type == id) {
                galleryArrayList = GalleryManager.getStatus(STATUS_PATH,getContext());
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_status_all_media", buttonBundles);
            }
            if (R.id.photos_media_type == id) {
                galleryArrayList = GalleryManager.getPhotoStatus(STATUS_PATH);
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_status_photos_media", buttonBundles);
            }
            if (R.id.vedio_media_type == id) {
                galleryArrayList = GalleryManager.getVedioStatus(STATUS_PATH);
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_status_video_media", buttonBundles);
            }
            return galleryArrayList;
        }

    }


}

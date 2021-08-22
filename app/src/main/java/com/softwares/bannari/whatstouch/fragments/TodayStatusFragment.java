package com.softwares.bannari.whatstouch.fragments;

import static android.content.Context.MODE_PRIVATE;
import static com.softwares.bannari.whatstouch.utils.Util.openBrowser;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_ACTION_STATUS;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_PROGRESS_ACTION;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_PROGRESS_COUNT;
import static com.softwares.bannari.whatstouch.models.Constants.WHATSAPP_URIS;
import static com.softwares.bannari.whatstouch.models.WhatsappType.BusinessWhatsapp;
import static com.softwares.bannari.whatstouch.models.WhatsappType.GBWhatsapp;
import static com.softwares.bannari.whatstouch.models.WhatsappType.NormalWhatsapp;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.storage.StorageManager;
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
import androidx.lifecycle.LifecycleObserver;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.ybq.android.spinkit.style.Wave;
import com.google.android.ads.nativetemplates.TemplateView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.activity.ViewPagerActivity;
import com.softwares.bannari.whatstouch.onclick.OnClick;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.utils.GalleryManager;
import com.softwares.bannari.whatstouch.utils.Util;
import com.softwares.bannari.whatstouch.adapters.GalleryAdapter;
import com.softwares.bannari.whatstouch.helpers.ActionDialog;
import com.softwares.bannari.whatstouch.helpers.DeleteActionDialog;
import com.softwares.bannari.whatstouch.helpers.DialogClickListener;
import com.softwares.bannari.whatstouch.helpers.MultiSelectionListners;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.models.ViewPagerModel;
import com.softwares.bannari.whatstouch.models.WhatsappType;
import com.softwares.bannari.whatstouch.tasks.DeleteService;
import com.softwares.bannari.whatstouch.tasks.DownloadService;
import com.softwares.bannari.whatstouch.tasks.LoadAdsTasks;

import org.aviran.cookiebar2.CookieBar;

import java.util.ArrayList;

public class TodayStatusFragment extends Fragment implements LifecycleObserver {
    private DeleteActionDialog deleteActionDialog;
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
    public final ArrayList<String> selectedMediaPath = new ArrayList<>();

    View selectionActionBar;
    MultiSelectionListners multiSelectionListners;
    ActionDialog actionDialog;
    private final int requestCodeForNormalWhatsapp = 1400;
    private final int requestCodeForBusinessWhatsapp = 1401;
    private final int requestCodeForGBWhatsapp = 1402;
    private int requestCodeForPermission = 0;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        requireActivity().registerReceiver(deleteBroadcastReciver, new IntentFilter(DELETE_JOB_PROGRESS_ACTION));

        mFirebaseAnalytics = FirebaseAnalytics.getInstance(requireContext());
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
//        galleryLoadingProgressBar.setBackgroundColor(getActivity().getResources().getColor(R.color.sky_blue));
        galleryRecyclerView.setHasFixedSize(true);
        galleryRecyclerView.setLayoutManager(new GridLayoutManager(getActivity(), 3));
        animationController = AnimationUtils.loadLayoutAnimation(getActivity(), R.anim.layout_animation_from_bottom);
        todayStatusEmpty.setVisibility(View.GONE);
        emptyMsgForTodayUpdates.setText(R.string.today_empty_msg);
        shareBtn.setOnClickListener(v -> {
            Util.shareText(requireActivity(),
                    requireActivity().getResources().getString(R.string.sharing_msg));
            Bundle bundle = new Bundle();
            bundle.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_application_link_share", bundle);
        });

        if (!Constants.getConstants((requireContext())).isNormalWhatsupInstalled) {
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
        if (!Constants.getConstants(requireContext()).isWhatsupBusinessInstalled) {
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
        if (!Constants.getConstants(requireContext()).isGBWhatsupInstalled) {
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
            WhatsappType whatsappType = whatsUpTypeChipGroupCheckedAction(whatsUpTypeChipGroup.getCheckedChipId());
            loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar, whatsappType);
            loadGalleryTask.execute();
        });

        mediaTypeChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            WhatsappType whatsappType = whatsUpTypeChipGroupCheckedAction(whatsUpTypeChipGroup.getCheckedChipId());
            loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar, whatsappType);
            loadGalleryTask.execute();
        });

        removeAllSection.setOnClickListener(v -> {
            galleryAdapter.removeAllItems();
            selectedMediaPath.clear();

            WhatsappType whatsappType = whatsUpTypeChipGroupCheckedAction(whatsUpTypeChipGroup.getCheckedChipId());
            loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar, whatsappType);
            loadGalleryTask.execute();
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_remove_all_in_today_status", buttonBundles);

        });
        downloadAllSection.setOnClickListener(v -> {
            if (selectedMediaPath.size() != 0) {
                new DownloadService(selectedMediaPath, getContext()).download();
                WhatsappType whatsappType = whatsUpTypeChipGroupCheckedAction(whatsUpTypeChipGroup.getCheckedChipId());
                loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar, whatsappType);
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
                new DeleteService(selectedMediaPath, getContext()).delete();
                deleteActionDialog = new DeleteActionDialog(getString(R.string.deleting), selectedMediaPath.size() + " " + getString(R.string.items_selected), selectedMediaPath.size(), getActivity());
                deleteActionDialog.showDialog();

                selectedMediaPath.clear();
                Toast.makeText(getContext(), getResources().getString(R.string.delete_msg), Toast.LENGTH_SHORT).show();
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
                mFirebaseAnalytics.logEvent("btn_delete_all_in_today_status", buttonBundles);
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
        WhatsappType whatsappType = whatsUpTypeChipGroupCheckedAction(whatsUpTypeChipGroup.getCheckedChipId());
        loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar, whatsappType);
        loadGalleryTask.execute();
        loadAdsTask = new LoadAdsTasks(templateAdsView, getContext(), getActivity());
        loadAdsTask.execute();

        requireActivity().registerReceiver(deleteBroadcastReciver, new IntentFilter(DELETE_JOB_PROGRESS_ACTION));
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
            requireActivity().unregisterReceiver(deleteBroadcastReciver);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void checkPermissionExists(WhatsappType whatsappType) {


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

            SharedPreferences preferences = requireContext().getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
            String uriString = preferences.getString(whatsappType.toString(), null);
            StorageManager sm = (StorageManager) requireContext().getSystemService(Context.STORAGE_SERVICE);

            if (uriString == null) {
                actionDialog = new ActionDialog(getResources().getString(R.string.external_file_access_title), getResources().getString(R.string.external_file_access_subject)
                        , getResources().getString(R.string.external_file_access_positive), getResources().getString(R.string.external_file_access_negative), R.drawable.documenturipermission,
                        getActivity(), new DialogClickListener() {
                    @Override
                    public void positiveClick(ActionDialog actionDialog) {
                        actionDialog.dismiss();

                        Intent intent = sm.getPrimaryStorageVolume().createOpenDocumentTreeIntent();
                        String startDir = NormalWhatsapp.getNewStatusUriPath();
                        if (whatsappType == NormalWhatsapp) {
                            startDir = NormalWhatsapp.getNewStatusUriPath();
                            requestCodeForPermission = requestCodeForNormalWhatsapp;
                        } else if (whatsappType == BusinessWhatsapp) {
                            startDir = BusinessWhatsapp.getNewStatusUriPath();
                            requestCodeForPermission = requestCodeForBusinessWhatsapp;
                        } else if (whatsappType == GBWhatsapp) {
                            startDir = GBWhatsapp.getNewStatusUriPath();
                            requestCodeForPermission = requestCodeForGBWhatsapp;
                        }

                        Uri uri = intent.getParcelableExtra("android.provider.extra.INITIAL_URI");
                        String scheme = uri.toString();
                        scheme = scheme.replace("/root/", "/document/");
                        scheme += "%3A" + startDir;
                        uri = Uri.parse(scheme);
                        intent.putExtra("android.provider.extra.INITIAL_URI", uri);
                        startActivityForResult(intent, requestCodeForPermission);
                    }

                    @Override
                    public void negativeClick(ActionDialog actionDialog) {
                        actionDialog.dismiss();
                    }

                    @Override
                    public void doNotAskAgain(boolean status) {
                        Log.i("Omm", status + "");
                    }
                }, false);
                actionDialog.showDialog();
            }
        }
    }

    private WhatsappType whatsUpTypeChipGroupCheckedAction(int id) {
        WhatsappType whatsappType = null;
        if (R.id.normal_whatsup_type == id) {
            whatsappType = NormalWhatsapp;
            if (Constants.getConstants(requireContext()).isNormalWhatsupInstalled)
                checkPermissionExists(whatsappType);
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
            mFirebaseAnalytics.logEvent("btn_in_today_N_status_whatsup", buttonBundles);
        }
        if (R.id.business_whatsup_type == id) {
            whatsappType = BusinessWhatsapp;
            if (Constants.getConstants(requireContext()).isWhatsupBusinessInstalled)
                checkPermissionExists(whatsappType);
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
            mFirebaseAnalytics.logEvent("btn_in_today_B_status_whatsup", buttonBundles);
        }
        if (R.id.gb_whatsup_type == id) {
            whatsappType = GBWhatsapp;
            if (Constants.getConstants(requireContext()).isGBWhatsupInstalled)
                checkPermissionExists(whatsappType);
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
            mFirebaseAnalytics.logEvent("btn_in_today_GB_status_whatsup", buttonBundles);
        }
        return whatsappType;
    }

    @SuppressLint("StaticFieldLeak")
    public class LoadGalleryTask extends AsyncTask<Void, Void, Void> {
        final ChipGroup mediaTypeChipGroup;
        final ChipGroup whatsUpTypeChipGroup;
        final RecyclerView galleryRecyclerView;
        final ProgressBar galleryLoadingProgressBar;
        final TextView shotsCount;
        ArrayList galleryList = new ArrayList<>();
        final View todayStatusEmpty;
        final View selectionAction;
        private final WhatsappType whatsappType;
        final OnClick onClick = (OnClick) position -> {

            Bundle bundle = new Bundle();
            bundle.putSerializable("galleryList", galleryList);
            Intent intent = new Intent(getActivity(), ViewPagerActivity.class);
            intent.putExtra("GL", galleryList);
            intent.putExtra("position", position);
            intent.putExtra(Constants.VIEW_PAGER_MODEL, new ViewPagerModel(true, true, true, true));
            startActivity(intent);
        };
        final Method method = new Method(((requireActivity())), onClick);


        public LoadGalleryTask(ChipGroup mediaTypeChipGroup, ChipGroup whatsUpTypeChipGroup, RecyclerView galleryRecyclerView, ProgressBar galleryLoadingProgressBar, TextView shotsCount, View todayStatusEmpty, View selectionAction, WhatsappType whatsappType) {
            this.mediaTypeChipGroup = mediaTypeChipGroup;
            this.whatsUpTypeChipGroup = whatsUpTypeChipGroup;
            this.galleryRecyclerView = galleryRecyclerView;
            this.galleryLoadingProgressBar = galleryLoadingProgressBar;
            this.shotsCount = shotsCount;
            this.todayStatusEmpty = todayStatusEmpty;
            this.selectionAction = selectionAction;
            this.whatsappType = whatsappType;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            requireActivity().runOnUiThread(()->{
                galleryLoadingProgressBar.setVisibility(View.VISIBLE);
                selectionAction.setVisibility(View.GONE);
            });

        }

        @Override
        protected Void doInBackground(Void... voids) {
            galleryList = mediaTypeChipGroupCheckedAction(mediaTypeChipGroup.getCheckedChipId(), whatsappType);
            return null;
        }

        @Override
        protected void onPostExecute(Void aVoid) {
            super.onPostExecute(aVoid);
            requireActivity().runOnUiThread(()->{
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

                galleryAdapter.notifyDataSetChanged();

                SharedPreferences sharedPref =
                        PreferenceManager.getDefaultSharedPreferences(getContext());
                boolean animationOption = sharedPref.getBoolean
                        (getResources().getString(R.string.disable_animation_key), false);
                if (animationOption) {
                    galleryRecyclerView.setLayoutAnimation(animationController);
                }
            });
        }


        private ArrayList mediaTypeChipGroupCheckedAction(int id, WhatsappType whatsappType) {
            Log.i("omm", "***" + whatsappType.toString());

            ArrayList galleryArrayList = new ArrayList<>();
            if (R.id.all_media_type == id) {
                Log.i("omm", "***All" + whatsappType.toString());
                galleryArrayList = GalleryManager.getStatus(whatsappType, requireContext());
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_status_all_media", buttonBundles);
            }
            if (R.id.photos_media_type == id) {
                Log.i("omm", "***Photo" + whatsappType.toString());
                galleryArrayList = GalleryManager.getPhotoStatus(whatsappType, requireContext());
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_status_photos_media", buttonBundles);
            }
            if (R.id.vedio_media_type == id) {
                Log.i("omm", "***Video" + whatsappType.toString());
                galleryArrayList = GalleryManager.getVedioStatus(whatsappType, requireContext());
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_status_video_media", buttonBundles);
            }
            return galleryArrayList;
        }
    }


    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable @org.jetbrains.annotations.Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        assert data != null;
        Uri uri = data.getData();
        requireActivity().getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

        if (requestCode == requestCodeForNormalWhatsapp) {
            SharedPreferences preferences = requireActivity().getApplicationContext().getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
            SharedPreferences.Editor editor = preferences.edit();
            editor.putString(NormalWhatsapp.toString(), uri.toString());
            editor.apply();
        }
        if (requestCode == requestCodeForBusinessWhatsapp) {
            SharedPreferences preferences = requireActivity().getApplicationContext().getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
            SharedPreferences.Editor editor = preferences.edit();
            editor.putString(BusinessWhatsapp.toString(), uri.toString());
            editor.apply();
        }
        if (requestCode == requestCodeForGBWhatsapp) {
            SharedPreferences preferences =  requireActivity().getApplicationContext().getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
            SharedPreferences.Editor editor = preferences.edit();
            editor.putString(GBWhatsapp.toString(), uri.toString());
            editor.apply();
        }
    }

    private final BroadcastReceiver deleteBroadcastReciver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent.getExtras() != null) {
                int deletedItemCount = intent.getIntExtra(DELETE_JOB_PROGRESS_COUNT, 0);
                boolean deleteState = intent.getBooleanExtra(DELETE_JOB_ACTION_STATUS, false);
                if (deleteActionDialog != null) {
                    deleteActionDialog.setProgressValue(deletedItemCount);
                    if (!deleteState) {
                        deleteActionDialog.dismiss();
                        WhatsappType whatsappType = whatsUpTypeChipGroupCheckedAction(whatsUpTypeChipGroup.getCheckedChipId());
                        loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar, whatsappType);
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
            requireActivity().unregisterReceiver(deleteBroadcastReciver);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

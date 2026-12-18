package com.softwares.bannari.whatstouch.fragments;

import static android.content.Context.MODE_PRIVATE;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_ACTION_STATUS;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_PROGRESS_ACTION;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_PROGRESS_COUNT;
import static com.softwares.bannari.whatstouch.models.Constants.WHATSAPP_URIS;
import static com.softwares.bannari.whatstouch.models.WhatsappType.BusinessWhatsapp;
import static com.softwares.bannari.whatstouch.models.WhatsappType.NormalWhatsapp;
import static com.softwares.bannari.whatstouch.utils.Util.openBrowser;

import android.annotation.SuppressLint;
import android.app.Activity;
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
import android.provider.DocumentsContract;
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

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleObserver;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.ybq.android.spinkit.style.Wave;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.activity.ViewPagerActivity;
import com.softwares.bannari.whatstouch.adapters.GalleryAdapter;
import com.softwares.bannari.whatstouch.helpers.ActionDialog;
import com.softwares.bannari.whatstouch.helpers.DeleteActionDialog;
import com.softwares.bannari.whatstouch.helpers.DialogClickListener;
import com.softwares.bannari.whatstouch.helpers.MultiSelectionListners;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.models.ViewPagerModel;
import com.softwares.bannari.whatstouch.models.WhatsappType;
import com.softwares.bannari.whatstouch.onclick.OnClick;
import com.softwares.bannari.whatstouch.tasks.DeleteService;
import com.softwares.bannari.whatstouch.tasks.DownloadService;
import com.softwares.bannari.whatstouch.tasks.LoadAdsTasks;
import com.softwares.bannari.whatstouch.utils.GalleryManager;
import com.softwares.bannari.whatstouch.utils.Util;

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
    Chip businessWhatsupChip, normalWhatsupChip;
//    TemplateView templateAdsView;
    private FirebaseAnalytics mFirebaseAnalytics;
    CardView removeAllSection, deleteAllSelection, downloadAllSection, shareAllSelection;
    public final ArrayList<String> selectedMediaPath = new ArrayList<>();

    View selectionActionBar;
    MultiSelectionListners multiSelectionListners;
    ActionDialog actionDialog;
    private WhatsappType pendingWhatsappType;
    private boolean receiverRegistered = false;
    private final ActivityResultLauncher<Intent> treePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                WhatsappType type = pendingWhatsappType;
                pendingWhatsappType = null;
                if (!isAdded() || type == null || result.getResultCode() != Activity.RESULT_OK
                        || result.getData() == null || result.getData().getData() == null) {
                    return;
                }
                Uri uri = result.getData().getData();
                try {
                    requireContext().getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                } catch (SecurityException | IllegalArgumentException e) {
                    Log.w("TodayStatus", "Unable to persist uri permission", e);
                    return;
                }
                requireContext().getApplicationContext().getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE)
                        .edit().putString(type.toString(), uri.toString()).apply();
                reloadGallery();
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        androidx.core.content.ContextCompat.registerReceiver(requireActivity(), deleteBroadcastReciver, new IntentFilter(DELETE_JOB_PROGRESS_ACTION), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);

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
//        templateAdsView = view.findViewById(R.id.my_template);
        removeAllSection = view.findViewById(R.id.remove_all_selected);
        deleteAllSelection = view.findViewById(R.id.delete_all_selected);
        shareAllSelection = view.findViewById(R.id.share_all_selected);
        downloadAllSection = view.findViewById(R.id.download_all_selected);
        selectionActionBar = view.findViewById(R.id.selection_action_bar);
        noOfSelectedItem = view.findViewById(R.id.no_of_selected_item);
        setupViews();
    }

    private void setupViews() {

        galleryLoadingProgressBar.setIndeterminateDrawable(new Wave());
//        galleryLoadingProgressBar.setBackgroundColor();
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
        whatsUpTypeChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            reloadGallery();
        });

        mediaTypeChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            reloadGallery();
        });

        removeAllSection.setOnClickListener(v -> {
            if (galleryAdapter != null) galleryAdapter.removeAllItems();
            selectedMediaPath.clear();

            reloadGallery();
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_remove_all_in_today_status", buttonBundles);

        });
        downloadAllSection.setOnClickListener(v -> {
            if (selectedMediaPath.size() != 0) {
                new DownloadService(new ArrayList<>(selectedMediaPath), requireContext().getApplicationContext()).download();
                reloadGallery();
                selectedMediaPath.clear();

            }
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_download_all_in_today_status", buttonBundles);

        });
        shareAllSelection.setOnClickListener(v -> {
            if (getActivity() != null) {
                Util.shareMultipleWithPath(new ArrayList<>(selectedMediaPath), getActivity());
            }
            selectedMediaPath.clear();

            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_share_all_in_today_status", buttonBundles);
        });
        deleteAllSelection.setOnClickListener(v -> {
            if (selectedMediaPath.size() != 0) {
                final ArrayList<String> toDelete = new ArrayList<>(selectedMediaPath);
                deleteActionDialog = new DeleteActionDialog(getString(R.string.deleting), toDelete.size() + " " + getString(R.string.items_selected), toDelete.size(), requireActivity());
                deleteActionDialog.showDialog();
                new DeleteService(toDelete, requireContext().getApplicationContext()).delete();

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
        reloadGallery();
        if (loadAdsTask != null) {
            loadAdsTask.cancel(true);
        }
        loadAdsTask = new LoadAdsTasks(getContext(), getActivity());
        loadAdsTask.execute();

        if (!receiverRegistered) {
            ContextCompat.registerReceiver(requireContext(), deleteBroadcastReciver,
                    new IntentFilter(DELETE_JOB_PROGRESS_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED);
            receiverRegistered = true;
        }
    }

    private void unregisterDeleteReceiver() {
        if (!receiverRegistered) return;
        receiverRegistered = false;
        try {
            requireContext().unregisterReceiver(deleteBroadcastReciver);
        } catch (Exception e) {
            Log.w("TodayStatus", "unregister failed", e);
        }
    }

    /** Reloads the gallery for the currently checked chips. Safe to call at any time. */
    private void reloadGallery() {
        if (!isAdded() || getView() == null || whatsUpTypeChipGroup == null) return;
        WhatsappType whatsappType = whatsUpTypeChipGroupCheckedAction(whatsUpTypeChipGroup.getCheckedChipId());
        if (whatsappType == null) return;
        if (loadGalleryTask != null) {
            loadGalleryTask.cancel(true);
        }
        loadGalleryTask = new LoadGalleryTask(mediaTypeChipGroup, whatsUpTypeChipGroup, galleryRecyclerView, galleryLoadingProgressBar, shotsCount, todayStatusEmpty, selectionActionBar, whatsappType);
        loadGalleryTask.execute();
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
        unregisterDeleteReceiver();
        if (actionDialog != null) {
            try {
                actionDialog.dismiss();
            } catch (Exception ignored) {
            }
            actionDialog = null;
        }
        galleryAdapter = null;
    }

    private void checkPermissionExists(WhatsappType whatsappType) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || getActivity() == null || requireActivity().isFinishing()) return;
        Context ctx = requireContext();
        if (GalleryManager.hasStatusAccess(ctx, whatsappType)) return;
        // Stale grant (revoked / app data from older install) -> forget it and ask again.
        GalleryManager.clearStatusAccess(ctx, whatsappType);

        actionDialog = new ActionDialog(getResources().getString(R.string.external_file_access_title), getResources().getString(R.string.external_file_access_subject)
                , getResources().getString(R.string.external_file_access_positive), getResources().getString(R.string.external_file_access_negative), R.drawable.documenturipermission,
                getActivity(), new DialogClickListener() {
            @Override
            public void positiveClick(ActionDialog actionDialog) {
                actionDialog.dismiss();
                launchTreePicker(whatsappType);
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

    private void launchTreePicker(WhatsappType whatsappType) {
        if (!isAdded()) return;
        try {
            StorageManager sm = (StorageManager) requireContext().getSystemService(Context.STORAGE_SERVICE);
            Intent intent = Build.VERSION.SDK_INT >= 29
                    ? sm.getPrimaryStorageVolume().createOpenDocumentTreeIntent()
                    : new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            Uri initial = null;
            try {
                initial = Build.VERSION.SDK_INT >= 33
                        ? intent.getParcelableExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.class)
                        : getInitialUriLegacy(intent);
            } catch (Exception ignored) {
            }
            if (initial != null) {
                String scheme = initial.toString().replace("/root/", "/document/") + "%3A" + whatsappType.getNewStatusUriPath();
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(scheme));
            }
            pendingWhatsappType = whatsappType;
            treePermissionLauncher.launch(intent);
        } catch (Exception e) {
            pendingWhatsappType = null;
            Log.e("TodayStatus", "Unable to open document tree picker", e);
            Toast.makeText(requireContext(), R.string.file_selection_error_msg, Toast.LENGTH_LONG).show();
        }
    }

    @SuppressWarnings("deprecation")
    private static Uri getInitialUriLegacy(Intent intent) {
        return intent.getParcelableExtra(DocumentsContract.EXTRA_INITIAL_URI);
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
        private final int checkedMediaId;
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
        private final Context appContext = requireContext().getApplicationContext();


        public LoadGalleryTask(ChipGroup mediaTypeChipGroup, ChipGroup whatsUpTypeChipGroup, RecyclerView galleryRecyclerView, ProgressBar galleryLoadingProgressBar, TextView shotsCount, View todayStatusEmpty, View selectionAction, WhatsappType whatsappType) {
            this.mediaTypeChipGroup = mediaTypeChipGroup;
            this.whatsUpTypeChipGroup = whatsUpTypeChipGroup;
            this.galleryRecyclerView = galleryRecyclerView;
            this.galleryLoadingProgressBar = galleryLoadingProgressBar;
            this.shotsCount = shotsCount;
            this.todayStatusEmpty = todayStatusEmpty;
            this.selectionAction = selectionAction;
            this.whatsappType = whatsappType;
            this.checkedMediaId = mediaTypeChipGroup.getCheckedChipId();
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            galleryLoadingProgressBar.setVisibility(View.VISIBLE);
            selectionAction.setVisibility(View.GONE);

        }

        @Override
        protected Void doInBackground(Void... voids) {
            try {
                galleryList = mediaTypeChipGroupCheckedAction(checkedMediaId, whatsappType);
            } catch (Exception e) {
                Log.e("TodayStatus", "Gallery load failed", e);
                galleryList = new ArrayList<>();
            }
            return null;
        }

        @Override
        protected void onPostExecute(Void aVoid) {
            super.onPostExecute(aVoid);
            if (!isAdded() || getView() == null || isCancelled()) return;
            {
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
                        PreferenceManager.getDefaultSharedPreferences(requireContext());
                boolean animationOption = sharedPref.getBoolean
                        (getResources().getString(R.string.disable_animation_key), false);
                if (animationOption) {
                    galleryRecyclerView.setLayoutAnimation(animationController);
                }
            }
        }


        private ArrayList mediaTypeChipGroupCheckedAction(int id, WhatsappType whatsappType) {
            ArrayList galleryArrayList = new ArrayList<>();
            if (R.id.all_media_type == id) {
                Log.i("omm", "***All" + whatsappType.toString());
                galleryArrayList = GalleryManager.getStatus(whatsappType, appContext);
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_status_all_media", buttonBundles);
            }
            if (R.id.photos_media_type == id) {
                Log.i("omm", "***Photo" + whatsappType.toString());
                galleryArrayList = GalleryManager.getPhotoStatus(whatsappType, appContext);
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_status_photos_media", buttonBundles);
            }
            if (R.id.vedio_media_type == id) {
                Log.i("omm", "***Video" + whatsappType.toString());
                galleryArrayList = GalleryManager.getVedioStatus(whatsappType, appContext);
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(id));
                mFirebaseAnalytics.logEvent("btn_in_today_status_video_media", buttonBundles);
            }
            return galleryArrayList;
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
                        reloadGallery();
                    }
                }
            }
        }
    };

    @Override
    public void onPause() {
        super.onPause();
        unregisterDeleteReceiver();
    }
}

package com.softwares.bannari.whatstouch.fragments;

import static android.content.Context.MODE_PRIVATE;
import static com.softwares.bannari.whatstouch.utils.Util.openBrowser;
import static com.softwares.bannari.whatstouch.models.Constants.WHATSAPP_URIS;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.ybq.android.spinkit.style.Wave;
//import com.google.android.ads.nativetemplates.TemplateView;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.rm.rmswitch.RMSwitch;
import com.softwares.bannari.whatstouch.activity.GroupsActvity;
import com.softwares.bannari.whatstouch.activity.ViewPagerActivity;
import com.softwares.bannari.whatstouch.api.APIClient;
import com.softwares.bannari.whatstouch.api.APIInterface;
import com.softwares.bannari.whatstouch.api.ApplicationAdsListModel;
import com.softwares.bannari.whatstouch.onclick.OnClick;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.utils.AppUtil;
import com.softwares.bannari.whatstouch.utils.CustomLinearLayoutManager;
import com.softwares.bannari.whatstouch.utils.GalleryManager;
import com.softwares.bannari.whatstouch.utils.Util;
import com.softwares.bannari.whatstouch.adapters.ApplicationAdsAdapter;
import com.softwares.bannari.whatstouch.adapters.ApplicationUsageAdapter;
import com.softwares.bannari.whatstouch.adapters.ApplicationUsagePreviewAdapter;
import com.softwares.bannari.whatstouch.adapters.GalleryCardAdapter;
import com.softwares.bannari.whatstouch.models.AppItem;
import com.softwares.bannari.whatstouch.models.AppUsageModel;
import com.softwares.bannari.whatstouch.models.ApplicationAdsModel;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.models.ViewPagerModel;
import com.softwares.bannari.whatstouch.models.WhatsappType;
import com.softwares.bannari.whatstouch.tasks.LoadAdsTasks;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import bot.box.appusage.contract.PackageContracts;
import bot.box.appusage.handler.Monitor;
import bot.box.appusage.model.AppData;
import bot.box.appusage.utils.DurationRange;
import retrofit2.Call;
import retrofit2.Callback;
import ru.tinkoff.scrollingpagerindicator.ScrollingPagerIndicator;


public class HomeScreenFragment extends Fragment {
    RecyclerView applicationAdsRecyclerView, appUsageRecyclerView, appUsagePreviewRecyclerView, lastUpdatesRecyclerView;
    View applicationUsagePreviewLayout, emptyMsgLayout, applicationUsageEmptyMsgLayout;
    ApplicationAdsAdapter applicationAdsAdapter;
    ApplicationUsageAdapter applicationUsageAdapter;
    List<ApplicationAdsModel> applicationAdsModelList;
    ArrayList<AppUsageModel> appUsageArrayList;
    LinearLayout todayStatusFeatureList, savedStatusFeatureList, videoSlicerFeatureList, groupStatusFeatureList;
    ArrayList<MediaModel> lastUpdatesGalleryArraylist;
    ApplicationUsagePreviewAdapter applicationUsagePreviewAdapter;
    ProgressBar latestUpdatesProgressBar;
    ScrollingPagerIndicator lastUpdatesIndicator;
    TextView emptyMsgForLatestUpdates, viewAll, latestUpdatesTextView;
    LatestUpdatesTask latestUpdatesTask;
    LoadAdsTasks loadAdsTask;
    RMSwitch permissionSwitch;
    ImageButton shareBtn;
    ScrollingPagerIndicator applicationAdsIndicator, appUsagePreviewIndicator;
    ArrayList<String> appUsagePreviewArrayList;
    //    TemplateView templateAdsView;
    private FirebaseAnalytics mFirebaseAnalytics;
    LoadAdsFromWebTask loadAdsFromWebTask;


    public HomeScreenFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mFirebaseAnalytics = FirebaseAnalytics.getInstance(requireContext());
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, "HomeScreen");
        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);

    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        return inflater.inflate(R.layout.fragment_home, container, false);

    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        applicationUsageEmptyMsgLayout = view.findViewById(R.id.application_usage_list_empty);
        viewAll = view.findViewById(R.id.viewAll);
        emptyMsgForLatestUpdates = view.findViewById(R.id.empty_message);
        permissionSwitch = view.findViewById(R.id.application_usage_switch);
        applicationAdsRecyclerView = view.findViewById(R.id.applicationAds_recycler);
        shareBtn = view.findViewById(R.id.share_button);

        appUsageRecyclerView = view.findViewById(R.id.app_usage_recycler_view);
        appUsagePreviewRecyclerView = view.findViewById(R.id.application_usage_preview_recycler_view);
        applicationUsagePreviewLayout = view.findViewById(R.id.application_usage_preview_container);
        emptyMsgLayout = view.findViewById(R.id.empty_msg_view);
        applicationAdsIndicator = view.findViewById(R.id.application_ads_indicator);
        appUsagePreviewIndicator = view.findViewById(R.id.application_usage_preview_indicator);
        latestUpdatesProgressBar = view.findViewById(R.id.galleryViewProgress);
        lastUpdatesRecyclerView = view.findViewById(R.id.galleryViewRecyclerView);
        lastUpdatesIndicator = view.findViewById(R.id.galler_view_indicator);
//        templateAdsView = view.findViewById(R.id.my_template);
        todayStatusFeatureList = view.findViewById(R.id.today_status_from_feature_list);
        savedStatusFeatureList = view.findViewById(R.id.saved_status_from_feature_list);
        groupStatusFeatureList = view.findViewById(R.id.group_from_feature_list);
        videoSlicerFeatureList = view.findViewById(R.id.video_slicer_from_feature_list);
        latestUpdatesTextView = view.findViewById(R.id.latestUpdatesTextView);


    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        viewAll.setOnClickListener(v -> {
            openBrowser(Constants.VIEW_ALL_URL, getContext());
            Bundle bundle = new Bundle();
            bundle.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_view_all", bundle);
        });
        applicationUsageEmptyMsgLayout.setVisibility(View.GONE);


        appUsagePreviewArrayList = new ArrayList<>();
        appUsagePreviewArrayList.add(getURLForResource(R.drawable.usage_enable));
        appUsagePreviewArrayList.add(getURLForResource(R.drawable.usageaccesshelper));
        emptyMsgForLatestUpdates.setText(R.string.latest_updates_empty_msg);

        permissionSwitch.setChecked(false);
        permissionSwitch.addSwitchObserver((switchView, isChecked) -> {
            if (isChecked) {
                Monitor.requestUsagePermission();
                Bundle bundle = new Bundle();
                bundle.putString("permission", "enabled");
                mFirebaseAnalytics.logEvent("usage_permission", bundle);
            }
            Bundle bundle = new Bundle();
            bundle.putString("permission", "disabled");
            mFirebaseAnalytics.logEvent("usage_permission", bundle);
        });
        shareBtn.setOnClickListener((v) -> {
            Util.shareText(requireActivity(), requireActivity().getResources().getString(R.string.sharing_msg));
            Bundle bundle = new Bundle();
            bundle.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_application_link_share", bundle);
        });

        if (Monitor.hasUsagePermission()) {
            applicationUsagePreviewLayout.setVisibility(View.GONE);
        } else {
            applicationUsagePreviewLayout.setVisibility(View.VISIBLE);
        }

        latestUpdatesProgressBar.setIndeterminateDrawable(new Wave());

        todayStatusFeatureList.setOnClickListener(v -> {
            loadFragment(new TodayStatusFragment());
            Bundle bundle = new Bundle();
            bundle.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_feature_list_today_status", bundle);
        });
        savedStatusFeatureList.setOnClickListener(v -> {
            loadFragment(new SavedStatusFragment());
            Bundle bundle = new Bundle();
            bundle.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_feature_list_saved_status", bundle);
        });
        videoSlicerFeatureList.setOnClickListener(v -> {
            loadFragment(new VideoSlicerFragment());
            Bundle bundle = new Bundle();
            bundle.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_feature_list_video_status", bundle);
        });

        groupStatusFeatureList.setOnClickListener(v -> {
            Intent intent = new Intent(getActivity(), GroupsActvity.class);
//            EditText editText = (EditText) findViewById(R.id.editTextTextPersonName);
//            String message = editText.getText().toString();
//            intent.putExtra(EXTRA_MESSAGE, message);
            startActivity(intent);
//            loadFragment(new SavedStatusFragment());
            Bundle bundle = new Bundle();
            bundle.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_feature_list_saved_status", bundle);
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        final int speedScroll = 4000;
        appUsageArrayList = new ArrayList<>();
        lastUpdatesGalleryArraylist = new ArrayList<>();

        applicationAdsModelList = loadApplicationAdsListFromWebAndLocal();

        applicationAdsAdapter = new ApplicationAdsAdapter(applicationAdsModelList, getActivity());
        final Handler applicationAdsHandler = new Handler(Looper.getMainLooper());
        final Runnable applicationAdsRunnable = new Runnable() {
            int count = 0;
            boolean flag = true;

            @Override
            public void run() {
                if (count < applicationAdsAdapter.getItemCount()) {
                    if (count == applicationAdsAdapter.getItemCount() - 1) {
                        flag = false;
                    } else if (count == 0) {
                        flag = true;
                    }
                    if (flag) count++;
                    else count = 0;

                    applicationAdsRecyclerView.smoothScrollToPosition(count);
                    applicationAdsHandler.postDelayed(this, speedScroll);
                }
            }
        };
        applicationAdsHandler.postDelayed(applicationAdsRunnable, speedScroll);
        applicationAdsRecyclerView.setLayoutManager(new CustomLinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        applicationAdsRecyclerView.setAdapter(applicationAdsAdapter);
        loadAdsFromWebTask = new LoadAdsFromWebTask(applicationAdsModelList, applicationAdsAdapter);
        loadAdsFromWebTask.execute();

        applicationAdsIndicator.attachToRecyclerView(applicationAdsRecyclerView);


        applicationUsagePreviewAdapter = new ApplicationUsagePreviewAdapter(getContext(), appUsagePreviewArrayList);
        appUsagePreviewRecyclerView.setHasFixedSize(true);
        final Handler applicationUsagePreviewHandler = new Handler(Looper.getMainLooper());
        final Runnable applicationUsagePreviewRunnable = new Runnable() {
            int count = 0;
            boolean flag = true;

            @Override
            public void run() {
                if (count < applicationUsagePreviewAdapter.getItemCount()) {
                    if (count == applicationUsagePreviewAdapter.getItemCount() - 1) {
                        flag = false;
                    } else if (count == 0) {
                        flag = true;
                    }
                    if (flag) count++;
                    else count = 0;

                    appUsagePreviewRecyclerView.smoothScrollToPosition(count);
                    applicationAdsHandler.postDelayed(this, speedScroll);
                }
            }
        };
        applicationUsagePreviewHandler.postDelayed(applicationUsagePreviewRunnable, speedScroll);
        appUsagePreviewRecyclerView.setLayoutManager(new CustomLinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        appUsagePreviewRecyclerView.setAdapter(applicationUsagePreviewAdapter);
        applicationUsagePreviewAdapter.notifyDataSetChanged();
        appUsagePreviewIndicator.attachToRecyclerView(appUsagePreviewRecyclerView);

        latestUpdatesProgressBar.setVisibility(View.GONE);
        lastUpdatesRecyclerView.setHasFixedSize(true);
        lastUpdatesRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));


    }

    @Override
    public void onResume() {
        super.onResume();
        if (Monitor.hasUsagePermission()) {
            initAppUsage();
        } else {
            permissionSwitch.setChecked(false);
        }
        if (applicationUsagePreviewLayout != null) {
            if (Monitor.hasUsagePermission()) {

                applicationUsagePreviewLayout.setVisibility(View.GONE);
            } else {
                applicationUsagePreviewLayout.setVisibility(View.VISIBLE);
            }
        }
        latestUpdatesTask = new LatestUpdatesTask(getContext(), lastUpdatesRecyclerView, lastUpdatesIndicator, latestUpdatesProgressBar);
        latestUpdatesTask.execute();

        loadAdsTask = new LoadAdsTasks(getContext(), getActivity());
        loadAdsTask.execute();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (latestUpdatesTask != null) {
            latestUpdatesTask.cancel(true);
        }
        if (loadAdsTask != null) {
            loadAdsTask.cancel(true);
        }
        if (loadAdsFromWebTask != null) {
            loadAdsFromWebTask.cancel(false);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (latestUpdatesTask != null) {
            latestUpdatesTask.cancel(true);
        }
        if (loadAdsTask != null) {
            loadAdsTask.cancel(true);
        }
        if (loadAdsFromWebTask != null) {
            loadAdsFromWebTask.cancel(false);
        }
    }

    public void initAppUsage() {
        getApplicationUsageList(Constants.WHATSUP_PACKAGE, Constants.WHATSUP_BUSINESS_PACKAGE, Constants.WHATSUP_GB_PACKAGE);
    }

    private void getApplicationUsageList(String... strings) {

        ArrayList<AppItem> allAppUsageList = new ArrayList<>();

        for (String packageName : strings) {
            AppItem appItem = new AppItem();

            Monitor.scan().queryFor(new PackageContracts.View() {

                @Override
                public void getUsageForPackage(AppData appData, int duration) {
                    if (appData.mName != null) {
                        appItem.mEventTime = appData.mEventTime;
                        appItem.mUsageTime = appData.mUsageTime;
                        appItem.mCount = appData.mCount;
                        appItem.mName = appData.mName;
                        Long[] dataUsage = getDataUsage(appData.mPackageName);
                        appItem.wifiData = dataUsage[0];
                        appItem.mobileData = dataUsage[1];
                        appItem.mPackageName = appData.mPackageName;


                    }
                }

                @Override
                public void showProgress() {

                }

                @Override
                public void hideProgress() {
                    allAppUsageList.add(appItem);

                    if (applicationUsageAdapter != null)
                        applicationUsageAdapter.notifyDataSetChanged();
                    if (allAppUsageList.size() <= 0 && Monitor.hasUsagePermission()) {
                        applicationUsageEmptyMsgLayout.setVisibility(View.VISIBLE);
                    } else {
                        applicationUsageEmptyMsgLayout.setVisibility(View.GONE);
                    }
                }

            }).whichPackage(packageName).fetchFor(DurationRange.TODAY);
        }

        applicationUsageAdapter = new ApplicationUsageAdapter(getContext(), allAppUsageList);
        final LinearLayoutManager verticalLayoutManager = new LinearLayoutManager(getActivity());
        verticalLayoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        appUsageRecyclerView.setLayoutManager(verticalLayoutManager);
        appUsageRecyclerView.setAdapter(applicationUsageAdapter);
        applicationUsageAdapter.notifyDataSetChanged();

        if (allAppUsageList.size() <= 0 && Monitor.hasUsagePermission()) {
            applicationUsageEmptyMsgLayout.setVisibility(View.VISIBLE);
        } else {
            applicationUsageEmptyMsgLayout.setVisibility(View.GONE);
        }
    }

    protected Long[] getDataUsage(String mPackageName) {
        long totalWifi = 0;
        long totalMobile = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (getContext() != null) {
                NetworkStatsManager networkStatsManager = (NetworkStatsManager) getContext().getSystemService(Context.NETWORK_STATS_SERVICE);
                int targetUid = AppUtil.getAppUid(getContext().getPackageManager(), mPackageName);
                long[] range = AppUtil.getTodayRange();
                try {
                    if (networkStatsManager != null) {
                        NetworkStats networkStats = networkStatsManager.querySummary(ConnectivityManager.TYPE_WIFI, "", range[0], range[1]);
                        if (networkStats != null) {
                            while (networkStats.hasNextBucket()) {
                                NetworkStats.Bucket bucket = new NetworkStats.Bucket();
                                networkStats.getNextBucket(bucket);
                                if (bucket.getUid() == targetUid) {
                                    totalWifi += bucket.getTxBytes() + bucket.getRxBytes();
                                }
                            }
                        }
                        if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                            NetworkStats networkStatsM = networkStatsManager.querySummary(ConnectivityManager.TYPE_MOBILE, null, range[0], range[1]);
                            if (networkStatsM != null) {
                                while (networkStatsM.hasNextBucket()) {
                                    NetworkStats.Bucket bucket = new NetworkStats.Bucket();
                                    networkStatsM.getNextBucket(bucket);
                                    if (bucket.getUid() == targetUid) {
                                        totalMobile += bucket.getTxBytes() + bucket.getRxBytes();
                                    }
                                }
                            }
                        }
                    }
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            }
        }
        return new Long[]{totalWifi, totalMobile};
    }

    public String getURLForResource(int resourceId) {
        return Uri.parse("android.resource://" + Objects.requireNonNull(R.class.getPackage()).getName() + "/" + resourceId).toString();
    }

    public List<ApplicationAdsModel> loadApplicationAdsListFromWebAndLocal() {
        List<ApplicationAdsModel> applictionAdsLists = new ArrayList<>();
        applictionAdsLists.add(new ApplicationAdsModel("", "", getURLForResource(R.drawable.in_ads_today), "", true, "", "", "IN_0001", false));
        applictionAdsLists.add(new ApplicationAdsModel("", "", getURLForResource(R.drawable.in_ads_video), "", true, "", "", "IN_0002", false));
        applictionAdsLists.add(new ApplicationAdsModel("", "", getURLForResource(R.drawable.in_ads_saved), "", true, "", "", "IN_0003", false));

        return applictionAdsLists;
    }

    public class LoadAdsFromWebTask extends AsyncTask<Void, Void, String> {
        final List<ApplicationAdsModel> applictionAdsLists;
        final ApplicationAdsAdapter applicationAdsAdapter;

        public LoadAdsFromWebTask(List<ApplicationAdsModel> applictionAdsLists, ApplicationAdsAdapter applicationAdsAdapter) {
            this.applictionAdsLists = applictionAdsLists;
            this.applicationAdsAdapter = applicationAdsAdapter;
        }

        @Override
        protected String doInBackground(Void... voids) {
            APIInterface apiInterface;
            apiInterface = APIClient.getGitHubClient().create(APIInterface.class);
            Call<ApplicationAdsListModel> call = apiInterface.getApplicationAds();
            call.enqueue(new Callback<ApplicationAdsListModel>() {
                @Override
                public void onResponse(@NotNull Call<ApplicationAdsListModel> call, retrofit2.@NotNull Response<ApplicationAdsListModel> response) {
                    ApplicationAdsListModel resource = response.body();
                    assert resource != null;
                    for (com.softwares.bannari.whatstouch.api.ApplicationAdsModel applicationAdsModel : resource.applicationList) {
                        applictionAdsLists.add(0, new ApplicationAdsModel(applicationAdsModel.getAppName(), applicationAdsModel.getAppReview(), applicationAdsModel.getAdBackground(), applicationAdsModel.getAppIcon(), applicationAdsModel.isFullScreenAd(), applicationAdsModel.getButtonName(), applicationAdsModel.getAppLink(), applicationAdsModel.getAppId(), applicationAdsModel.isGradientEnabled()));
                        if (applicationAdsAdapter != null)
                            applicationAdsAdapter.notifyDataSetChanged();
                    }

                }

                @Override
                public void onFailure(@NotNull Call<ApplicationAdsListModel> call, @NotNull Throwable t) {

                }


            });

            return null;
        }
    }

    @SuppressLint("StaticFieldLeak")
    public class LatestUpdatesTask extends AsyncTask<Void, Void, String> {
        final Context context;
        final RecyclerView lastUpdatesRecyclerView;
        GalleryCardAdapter galleryCardAdapter;
        final ScrollingPagerIndicator lastUpdatesIndicator;
        final ProgressBar latestUpdatesProgressBar;
        boolean isWhatsappUriEnabled;

        public LatestUpdatesTask(Context context, RecyclerView lastUpdatesRecyclerView, ScrollingPagerIndicator lastUpdatesIndicator, ProgressBar latestUpdatesProgressBar) {
            this.context = context;
            this.lastUpdatesRecyclerView = lastUpdatesRecyclerView;
            this.lastUpdatesIndicator = lastUpdatesIndicator;
            this.latestUpdatesProgressBar = latestUpdatesProgressBar;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            isWhatsappUriEnabled = checkWhatsappUriEnabled();
            requireActivity().runOnUiThread(() -> {
                latestUpdatesProgressBar.setVisibility(View.VISIBLE);
                if (!isWhatsappUriEnabled) {
                    latestUpdatesTextView.setVisibility(View.GONE);
                    latestUpdatesProgressBar.setVisibility(View.GONE);
                    lastUpdatesRecyclerView.setVisibility(View.GONE);

                }
                emptyMsgLayout.setVisibility(View.GONE);
            });
        }

        @RequiresApi(api = Build.VERSION_CODES.N)
        @Override
        protected String doInBackground(Void... voids) {
            if (isWhatsappUriEnabled) {
                lastUpdatesGalleryArraylist.addAll(GalleryManager.getStatus(WhatsappType.NormalWhatsapp, requireContext()));
                lastUpdatesGalleryArraylist.addAll(GalleryManager.getStatus(WhatsappType.BusinessWhatsapp, requireContext()));
                lastUpdatesGalleryArraylist.addAll(GalleryManager.getStatus(WhatsappType.GBWhatsapp, requireContext()));


                OnClick onClick = (OnClick) position -> {

                    Intent intent = new Intent(getActivity(), ViewPagerActivity.class);
                    intent.putExtra("GL", lastUpdatesGalleryArraylist);
                    intent.putExtra("position", position);
                    intent.putExtra(Constants.VIEW_PAGER_MODEL, new ViewPagerModel(true, true, true, true));
                    startActivity(intent);
                };
                Method method = new Method((requireActivity()), onClick);
                galleryCardAdapter = new GalleryCardAdapter(method, getContext());
                galleryCardAdapter.setGallery(lastUpdatesGalleryArraylist);
            }
            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);
            if (isWhatsappUriEnabled) {
                requireActivity().runOnUiThread(() -> {
                    lastUpdatesRecyclerView.setAdapter(galleryCardAdapter);
                    if (galleryCardAdapter != null) {
                        galleryCardAdapter.notifyDataSetChanged();
                    }
                    lastUpdatesIndicator.attachToRecyclerView(lastUpdatesRecyclerView);
                    if (lastUpdatesGalleryArraylist == null || lastUpdatesGalleryArraylist.size() <= 0) {
                        emptyMsgLayout.setVisibility(View.VISIBLE);
                        lastUpdatesRecyclerView.setVisibility(View.GONE);

                    } else {
                        emptyMsgLayout.setVisibility(View.GONE);
                        lastUpdatesRecyclerView.setVisibility(View.VISIBLE);
                    }
                    latestUpdatesProgressBar.setVisibility(View.GONE);
                });
            }
        }

    }


    private void loadFragment(Fragment fragment) {

        if (fragment != null) {
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.main_frame_container, fragment)
                    .commit();
        }
    }

    private boolean checkWhatsappUriEnabled() {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
            SharedPreferences preferences = requireContext().getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
            return (!preferences.getString(WhatsappType.NormalWhatsapp.toString(), "").isEmpty()) ||
                    (!preferences.getString(WhatsappType.NormalWhatsapp.toString(), "").isEmpty()) ||
                    (!preferences.getString(WhatsappType.NormalWhatsapp.toString(), "").isEmpty());
        }
        return true;
    }


}

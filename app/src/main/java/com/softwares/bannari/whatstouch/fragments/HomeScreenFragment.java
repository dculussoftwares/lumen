package com.softwares.bannari.whatstouch.fragments;

import static android.content.Context.MODE_PRIVATE;
import static com.softwares.bannari.whatstouch.utils.Util.openBrowser;
import static com.softwares.bannari.whatstouch.models.Constants.WHATSAPP_URIS;

import android.Manifest;
import android.annotation.SuppressLint;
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
import com.softwares.bannari.whatstouch.adapters.GalleryCardAdapter;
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

import retrofit2.Call;
import retrofit2.Callback;
import ru.tinkoff.scrollingpagerindicator.ScrollingPagerIndicator;


public class HomeScreenFragment extends Fragment {
    RecyclerView applicationAdsRecyclerView, lastUpdatesRecyclerView;
    View emptyMsgLayout;
    ApplicationAdsAdapter applicationAdsAdapter;
    List<ApplicationAdsModel> applicationAdsModelList;
    LinearLayout todayStatusFeatureList, savedStatusFeatureList, videoSlicerFeatureList;
    ArrayList<MediaModel> lastUpdatesGalleryArraylist;
    ProgressBar latestUpdatesProgressBar;
    ScrollingPagerIndicator lastUpdatesIndicator;
    TextView emptyMsgForLatestUpdates, viewAll, latestUpdatesTextView;
    LatestUpdatesTask latestUpdatesTask;
    LoadAdsTasks loadAdsTask;
    ImageButton shareBtn;
    ScrollingPagerIndicator applicationAdsIndicator;
    //    TemplateView templateAdsView;
    private FirebaseAnalytics mFirebaseAnalytics;
    LoadAdsFromWebTask loadAdsFromWebTask;
    private final Handler autoScrollHandler = new Handler(Looper.getMainLooper());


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
        viewAll = view.findViewById(R.id.viewAll);
        emptyMsgForLatestUpdates = view.findViewById(R.id.empty_message);
        applicationAdsRecyclerView = view.findViewById(R.id.applicationAds_recycler);
        shareBtn = view.findViewById(R.id.share_button);

        emptyMsgLayout = view.findViewById(R.id.empty_msg_view);
        applicationAdsIndicator = view.findViewById(R.id.application_ads_indicator);
        latestUpdatesProgressBar = view.findViewById(R.id.galleryViewProgress);
        lastUpdatesRecyclerView = view.findViewById(R.id.galleryViewRecyclerView);
        lastUpdatesIndicator = view.findViewById(R.id.galler_view_indicator);
//        templateAdsView = view.findViewById(R.id.my_template);
        todayStatusFeatureList = view.findViewById(R.id.today_status_from_feature_list);
        savedStatusFeatureList = view.findViewById(R.id.saved_status_from_feature_list);
        videoSlicerFeatureList = view.findViewById(R.id.video_slicer_from_feature_list);
        latestUpdatesTextView = view.findViewById(R.id.latestUpdatesTextView);
        setupViews();
    }

    private void setupViews() {
        viewAll.setOnClickListener(v -> {
            openBrowser(Constants.VIEW_ALL_URL, getContext());
            Bundle bundle = new Bundle();
            bundle.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_view_all", bundle);
        });


        emptyMsgForLatestUpdates.setText(R.string.latest_updates_empty_msg);

        shareBtn.setOnClickListener((v) -> {
            Util.shareText(requireActivity(), requireActivity().getResources().getString(R.string.sharing_msg));
            Bundle bundle = new Bundle();
            bundle.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_application_link_share", bundle);
        });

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
    }

    @Override
    public void onStart() {
        super.onStart();
        final int speedScroll = 4000;
        lastUpdatesGalleryArraylist = new ArrayList<>();

        applicationAdsModelList = loadApplicationAdsListFromWebAndLocal();

        applicationAdsAdapter = new ApplicationAdsAdapter(applicationAdsModelList, getActivity());
        autoScrollHandler.removeCallbacksAndMessages(null);
        final Handler applicationAdsHandler = autoScrollHandler;
        final Runnable applicationAdsRunnable = new Runnable() {
            int count = 0;
            boolean flag = true;

            @Override
            public void run() {
                if (!isAdded() || getView() == null) return;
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


        latestUpdatesProgressBar.setVisibility(View.GONE);
        lastUpdatesRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));


    }

    @Override
    public void onStop() {
        super.onStop();
        autoScrollHandler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (latestUpdatesTask != null) {
            latestUpdatesTask.cancel(true);
        }
        latestUpdatesTask = new LatestUpdatesTask(requireContext().getApplicationContext(), lastUpdatesRecyclerView, lastUpdatesIndicator, latestUpdatesProgressBar);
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
                    if (resource == null || resource.applicationList == null || !isAdded()) return;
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
        private final ArrayList<MediaModel> loaded = new ArrayList<>();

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
            latestUpdatesProgressBar.setVisibility(View.VISIBLE);
            if (!isWhatsappUriEnabled) {
                latestUpdatesTextView.setVisibility(View.GONE);
                latestUpdatesProgressBar.setVisibility(View.GONE);
                lastUpdatesRecyclerView.setVisibility(View.GONE);
            }
            emptyMsgLayout.setVisibility(View.GONE);
        }

        @Override
        protected String doInBackground(Void... voids) {
            if (isWhatsappUriEnabled) {
                try {
                    loaded.addAll(GalleryManager.getStatus(WhatsappType.NormalWhatsapp, context));
                    loaded.addAll(GalleryManager.getStatus(WhatsappType.BusinessWhatsapp, context));
                    for (int i = 0; i < loaded.size(); i++) {
                        loaded.get(i).index = i;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);
            if (!isAdded() || getView() == null || isCancelled()) return;
            if (isWhatsappUriEnabled) {
                lastUpdatesGalleryArraylist = loaded;
                OnClick onClick = position -> {
                    if (!isAdded()) return;
                    Intent intent = new Intent(requireActivity(), ViewPagerActivity.class);
                    intent.putExtra("GL", lastUpdatesGalleryArraylist);
                    intent.putExtra("position", position);
                    intent.putExtra(Constants.VIEW_PAGER_MODEL, new ViewPagerModel(true, true, true, true));
                    startActivity(intent);
                };
                Method method = new Method(requireActivity(), onClick);
                galleryCardAdapter = new GalleryCardAdapter(method, requireContext());
                galleryCardAdapter.setGallery(lastUpdatesGalleryArraylist);
                lastUpdatesRecyclerView.setAdapter(galleryCardAdapter);
                galleryCardAdapter.notifyDataSetChanged();
                lastUpdatesIndicator.attachToRecyclerView(lastUpdatesRecyclerView);
                if (lastUpdatesGalleryArraylist.size() <= 0) {
                    emptyMsgLayout.setVisibility(View.VISIBLE);
                    lastUpdatesRecyclerView.setVisibility(View.GONE);
                } else {
                    emptyMsgLayout.setVisibility(View.GONE);
                    lastUpdatesRecyclerView.setVisibility(View.VISIBLE);
                }
                latestUpdatesProgressBar.setVisibility(View.GONE);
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
            Context ctx = requireContext();
            return GalleryManager.hasStatusAccess(ctx, WhatsappType.NormalWhatsapp)
                    || GalleryManager.hasStatusAccess(ctx, WhatsappType.BusinessWhatsapp);
        }
        return true;
    }


}

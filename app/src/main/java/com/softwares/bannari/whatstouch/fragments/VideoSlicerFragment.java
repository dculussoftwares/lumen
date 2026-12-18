package com.softwares.bannari.whatstouch.fragments;

import static android.app.Activity.RESULT_OK;
import static com.softwares.bannari.whatstouch.utils.Util.shareMultipleFiles;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.content.Intent;
import android.media.MediaMetadataRetriever;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.documentfile.provider.DocumentFile;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.ybq.android.spinkit.style.Wave;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.activity.ViewPagerActivity;
import com.softwares.bannari.whatstouch.adapters.GalleryCardAdapter;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.models.ViewPagerModel;
import com.softwares.bannari.whatstouch.onclick.OnClick;
import com.softwares.bannari.whatstouch.tasks.LoadAdsTasks;
import com.softwares.bannari.whatstouch.utils.AdsManager;
import com.softwares.bannari.whatstouch.utils.DataStorage;
import com.softwares.bannari.whatstouch.utils.PermissionUtil;
import com.softwares.bannari.whatstouch.utils.Splitter;
import com.softwares.bannari.whatstouch.utils.SplitterDelegate;
import com.softwares.bannari.whatstouch.utils.Util;

import org.apache.commons.io.comparator.LastModifiedFileComparator;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import antonkozyriatskyi.circularprogressindicator.CircularProgressIndicator;
import ru.tinkoff.scrollingpagerindicator.ScrollingPagerIndicator;

public class VideoSlicerFragment extends Fragment {
    private final ActivityResultLauncher<String> pickVideoLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onVideoPicked);
    long instances = 1;
    Thread thread;
    Splitter splitter;
    Boolean cancelFlag = false;
    OlderCutsTask olderCutsTask;
    LoadAdsTasks loadAdsTask;
//    TemplateView templateAdsView;
    final Handler graphicsHandler = new Handler(Looper.getMainLooper());
    Runnable initialGraphicsRunnable1, initialGraphicsRunnable2;
    long times, remaining;
    Button selectVedio, cancelTirmingBtn, shareNowBtn;
    TextView emptyMsgForLatestUpdates;
    TextView olderCutsTextView;
    static long totalParts = 0;
    ImageButton shareBtn;
    private String lastSelectedFile;
    public CircularProgressIndicator perVideoProgress;
    public CircularProgressIndicator totalVideoProgress;
    private View olderCutsEmpty;
    RecyclerView olderCutsRecyclerView;
    ProgressBar olderCutsProgressBar;
    ScrollingPagerIndicator olderCutsIndicator;
    private static final CircularProgressIndicator.ProgressTextAdapter PERCENTAGE_TEXT_ADAPTER = time -> ((int) time) + "%";
    private static final CircularProgressIndicator.ProgressTextAdapter TIME_TEXT_ADAPTER = time -> (int) time + "/" + totalParts;
    AdsManager adsManager;
    private FirebaseAnalytics mFirebaseAnalytics;

    private void runOnUi(Runnable r) {
        Activity a = getActivity();
        if (a == null || !isAdded()) return;
        a.runOnUiThread(() -> {
            if (isAdded() && getView() != null) {
                r.run();
            }
        });
    }

    final Runnable runnable = () -> {
        try {

            runOnUi(() -> {
                perVideoProgress.setCurrentProgress(0);
                totalVideoProgress.setCurrentProgress(0);
                activeProgressTheme();
            });

        } catch (Exception e) {
            e.printStackTrace();
        }
    };

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        adsManager = new AdsManager(getContext());
        List<String> permissionReqlist = new ArrayList<>();

        // WRITE_EXTERNAL_STORAGE is only grantable up to API 29; on newer versions it is permanently denied.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && !PermissionUtil.isGranted((requireContext()), Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            permissionReqlist.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);

        }

        String[] reqarray = new String[permissionReqlist.size()];

        for (int i = 0; i < permissionReqlist.size(); i++) {
            reqarray[i] = permissionReqlist.get(i);
        }

        if (reqarray.length > 0)
            ActivityCompat.requestPermissions((requireActivity()), reqarray, 100);

        mFirebaseAnalytics = FirebaseAnalytics.getInstance(requireContext());
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, "SlicerScreen");
        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);

    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        return inflater.inflate(R.layout.fragment_vedio, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        olderCutsEmpty = view.findViewById(R.id.older_cuts_list_empty);
        selectVedio = view.findViewById(R.id.select_video);
        olderCutsTextView = view.findViewById(R.id.older_cuts);
        cancelTirmingBtn = view.findViewById(R.id.video_trim_cancel);
        shareNowBtn = view.findViewById(R.id.share_cut_videos);
        perVideoProgress = view.findViewById(R.id.per_videos_circular_progress);
        totalVideoProgress = view.findViewById(R.id.total_videos_circular_progress);
        olderCutsProgressBar = view.findViewById(R.id.galleryViewProgress);
        olderCutsRecyclerView = view.findViewById(R.id.galleryViewRecyclerView);
        olderCutsIndicator = view.findViewById(R.id.galler_view_indicator);
        emptyMsgForLatestUpdates = view.findViewById(R.id.empty_message);
        shareBtn = view.findViewById(R.id.share_button);
        setupViews();
    }

    private void setupViews() {
        olderCutsEmpty.setVisibility(View.GONE);
        shareNowBtn.setVisibility(View.GONE);
        cancelTirmingBtn.setVisibility(View.GONE);
        olderCutsProgressBar.setVisibility(View.GONE);
        olderCutsRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
        perVideoProgress.setMaxProgress(100);
        totalVideoProgress.setMaxProgress(100);
        selectVedio.setOnClickListener(v -> {
            cancelFlag = false;
            try {
                pickVideoLauncher.launch("video/*");
            } catch (Exception e) {
                Toast.makeText(requireContext(), R.string.file_selection_error_msg, Toast.LENGTH_LONG).show();
                return;
            }
            graphicsHandler.postDelayed(runnable, 0);
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_in_slicer_select_video", buttonBundles);

        });
        initialGraphicsRunnable1 = () -> {
            if (getActivity() == null)
                return;
            runOnUi(() -> {
                perVideoProgress.setCurrentProgress(100);
                totalVideoProgress.setCurrentProgress(100);
            });
        };
        initialGraphicsRunnable1.run();

        initialGraphicsRunnable2 = () -> {
            if (getActivity() == null)
                return;
            runOnUi(() -> {
                perVideoProgress.setCurrentProgress(0);
                totalVideoProgress.setCurrentProgress(0);
            });
        };

        graphicsHandler.postDelayed(initialGraphicsRunnable2, 1000);

        cancelTirmingBtn.setOnClickListener(v -> {
            cancelFlag = true;
            cancelProgressTheme();
            if (splitter != null) {
                splitter.cancel();
            }
            if (thread != null) {
                thread.interrupt();
            }


            graphicsHandler.postDelayed(runnable, 2000);

            cancelTirmingBtn.setVisibility(View.GONE);
            loadOlderCuts();
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_in_slicer_cancel_trim", buttonBundles);
        });
        shareNowBtn.setOnClickListener(v -> {
            if (lastSelectedFile != null && getActivity() != null) {
                shareMultipleFiles(lastSelectedFile, getActivity());
                Bundle buttonBundles = new Bundle();
                buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
                mFirebaseAnalytics.logEvent("btn_in_slicer_share_sliced_video", buttonBundles);
            }

        });
        emptyMsgForLatestUpdates.setText(R.string.older_cuts_empty_msg);
        shareBtn.setOnClickListener(v -> {
            Util.shareText(requireActivity(), requireActivity().getResources().getString(R.string.sharing_msg));
            Bundle buttonBundles = new Bundle();
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(v.getId()));
            mFirebaseAnalytics.logEvent("btn_application_link_share", buttonBundles);
        });
        olderCutsProgressBar.setIndeterminateDrawable(new Wave());

    }

    @Override
    public void onStart() {
        super.onStart();
        olderCutsProgressBar.setVisibility(View.GONE);
    }

    @Override
    public void onResume() {
        super.onResume();

        loadOlderCuts();
        loadAdsTask = new LoadAdsTasks( getContext(), getActivity());
        loadAdsTask.execute();
    }

    private void loadOlderCuts() {
        if (!isAdded() || getView() == null) return;
        if (olderCutsTask != null) {
            olderCutsTask.cancel(true);
        }
        olderCutsTask = new OlderCutsTask(requireContext().getApplicationContext(), Constants.CUT_VIDEO_SAVING_PATH, olderCutsRecyclerView, olderCutsIndicator, olderCutsProgressBar);
        olderCutsTask.execute();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        graphicsHandler.removeCallbacksAndMessages(null);
        if (olderCutsTask != null) {
            olderCutsTask.cancel(true);
        }
        if (loadAdsTask != null) {
            loadAdsTask.cancel(true);
        }
    }

    private void activeProgressTheme() {
        perVideoProgress.setProgressColor(getResources().getColor(R.color.sky_blue));
        perVideoProgress.setDotColor(getResources().getColor(R.color.sky_blue));
        perVideoProgress.setProgressBackgroundColor(getResources().getColor(R.color.light_voilet));
        perVideoProgress.setMaxProgress(100);
        perVideoProgress.setCurrentProgress(0);
        times = 0;
        instances = 1;
        totalVideoProgress.setProgressColor(getResources().getColor(R.color.sky_blue));
        totalVideoProgress.setDotColor(getResources().getColor(R.color.sky_blue));
        totalVideoProgress.setProgressBackgroundColor(getResources().getColor(R.color.light_voilet));
        totalVideoProgress.setMaxProgress(0);
        totalVideoProgress.setCurrentProgress(0);
    }

    private void cancelProgressTheme() {
        perVideoProgress.setProgressColor(getResources().getColor(R.color.yellow_sandal_color));
        perVideoProgress.setDotColor(getResources().getColor(R.color.yellow_sandal_color));
        perVideoProgress.setProgressBackgroundColor(getResources().getColor(R.color.sandal_color));
        totalVideoProgress.setProgressColor(getResources().getColor(R.color.yellow_sandal_color));
        totalVideoProgress.setDotColor(getResources().getColor(R.color.yellow_sandal_color));
        totalVideoProgress.setProgressBackgroundColor(getResources().getColor(R.color.sandal_color));
    }

    private void finishProgressTheme() {
        perVideoProgress.setProgressColor(getResources().getColor(R.color.green));
        perVideoProgress.setDotColor(getResources().getColor(R.color.green));
        perVideoProgress.setProgressBackgroundColor(getResources().getColor(R.color.green));
        totalVideoProgress.setProgressColor(getResources().getColor(R.color.green));
        totalVideoProgress.setDotColor(getResources().getColor(R.color.green));
        totalVideoProgress.setProgressBackgroundColor(getResources().getColor(R.color.green));
        times = 0;
        instances = 1;
    }

    @SuppressLint("StaticFieldLeak")
    public class OlderCutsTask extends AsyncTask<Void, Void, String> {

        final Context context;
        final String baseCutVideoSavingPath;
        final RecyclerView olderCutsRecyclerView;
        final ProgressBar olderCutsProgressBar;

        GalleryCardAdapter galleryCardAdapter;
        final ArrayList<MediaModel> olderCutsArrayList = new ArrayList<>();
        final ArrayList<File> validFolders = new ArrayList<>();
        final ArrayList<MediaModel> cuttedVideoArrayList = new ArrayList<>();
        final ScrollingPagerIndicator olderCutsIndicator;

        public OlderCutsTask(Context context, String baseCutVideoSavingPath, RecyclerView olderCutsRecyclerView, ScrollingPagerIndicator olderCutsIndicator, ProgressBar olderCutsProgressBar) {
            this.context = context;
            this.baseCutVideoSavingPath = baseCutVideoSavingPath;
            this.olderCutsRecyclerView = olderCutsRecyclerView;
            this.olderCutsIndicator = olderCutsIndicator;
            this.olderCutsProgressBar = olderCutsProgressBar;
        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            olderCutsProgressBar.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(Void... voids) {
            try {
                final File[] folders = new File(baseCutVideoSavingPath).listFiles();
                if (folders == null) return null;
                Arrays.sort(folders, LastModifiedFileComparator.LASTMODIFIED_REVERSE);
                int index = 0;
                for (File cutVideoFolder : folders) {
                    if (isCancelled()) return null;
                    File[] cutVideoList = cutVideoFolder.listFiles();
                    if (cutVideoList != null && cutVideoList.length > 0) {
                        MediaModel model = new MediaModel();
                        model.mediaType = MediaType.VIDEO;

                        model.setLegacyFolderPath = cutVideoFolder.getAbsolutePath();
                        model.setFolderUriPath(DocumentFile.fromFile(cutVideoFolder).getUri().toString());

                        model.setLegacyPath(cutVideoList[0].getAbsolutePath());
                        model.setUriPath(DocumentFile.fromFile(cutVideoList[0]).getUri().toString());

                        model.index = index++;
                        olderCutsArrayList.add(model);
                        validFolders.add(cutVideoFolder);
                    }
                }
            } catch (Exception e) {
                Log.w("VideoSlicer", "Listing older cuts failed", e);
            }
            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            super.onPostExecute(s);
            if (!isAdded() || getView() == null || isCancelled()) return;
            olderCutsProgressBar.setVisibility(View.GONE);
            if (olderCutsArrayList.isEmpty()) {
                olderCutsEmpty.setVisibility(View.VISIBLE);
                olderCutsRecyclerView.setAdapter(null);
                return;
            }
            olderCutsEmpty.setVisibility(View.GONE);
            OnClick onClick = position -> {
                if (!isAdded() || position < 0 || position >= validFolders.size()) return;
                File[] cuttedVideoList = validFolders.get(position).listFiles();
                cuttedVideoArrayList.clear();
                if (cuttedVideoList != null) {
                    Arrays.sort(cuttedVideoList);
                    for (File cutVideo : cuttedVideoList) {
                        MediaModel mediaModel = new MediaModel();
                        mediaModel.setLegacyPath(cutVideo.getAbsolutePath());
                        mediaModel.setUriPath(DocumentFile.fromFile(cutVideo).getUri().toString());
                        mediaModel.mediaType = MediaType.VIDEO;
                        mediaModel.index = cuttedVideoArrayList.size();
                        cuttedVideoArrayList.add(mediaModel);
                    }
                }
                if (cuttedVideoArrayList.isEmpty()) return;
                Intent intent = new Intent(requireActivity(), ViewPagerActivity.class);
                intent.putExtra("GL", cuttedVideoArrayList);
                intent.putExtra("position", 0);
                intent.putExtra(Constants.VIEW_PAGER_MODEL, new ViewPagerModel(true, true, false, true));
                startActivity(intent);
            };
            Method method = new Method(requireActivity(), onClick);
            galleryCardAdapter = new GalleryCardAdapter(method, requireContext());
            galleryCardAdapter.setGallery(olderCutsArrayList);
            olderCutsRecyclerView.setAdapter(galleryCardAdapter);
            galleryCardAdapter.notifyDataSetChanged();
            olderCutsIndicator.attachToRecyclerView(olderCutsRecyclerView);
        }
    }

    private void onVideoPicked(@Nullable Uri uri) {
        if (!isAdded() || getView() == null) return;
        cancelTirmingBtn.setVisibility(View.VISIBLE);
        shareNowBtn.setVisibility(View.GONE);
        if (uri == null) {
            cancelTirmingBtn.setVisibility(View.GONE);
            cancelProgressTheme();
            graphicsHandler.postDelayed(runnable, 2000);
            return;
        }
        final Context appContext = requireContext().getApplicationContext();
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(appContext, uri);
            String duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (duration == null) throw new IllegalArgumentException("No duration");
            final double durationMs = Double.parseDouble(duration);
            DataStorage.getInstance().setSplitDuration(Constants.DEFAULT_VIDEO_CUT_LENGTH);
            @SuppressLint("SimpleDateFormat") final String outputPath = Constants.CUT_VIDEO_SAVING_PATH + File.separator + Constants.VIDEO_CUT_FOLDER_NAME + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            times = (long) Math.ceil(durationMs / (Constants.DEFAULT_VIDEO_CUT_LENGTH * 1000L));
            totalParts = times;
            totalVideoProgress.setMaxProgress(times);
            lastSelectedFile = outputPath;
            File file = new File(outputPath);
            if (!file.exists() && !file.mkdirs()) {
                throw new java.io.IOException("Unable to create " + outputPath);
            }

            thread = new Thread(() -> {
                try {
                    splitter = new Splitter(new SplitterDelegate() {
                        @Override
                        public void started() {
                        }

                        @Override
                        public void progress(double progress) {
                            runOnUi(() -> {
                                perVideoProgress.setCurrentProgress((int) (progress));
                                perVideoProgress.setProgressTextAdapter(PERCENTAGE_TEXT_ADAPTER);
                            });
                        }

                        @Override
                        public void parts(long parts) {
                            runOnUi(() -> {
                                if (!(parts < totalParts))
                                    totalParts = parts;
                                totalVideoProgress.setCurrentProgress(parts);
                                totalVideoProgress.setProgressTextAdapter(TIME_TEXT_ADAPTER);
                            });
                        }

                        @Override
                        public void completed() {
                            runOnUi(() -> {
                                totalParts = 0;
                                perVideoProgress.setCurrentProgress(100);
                                perVideoProgress.setProgressTextAdapter(PERCENTAGE_TEXT_ADAPTER);
                                Toast.makeText(requireContext(), getString(R.string.saved_to) + outputPath, Toast.LENGTH_SHORT).show();
                                cancelTirmingBtn.setVisibility(View.GONE);
                                shareNowBtn.setVisibility(View.VISIBLE);
                                if (!cancelFlag) {
                                    finishProgressTheme();
                                }
                                loadOlderCuts();
                            });
                            File[] outputs = new File(outputPath).listFiles();
                            if (outputs != null && outputs.length > 0) {
                                String[] paths = new String[outputs.length];
                                for (int i = 0; i < outputs.length; i++) paths[i] = outputs[i].getAbsolutePath();
                                MediaScannerConnection.scanFile(appContext, paths, null, null);
                            }
                            Bundle bundle = new Bundle();
                            bundle.putString("result", "Success");
                            mFirebaseAnalytics.logEvent("slicer_action", bundle);
                        }
                    });
                    splitter.split(outputPath, durationMs, uri, appContext);
                } catch (Exception e) {
                    runOnUi(() -> Toast.makeText(requireContext(), R.string.file_selection_error_msg, Toast.LENGTH_LONG).show());
                    Log.e("VideoSlicer", "Split failed", e);
                }
            });
            thread.start();
        } catch (Exception e) {
            Toast.makeText(requireContext(), R.string.file_selection_error_msg, Toast.LENGTH_LONG).show();
            cancelTirmingBtn.setVisibility(View.GONE);
            Bundle bundle = new Bundle();
            bundle.putString("result", "Failure");
            mFirebaseAnalytics.logEvent("slicer_action", bundle);
            Log.e("VideoSlicer", "Unable to read selected video", e);
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
            }
        }
    }

}

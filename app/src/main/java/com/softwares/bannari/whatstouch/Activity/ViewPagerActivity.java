package com.softwares.bannari.whatstouch.Activity;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;
import androidx.viewpager.widget.ViewPager;

import com.akexorcist.localizationactivity.ui.LocalizationActivity;
import com.github.ybq.android.spinkit.sprite.Sprite;
import com.github.ybq.android.spinkit.style.Wave;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.admanager.AdManagerAdRequest;
import com.google.android.gms.ads.admanager.AdManagerInterstitialAd;
import com.google.android.gms.ads.admanager.AdManagerInterstitialAdLoadCallback;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.BuildConfig;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.Utils.ZoomOutTransformation;
import com.softwares.bannari.whatstouch.adapters.ViewPagerAdapter;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.models.ViewPagerModel;
import com.softwares.bannari.whatstouch.tasks.DeleteService;
import com.softwares.bannari.whatstouch.tasks.DownloadService;

import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Objects;
import java.util.Random;

public class ViewPagerActivity extends LocalizationActivity {
    LinearLayout downloadLayout, profileLayout, repostLayout, deleteLayout;
    ImageView download, profile, repost, delete;
    private ViewPager viewPager;
    private ViewPagerAdapter showAdapter;
    private ArrayList<MediaModel> showArray = new ArrayList<>();
    private Method method;
    private Animation myAnim;
    private ProgressBar progressBar;
    private FirebaseAnalytics mFirebaseAnalytics;
    Bundle buttonBundles;
    private AdManagerInterstitialAd mAdManagerInterstitialAd;
    Handler interstitialAdsHandler;
    Runnable interstitialAdsRunnable;


    private void setCurrentItem(int position) {
        viewPager.setCurrentItem(position, false);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_show);

        mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        Bundle bundle = new Bundle();
        buttonBundles = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, "ViewPagerScreen");
        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);
        interstitialAdsHandler = new Handler(Looper.getMainLooper());


        Intent in = getIntent();
        int selectedPosition = in.getIntExtra("position", 0);
        showArray = (ArrayList<MediaModel>) getIntent().getSerializableExtra("GL");
        ViewPagerModel viewPagerModel = (ViewPagerModel) getIntent().getSerializableExtra(Constants.VIEW_PAGER_MODEL);

        myAnim = AnimationUtils.loadAnimation(ViewPagerActivity.this, R.anim.bounce);

        method = new Method(ViewPagerActivity.this);
        method.setStatusBarGradient();
        MaterialToolbar toolbar = findViewById(R.id.toolbar_imageShow);
        viewPager = findViewById(R.id.viewpager_gallery_show);


        Sprite doubleBounce = new Wave();
        doubleBounce.setColor(R.color.chip_active);
        progressBar = findViewById(R.id.viewpager_spinkit);
        progressBar.setIndeterminateDrawable(doubleBounce);
        progressBar.setVisibility(View.GONE);

        downloadLayout = findViewById(R.id.download_layout);
        profileLayout = findViewById(R.id.profile_layout);
        repostLayout = findViewById(R.id.repost_layout);
        deleteLayout = findViewById(R.id.delete_layout);

        if (!viewPagerModel.isDeleteBtn()) {
            deleteLayout.setVisibility(View.GONE);
        }
        if (!viewPagerModel.isProfileBtn()) {
            profileLayout.setVisibility(View.GONE);
        }
        if (!viewPagerModel.isRepostBtn()) {
            repostLayout.setVisibility(View.GONE);
        }
        if (!viewPagerModel.isDownloadBtn()) {
            downloadLayout.setVisibility(View.GONE);
        }

        download = findViewById(R.id.download);
        profile = findViewById(R.id.set_as_profile);
        repost = findViewById(R.id.repost);
        delete = findViewById(R.id.delete);
        toolbar.setTitle("");
        setSupportActionBar(toolbar);

        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);

        ZoomOutTransformation zoomOutTransformation = new ZoomOutTransformation();
        viewPager.setPageTransformer(true, zoomOutTransformation);
        showAdapter = new ViewPagerAdapter(ViewPagerActivity.this, showArray);
        viewPager.setAdapter(showAdapter);
        setCurrentItem(selectedPosition);

        downloadLayout.setOnClickListener(view -> {
            download.startAnimation(myAnim);
//            new Download().execute();
            ArrayList<String> selectedMedia = new ArrayList();
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
                selectedMedia.add(showArray.get(viewPager.getCurrentItem()).getUriPath());
            } else {
                selectedMedia.add(showArray.get(viewPager.getCurrentItem()).getLegacyPath());
            }

            new DownloadService(selectedMedia, getApplicationContext()).download();


            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent("btn_in_view_pager_download", buttonBundles);
        });
        repostLayout.setOnClickListener(view -> {
            repost.startAnimation(myAnim);
            MediaModel mediaModel = showArray.get(viewPager.getCurrentItem());
            method.share(mediaModel.getUriPath(), mediaModel.mediaType);
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent("btn_in_view_pager_repost", buttonBundles);
        });
        deleteLayout.setOnClickListener(view -> {
            delete.startAnimation(myAnim);
            if (showArray.size() != 0) {

                ArrayList<String> mediaArrayList = new ArrayList<>();
                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
                    mediaArrayList.add(showArray.get(viewPager.getCurrentItem()).getUriPath());
                } else {
                    mediaArrayList.add(showArray.get(viewPager.getCurrentItem()).getLegacyPath());
                }
                Log.i("lpkm", "omom");
                new DeleteService(mediaArrayList, getApplicationContext()).delete();
                Log.i("lpkm", "omom");
                showArray.remove(viewPager.getCurrentItem());
                showAdapter.notifyDataSetChanged();
                if (showArray.size() == 0) {
                    onBackPressed();
                }
                Toast.makeText(ViewPagerActivity.this, getResources().getString(R.string.delete_msg), Toast.LENGTH_SHORT).show();
            }
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent("btn_in_view_pager_delete", buttonBundles);
        });

        profileLayout.setOnClickListener(view -> {
            profile.startAnimation(myAnim);
            Uri uri;
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
                uri = Uri.parse(showArray.get(viewPager.getCurrentItem()).getUriPath());
            } else {
                uri = FileProvider.getUriForFile(ViewPagerActivity.this, BuildConfig.APPLICATION_ID + ".provider", new File(showArray.get(viewPager.getCurrentItem()).getLegacyPath()));

            }
            Intent intents = new Intent(Intent.ACTION_ATTACH_DATA);
            intents.setDataAndType(uri, "image/jpg");
            intents.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intents.putExtra("mimeType", "image/jpg");
            startActivityForResult(Intent.createChooser(intents, "Set image as"), 200);

            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent("btn_in_view_pager_profile", buttonBundles);
        });

        AdManagerAdRequest adRequest = new AdManagerAdRequest.Builder().build();


        AdManagerInterstitialAd.load(this, BuildConfig.DEBUG ? getString(R.string.ads_interntial_view_gallery_demo) : getString(R.string.ads_interntial_view_gallery), adRequest, new AdManagerInterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull AdManagerInterstitialAd interstitialAd) {
                mAdManagerInterstitialAd = interstitialAd;
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                // Handle the error
            }

        });


        interstitialAdsRunnable = () -> {
            try {
                if (mAdManagerInterstitialAd != null) {
                    PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                    boolean isScreenOn = pm.isScreenOn();
                    if (isScreenOn) {
                        mAdManagerInterstitialAd.show(this);
                    }

                }
            } finally {
                interstitialAdsHandler.postDelayed(interstitialAdsRunnable, 60000);
            }
        };
        interstitialAdsHandler.postDelayed(interstitialAdsRunnable, 10000);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        interstitialAdsHandler.removeCallbacks(interstitialAdsRunnable);
    }

    @SuppressLint("StaticFieldLeak")
    public class Download extends AsyncTask<String, String, String> {

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            progressBar.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(String... strings) {

            try {
                @SuppressLint("WrongThread") String mediaPathToBeSave = showArray.get(viewPager.getCurrentItem()).getPath();
                File source = new File(mediaPathToBeSave);
                Random generator = new Random();
                final String localName = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
                String fname, savingPath;
                if (showArray.get(viewPager.getCurrentItem()).mediaType == MediaType.PHOTO) {
                    fname = "Image-" + localName + ".jpg";

                } else if (showArray.get(viewPager.getCurrentItem()).mediaType == MediaType.VIDEO) {
                    fname = "Video-" + localName + ".mp4";

                } else {
                    fname = "unknown-" + localName + ".jpg";
                }
                savingPath = Constants.OLD_STATUS_SAVING_PATH + fname;
                File desination = new File(savingPath);
                FileUtils.copyFile(source, desination);
                try {
                    MediaScannerConnection.scanFile(getApplicationContext(), new String[]{desination.toString()},
                            null,
                            (path, uri) -> {
                            });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
            return null;
        }

        @Override
        protected void onPostExecute(String s) {
            Toast.makeText(ViewPagerActivity.this, getResources().getString(R.string.download_msg), Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
            super.onPostExecute(s);
        }
    }

}
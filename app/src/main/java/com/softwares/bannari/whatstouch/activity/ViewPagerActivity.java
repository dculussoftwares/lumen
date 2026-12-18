package com.softwares.bannari.whatstouch.activity;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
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
import com.softwares.bannari.whatstouch.utils.ZoomOutTransformation;
import com.softwares.bannari.whatstouch.adapters.ViewPagerAdapter;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.utils.Util;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.models.ViewPagerModel;
import com.softwares.bannari.whatstouch.tasks.DeleteService;
import com.softwares.bannari.whatstouch.tasks.DownloadService;

import java.io.File;
import java.util.ArrayList;
import java.util.Objects;

public class ViewPagerActivity extends LocalizationActivity {
    LinearLayout downloadLayout, profileLayout, repostLayout, deleteLayout;
    ImageView download, profile, repost, delete;
    private ViewPager viewPager;
    private ViewPagerAdapter showAdapter;
    private ArrayList<MediaModel> showArray = new ArrayList<>();
    private Method method;
    private Animation myAnim;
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
        showArray = readMediaList(in);
        ViewPagerModel viewPagerModel = readViewPagerModel(in);
        if (showArray == null || showArray.isEmpty() || viewPagerModel == null) {
            // Nothing to show (e.g. process was recreated without extras).
            finish();
            return;
        }
        if (selectedPosition < 0 || selectedPosition >= showArray.size()) {
            selectedPosition = 0;
        }

        myAnim = AnimationUtils.loadAnimation(ViewPagerActivity.this, R.anim.bounce);

        method = new Method(ViewPagerActivity.this);
        method.setStatusBarGradient();
        MaterialToolbar toolbar = findViewById(R.id.toolbar_imageShow);
        viewPager = findViewById(R.id.viewpager_gallery_show);


        Sprite doubleBounce = new Wave();
        doubleBounce.setColor(ContextCompat.getColor(this, R.color.loading_wave));
        ProgressBar progressBar = findViewById(R.id.viewpager_spinkit);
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

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        applyBottomInset();

        ZoomOutTransformation zoomOutTransformation = new ZoomOutTransformation();
        viewPager.setPageTransformer(true, zoomOutTransformation);
        showAdapter = new ViewPagerAdapter(ViewPagerActivity.this, showArray);
        viewPager.setAdapter(showAdapter);
        setCurrentItem(selectedPosition);

        downloadLayout.setOnClickListener(view -> {
            download.startAnimation(myAnim);
            MediaModel current = currentMedia();
            if (current == null) return;
            ArrayList<String> selectedMedia = new ArrayList<>();
            String path = pathOf(current);
            if (path == null) return;
            selectedMedia.add(path);

            new DownloadService(selectedMedia, getApplicationContext()).download();


            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent("btn_in_view_pager_download", buttonBundles);
        });
        repostLayout.setOnClickListener(view -> {
            repost.startAnimation(myAnim);
            MediaModel mediaModel = currentMedia();
            if (mediaModel == null || mediaModel.getUriPath() == null) return;
            shareMedia(mediaModel);
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent("btn_in_view_pager_repost", buttonBundles);
        });
        deleteLayout.setOnClickListener(view -> {
            delete.startAnimation(myAnim);
            MediaModel current = currentMedia();
            if (current != null) {

                ArrayList<String> mediaArrayList = new ArrayList<>();
                String path = pathOf(current);
                if (path != null) {
                    mediaArrayList.add(path);
                    new DeleteService(mediaArrayList, getApplicationContext()).delete();
                }

                showArray.remove(current);
                showAdapter.notifyDataSetChanged();
                if (showArray.size() == 0) {
                    finish();
                }
                Toast.makeText(ViewPagerActivity.this, getResources().getString(R.string.delete_msg), Toast.LENGTH_SHORT).show();
            }
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent("btn_in_view_pager_delete", buttonBundles);
        });

        profileLayout.setOnClickListener(view -> {
            profile.startAnimation(myAnim);
            MediaModel current = currentMedia();
            Uri uri = current == null ? null : Util.toShareableUri(this, current.getUriPath() != null
                    ? Uri.parse(current.getUriPath()) : Uri.fromFile(new File(current.getLegacyPath())));
            if (uri == null) return;
            Intent intents = new Intent(Intent.ACTION_ATTACH_DATA);
            intents.setDataAndType(uri, "image/*");
            intents.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intents.putExtra("mimeType", "image/*");
            try {
                startActivity(Intent.createChooser(intents, getString(R.string.set_as_profile)));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, R.string.file_selection_error_msg, Toast.LENGTH_SHORT).show();
            }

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
                if (mAdManagerInterstitialAd != null && !isFinishing() && !isDestroyed()) {
                    PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                    if (pm != null && pm.isInteractive()) {
                        mAdManagerInterstitialAd.show(this);
                        mAdManagerInterstitialAd = null;
                    }
                }
            } catch (Exception e) {
                // Ad failures must never take the screen down.
            } finally {
                if (!isFinishing() && !isDestroyed()) {
                    interstitialAdsHandler.postDelayed(interstitialAdsRunnable, 60000);
                }
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (interstitialAdsRunnable != null) {
            interstitialAdsHandler.removeCallbacks(interstitialAdsRunnable);
            interstitialAdsHandler.postDelayed(interstitialAdsRunnable, 10000);
        }
    }

    @Override
    protected void onPause() {
        if (interstitialAdsRunnable != null) {
            interstitialAdsHandler.removeCallbacks(interstitialAdsRunnable);
        }
        super.onPause();
    }

    private MediaModel currentMedia() {
        if (showArray == null || viewPager == null) return null;
        int position = viewPager.getCurrentItem();
        if (position < 0 || position >= showArray.size()) return null;
        return showArray.get(position);
    }

    private static String pathOf(MediaModel model) {
        String path = Build.VERSION.SDK_INT > Build.VERSION_CODES.Q ? model.getUriPath() : model.getLegacyPath();
        return path != null ? path : model.getUriPath();
    }

    private void shareMedia(MediaModel mediaModel) {
        Uri uri = Util.toShareableUri(this, Uri.parse(mediaModel.getUriPath()));
        if (uri == null) return;
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType(mediaModel.mediaType == MediaType.PHOTO ? "image/*" : "video/*");
        shareIntent.putExtra(Intent.EXTRA_TEXT, getString(R.string.app_link));
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        shareIntent.setClipData(ClipData.newRawUri("", uri));
        try {
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_to)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.file_selection_error_msg, Toast.LENGTH_SHORT).show();
        }
    }

    /** Keeps the bottom action bar above the navigation bar (edge-to-edge is enforced on API 35+). */
    private void applyBottomInset() {
        final View root = findViewById(R.id.image_show_root);
        final View bottom = findViewById(R.id.bottom_actions);
        if (root == null || bottom == null) return;
        final int basePadding = bottom.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            bottom.setPadding(bottom.getPaddingLeft() , bottom.getPaddingTop(), bottom.getPaddingRight(), basePadding + bars.bottom);
            // Left/right cutout padding for the pager content.
            v.setPadding(bars.left, 0, bars.right, 0);
            // Let the StatusBarView (child) still receive the top inset.
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    @SuppressWarnings({"unchecked", "deprecation"})
    private static ArrayList<MediaModel> readMediaList(Intent intent) {
        try {
            Object extra = intent.getSerializableExtra("GL");
            return extra instanceof ArrayList ? (ArrayList<MediaModel>) extra : null;
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private static ViewPagerModel readViewPagerModel(Intent intent) {
        try {
            Object extra = intent.getSerializableExtra(Constants.VIEW_PAGER_MODEL);
            return extra instanceof ViewPagerModel ? (ViewPagerModel) extra : null;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (interstitialAdsHandler != null && interstitialAdsRunnable != null) {
            interstitialAdsHandler.removeCallbacks(interstitialAdsRunnable);
        }
    }

}
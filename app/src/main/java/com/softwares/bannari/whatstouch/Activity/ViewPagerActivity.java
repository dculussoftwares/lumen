package com.softwares.bannari.whatstouch.Activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.viewpager.widget.ViewPager;

import com.github.ybq.android.spinkit.sprite.Sprite;
import com.github.ybq.android.spinkit.style.Wave;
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

import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Random;

public class ViewPagerActivity extends AppCompatActivity {
    LinearLayout downloadLayout, profileLayout, repostLayout, deleteLayout;
    ImageView download, profile, repost, delete;
    private ViewPager viewPager;
    private ViewPagerAdapter showAdapter;
    private ArrayList<
            MediaModel> showArray = new ArrayList<>();
    private Method method;
    private Animation myAnim;
    private ProgressBar progressBar;
    private ViewPagerModel viewPagerModel;
    private FirebaseAnalytics mFirebaseAnalytics;
    Bundle buttonBundles;

    private void setCurrentItem(int position) {
        viewPager.setCurrentItem(position, false);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_show);

        mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        buttonBundles = new Bundle();
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, Constants.ANALYTICS_VIEW_ACTIVITY);
        bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, "ViewPagerActivityClass");
        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);


        Intent in = getIntent();
        int selectedPosition = in.getIntExtra("position", 0);
        showArray = (ArrayList<MediaModel>) getIntent().getSerializableExtra("GL");
        viewPagerModel = (ViewPagerModel) getIntent().getSerializableExtra(Constants.VIEW_PAGER_MODEL);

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
            Log.i("Omm", "Clicked");
            download.startAnimation(myAnim);
            new Download().execute();
            buttonBundles.putString("download_in_view_actvi_btn", String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent(Constants.ANALYTICS_BUTTON_EVENT, buttonBundles);
        });
        repostLayout.setOnClickListener(view -> {
            Log.i("Omm", "Clicked");
            repost.startAnimation(myAnim);
            MediaModel mediaModel = showArray.get(viewPager.getCurrentItem());
            method.share(mediaModel.getPath(), mediaModel.mediaType);
            buttonBundles.putString("repost_in_view_actvi_btn", String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent(Constants.ANALYTICS_BUTTON_EVENT, buttonBundles);
        });
        deleteLayout.setOnClickListener(view -> {
            delete.startAnimation(myAnim);
            if (showArray.size() != 0) {
                File files = new File(showArray.get(viewPager.getCurrentItem()).getPath());
                files.delete();
                showArray.remove(viewPager.getCurrentItem());
                showAdapter.notifyDataSetChanged();
                if (showArray.size() == 0) {
                    onBackPressed();
                }
                Toast.makeText(ViewPagerActivity.this, getResources().getString(R.string.delete_msg), Toast.LENGTH_SHORT).show();
            }
            buttonBundles.putString("delete_in_view_actvi_btn", String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent(Constants.ANALYTICS_BUTTON_EVENT, buttonBundles);
        });

        profileLayout.setOnClickListener(view -> {
            profile.startAnimation(myAnim);
            Uri uri = FileProvider.getUriForFile(ViewPagerActivity.this, BuildConfig.APPLICATION_ID + ".provider", new File(showArray.get(viewPager.getCurrentItem()).getPath()));
            Intent intents = new Intent(Intent.ACTION_ATTACH_DATA);
            intents.setDataAndType(uri, "image/jpg");
            intents.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intents.putExtra("mimeType", "image/jpg");
            startActivityForResult(Intent.createChooser(intents, "Set image as"), 200);
            buttonBundles.putString("set_as_profile_in_view_actvi_btn", String.valueOf(view.getId()));
            mFirebaseAnalytics.logEvent(Constants.ANALYTICS_BUTTON_EVENT, buttonBundles);
        });

    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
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
                @SuppressLint("WrongThread") String file = showArray.get(viewPager.getCurrentItem()).getPath();
                File source = new File(file);
                Random generator = new Random();
                int n = 10000;
                n = generator.nextInt(n);
                String fname, string;
                if (showArray.get(viewPager.getCurrentItem()).mediaType == MediaType.PHOTO) {
                    fname = "Image-" + n + ".jpg";

                } else if (showArray.get(viewPager.getCurrentItem()).mediaType == MediaType.VIDEO) {
                    fname = "Video-" + n + ".mp4";

                } else {
                    fname = "unknown-" + n + ".jpg";
                }
                string = Constants.STATUS_SAVING_PATH + fname;
                File files = new File(string);
                FileUtils.copyFile(source, files);
                try {
                    MediaScannerConnection.scanFile(getApplicationContext(), new String[]{files.toString()},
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
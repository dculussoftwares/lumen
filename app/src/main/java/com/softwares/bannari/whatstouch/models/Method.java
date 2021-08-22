package com.softwares.bannari.whatstouch.models;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.view.View;

import androidx.core.content.FileProvider;
import com.softwares.bannari.whatstouch.onclick.OnClick;
import com.softwares.bannari.whatstouch.R;

import java.util.ArrayList;

public class Method extends FileProvider {

    private final String myPreference = "link";
    public final Activity activity;
    public final SharedPreferences.Editor editor;
    ArrayList<MediaModel> arrayList;
    private OnClick onClick;
    private final SharedPreferences pref;

    @SuppressLint("CommitPrefEdits")
    public Method(Activity activity) {
        this.activity = activity;
        pref = activity.getSharedPreferences(myPreference, 0); // 0 - for private mode
        editor = pref.edit();
    }

    @SuppressLint("CommitPrefEdits")
    public Method(Activity activity, OnClick onClick) {

        this.activity = activity;
        this.onClick = onClick;
        pref = activity.getSharedPreferences(myPreference, 0); // 0 - for private mode
        editor = pref.edit();

    }


    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    public void setStatusBarGradient() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            activity.getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
            activity.getWindow().setStatusBarColor(Color.TRANSPARENT);
        }
    }

    public void share(String link, MediaType mediaType) {

        Intent shareIntent = new Intent();
        shareIntent.setAction(Intent.ACTION_SEND);
        if (mediaType==MediaType.PHOTO) {
            shareIntent.setType("image/*");
        } else {
            shareIntent.setType("video/*");
        }
        shareIntent.putExtra(Intent.EXTRA_TEXT, activity.getResources().getString(R.string.app_link));
        shareIntent.putExtra(Intent.EXTRA_STREAM, Uri.parse(link));
        activity.startActivity(Intent.createChooser(shareIntent, activity.getResources().getString(R.string.share_to)));

    }

    public void click(final int position, ArrayList<MediaModel> arrayList) {
        onClick.position(position);
        this.arrayList = arrayList;
    }

}

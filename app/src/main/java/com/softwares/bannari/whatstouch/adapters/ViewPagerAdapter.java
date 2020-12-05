package com.softwares.bannari.whatstouch.adapters;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.viewpager.widget.PagerAdapter;

import com.bumptech.glide.Glide;
import com.softwares.bannari.whatstouch.Activity.VideoPlayer;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.viewholders.TouchImageView;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;

public class ViewPagerAdapter extends PagerAdapter {
    public final static String TAG = "ViewPagerAdapter";
    ArrayList<MediaModel> arrayList;
    private final Activity activity;

    public ViewPagerAdapter(Activity activity, ArrayList<MediaModel> arrayList) {
        this.activity = activity;
        this.arrayList = arrayList;
    }


    @NotNull
    @Override
    public Object instantiateItem(@NotNull ViewGroup container, final int position) {

        LayoutInflater layoutInflater = (LayoutInflater) activity.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert layoutInflater != null;
        View view = layoutInflater.inflate(R.layout.viewpager_gallery_view, container, false);

        TouchImageView touchImageView = view.findViewById(R.id.imageView_image_show_adapter);
        ImageView imageView_play = view.findViewById(R.id.gallery_view_play_button);

        Glide.with(activity).load(arrayList.get(position).getPath())
                .placeholder(R.drawable.gallery_imageview_gradient_background)
                .into(touchImageView);

        if (arrayList.get(position).mediaType == MediaType.PHOTO) {
            imageView_play.setVisibility(View.GONE);
        }


        imageView_play.setOnClickListener(v -> {
            Log.i(TAG, arrayList.get(position).getPath());

            activity.startActivity(new Intent(activity, VideoPlayer.class)
                    .putExtra("link", arrayList.get(position).getPath()));

        });

        container.addView(view);

        return view;
    }

    @Override
    public int getCount() {
        return (null != arrayList ? arrayList.size() : 0);
    }

    @Override
    public int getItemPosition(@NonNull Object object) {
        return POSITION_NONE;
    }

    @Override
    public boolean isViewFromObject(@NonNull View view, @NonNull Object obj) {
        return view == obj;
    }


    @Override
    public void destroyItem(ViewGroup container, int position, @NonNull Object object) {
        container.removeView((View) object);
    }
}


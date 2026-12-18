package com.softwares.bannari.whatstouch.adapters;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.net.Uri;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.BitmapTransitionOptions;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.gms.ads.nativead.NativeAd;
//import com.softwares.bannari.whatstouch.BuildConfig;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.tasks.DeleteService;
import com.softwares.bannari.whatstouch.utils.AdUnifiedListening;
import com.softwares.bannari.whatstouch.utils.AdsManager;
import com.softwares.bannari.whatstouch.utils.Util;
import com.softwares.bannari.whatstouch.viewholders.LatestUpdatesGalleryViewHolders;

import java.util.ArrayList;
import java.util.List;

public class GalleryCardAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_AD = 0;
    private static final int TYPE_NORMAL = 1;
    private final Method method;
    final Context context;

    List<MediaModel> mediaModelList;
    private final ArrayList<Object> totalDataList = new ArrayList<>();


    public GalleryCardAdapter(Method method, Context context) {
        this.method = method;
        this.context = context;
    }

    public void setGallery(List<MediaModel> mediaModelList) {
        totalDataList.clear();
        this.mediaModelList = mediaModelList;
        totalDataList.addAll(mediaModelList);

        // Native ads are intentionally not injected here: this adapter has no ad view type, and
        // inserting a NativeAd into the list made onBindViewHolder throw ClassCastException.
        notifyDataSetChanged();

    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
//        if (viewType == TYPE_AD) {
//            View view = LayoutInflater.from(this.context).inflate(R.layout.ad_template_small_card, parent, false);
//            return new AdTemplateViewHolderCard(view);
//        }
        View view = LayoutInflater.from(this.context).inflate(R.layout.older_cuts_image_layout, parent, false);
        return new LatestUpdatesGalleryViewHolders(view);
    }

    private static Activity activityOf(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) return (Activity) context;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (!(totalDataList.get(position) instanceof MediaModel)) {
            return;
        }
        LatestUpdatesGalleryViewHolders vh = (LatestUpdatesGalleryViewHolders) holder;
        MediaModel mediaModel = (MediaModel) totalDataList.get(position);

        Object source = (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && mediaModel.getLegacyPath() != null)
                ? mediaModel.getLegacyPath()
                : (mediaModel.getUriPath() != null ? Uri.parse(mediaModel.getUriPath()) : mediaModel.getLegacyPath());
        if (source != null) {
            RequestOptions centerCrop = new RequestOptions().override(vh.olderCutsThumbnail.getWidth(), vh.olderCutsThumbnail.getHeight()).centerCrop();
            Glide.with(vh.itemView).asBitmap().apply(centerCrop).load(source).transition(BitmapTransitionOptions.withCrossFade()).into(vh.olderCutsThumbnail);
        }

        vh.olderCutsThumbnail.setOnClickListener(view -> method.click(mediaModel.index, (ArrayList<MediaModel>) mediaModelList));

        vh.galleryViewDeleteBtn.setOnClickListener(v -> {

            ArrayList<String> selectedMedia = new ArrayList<>();

            if (mediaModel.setLegacyFolderPath != null) {
                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
                    selectedMedia.add(mediaModel.getFolderUriPath());
                } else {
                    selectedMedia.add(mediaModel.setLegacyFolderPath);
                }
            } else if (mediaModel.getUriPath() != null || mediaModel.getLegacyPath() != null) {
                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
                    selectedMedia.add(mediaModel.getUriPath());
                } else {
                    selectedMedia.add(mediaModel.getLegacyPath());
                }
            }
            selectedMedia.removeAll(java.util.Collections.singleton((String) null));
            if (selectedMedia.isEmpty()) return;

            new DeleteService(selectedMedia, context.getApplicationContext()).delete();

            totalDataList.remove(mediaModel);
            notifyDataSetChanged();
        });

        if (mediaModel.setLegacyFolderPath == null || mediaModel.setLegacyFolderPath.length() == 0) {
            vh.shareBtn.setOnClickListener(view -> {
                Activity activity = activityOf(context);
                if (activity == null) return;
                final ArrayList<String> selectedPaths = new ArrayList<>();
                String path = Build.VERSION.SDK_INT > Build.VERSION_CODES.Q ? mediaModel.getUriPath() : mediaModel.getLegacyPath();
                if (path == null) path = mediaModel.getUriPath();
                if (path == null) return;
                selectedPaths.add(path);
                Util.shareMultipleWithPath(selectedPaths, activity);
            });
        } else {
            vh.shareBtn.setOnClickListener(view -> {
                Activity activity = activityOf(context);
                if (activity != null) {
                    Util.shareMultipleFiles(mediaModel.setLegacyFolderPath, activity);
                }
            });
        }
        vh.galleryViewPlayBtn.setVisibility(mediaModel.mediaType == MediaType.PHOTO ? View.GONE : View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return totalDataList.size();
    }

    @Override
    public int getItemViewType(int position) {
        return totalDataList.get(position) instanceof NativeAd ? TYPE_AD : TYPE_NORMAL;
    }

}

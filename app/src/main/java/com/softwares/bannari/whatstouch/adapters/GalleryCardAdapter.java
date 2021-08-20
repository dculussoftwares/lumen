package com.softwares.bannari.whatstouch.adapters;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.documentfile.provider.DocumentFile;
import androidx.recyclerview.widget.RecyclerView;

import com.anggrayudi.storage.file.DocumentFileUtils;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.BitmapTransitionOptions;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.gms.ads.formats.UnifiedNativeAd;
import com.softwares.bannari.whatstouch.BuildConfig;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.Utils.AdUnifiedListening;
import com.softwares.bannari.whatstouch.Utils.AdsManager;
import com.softwares.bannari.whatstouch.Utils.Util;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.tasks.DeleteService;
import com.softwares.bannari.whatstouch.viewholders.AdTemplateViewHolderCard;
import com.softwares.bannari.whatstouch.viewholders.LatestUpdatesGalleryViewHolders;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class GalleryCardAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_AD = 0;
    private static final int TYPE_NORMAL = 1;
    private final Method method;
    Context context;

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

        AdsManager adsManager = new AdsManager(context);
        final List<UnifiedNativeAd> ads = new ArrayList<>();
        adsManager.createUnifiedAds(2, BuildConfig.DEBUG ? R.string.ads_native_uid_demo : R.string.ads_native_latest_oldercuts, new AdUnifiedListening() {
            @Override
            public void onUnifiedNativeAdLoaded(UnifiedNativeAd unifiedNativeAd) {
                ads.add(unifiedNativeAd);
                if (!getAdLoader().isLoading()) {
                    if (ads.size() >= 1 && totalDataList.size() >= 3)
                        totalDataList.add(0, ads.get(0));
                    if (mediaModelList.size() >= 3 && ads.size() >= 2 && totalDataList.size() >= 3)
                        totalDataList.add(2, ads.get(1));
                    notifyDataSetChanged();
                }

            }
        });
        notifyDataSetChanged();

    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_AD) {
            View view = LayoutInflater.from(this.context).inflate(R.layout.ad_template_small_card, parent, false);
            return new AdTemplateViewHolderCard(view);
        }
        View view = LayoutInflater.from(this.context).inflate(R.layout.older_cuts_image_layout, parent, false);
        return new LatestUpdatesGalleryViewHolders(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int viewType = getItemViewType(position);
        if (viewType == TYPE_AD) {
            AdTemplateViewHolderCard vh = (AdTemplateViewHolderCard) holder;
            vh.setUnifiedNativeAd((UnifiedNativeAd) totalDataList.get(position));
            return;
        }

        LatestUpdatesGalleryViewHolders latestUpdatesGalleryViewHolders = (LatestUpdatesGalleryViewHolders) holder;
        MediaModel mediaModel = (MediaModel) totalDataList.get(position);


        RequestOptions centerCrop = new RequestOptions().override(latestUpdatesGalleryViewHolders.olderCutsThumbnail.getWidth(), latestUpdatesGalleryViewHolders.olderCutsThumbnail.getHeight()).centerCrop();
        Glide.with(context).asBitmap().apply(centerCrop).load(mediaModel.getLegacyPath() != null ? mediaModel.getLegacyPath() : Uri.parse(mediaModel.getUriPath())).transition(BitmapTransitionOptions.withCrossFade()).into(latestUpdatesGalleryViewHolders.olderCutsThumbnail);


        latestUpdatesGalleryViewHolders.olderCutsThumbnail.setOnClickListener(view -> {
            method.click(mediaModel.index, (ArrayList<MediaModel>) mediaModelList);
        });

        latestUpdatesGalleryViewHolders.galleryViewDeleteBtn.setOnClickListener(v -> {
//            if (mediaModel.setLegacyFolderPath != null) {
//                Util.deleteFiles(new File(mediaModel.setLegacyFolderPath));
//            } else if (mediaModel.path != null) {
//                Util.deleteFiles(new File(mediaModel.path));
//
//            }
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

//            final DocumentFile documentFile = DocumentFile.fromSingleUri(context, Uri.parse(mediaModel.getFolderUriPath()));
//            DocumentFileUtils.deleteRecursively(documentFile,context);

            new DeleteService(selectedMedia, context).delete();

            totalDataList.remove(position);
            notifyDataSetChanged();
        });

        if (mediaModel.setLegacyFolderPath == null || mediaModel.setLegacyFolderPath.length() == 0) {
            latestUpdatesGalleryViewHolders.shareBtn.setOnClickListener(view -> {
//                method.share(mediaModel.getUriPath(), mediaModel.mediaType);


                final ArrayList<String> selectedPaths = new ArrayList<>();

                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
                    selectedPaths.add(mediaModel.getUriPath());
                } else {
                    selectedPaths.add(mediaModel.getLegacyPath());
                }


                Util.shareMultipleWithPath(selectedPaths, (Activity) context);
            });
        } else {
            latestUpdatesGalleryViewHolders.shareBtn.setOnClickListener(view -> Util.shareMultipleFiles(mediaModel.setLegacyFolderPath, (Activity) context));
        }
        if (mediaModel.mediaType == MediaType.PHOTO) {
            latestUpdatesGalleryViewHolders.galleryViewPlayBtn.setVisibility(View.GONE);
        } else
            latestUpdatesGalleryViewHolders.galleryViewPlayBtn.setVisibility(View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return totalDataList.size();
    }

    @Override
    public int getItemViewType(int position) {
        return totalDataList.get(position) instanceof UnifiedNativeAd ? TYPE_AD : TYPE_NORMAL;
    }

}

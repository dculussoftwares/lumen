package com.softwares.bannari.whatstouch.adapters;

import android.content.Context;
import android.graphics.Color;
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
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.helpers.MultiSelectionListners;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.viewholders.GalleryViewHolder;

import java.util.ArrayList;

public class GalleryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_AD = 0;
    private static final int TYPE_NORMAL = 1;
    private final Method method;
    private boolean isLongSelected = false;
    final Context context;
    final ArrayList<Integer> randomNumberArrayList = new ArrayList<>();
    private final ArrayList<Object> totalDataList = new ArrayList<>();
    final MultiSelectionListners multiSelectionListners;
    ArrayList<MediaModel> mediaModelList;

    public GalleryAdapter(Method method, Context context, MultiSelectionListners multiSelectionListners) {
        this.method = method;
        this.context = context;
        this.multiSelectionListners = multiSelectionListners;
    }


    public void setGallery(ArrayList<MediaModel> mediaModelList) {
        this.mediaModelList = mediaModelList;

        totalDataList.clear();
        totalDataList.addAll(mediaModelList);
//        int size = mediaModelList.size();
//        if (size >= ADS_BASE_CONSTANT) {
//            int numOfAds = size / ADS_BASE_CONSTANT;
//            randomNumberArrayList.clear();
//
//            Random rand = new Random();
//            int res;
//            for (int i = 0; i < numOfAds; i++) {
//                int randomNum = rand.nextInt(ADS_BASE_CONSTANT);
//                if (randomNum == 0) {
//                    randomNum++;
//                }
//                res = randomNum + (i * ADS_BASE_CONSTANT);
//                randomNumberArrayList.add(res);
//            }
//            AdsManager adsManager = new AdsManager(context);
//            final List<UnifiedNativeAd> ads = new ArrayList<>();
//            adsManager.createUnifiedAds(numOfAds, BuildConfig.DEBUG ? R.string.ads_native_uid_demo : R.string.ads_native_uid_gallery, new AdUnifiedListening() {
//                @Override
//                public void onUnifiedNativeAdLoaded(UnifiedNativeAd unifiedNativeAd) {
//                    ads.add(unifiedNativeAd);
//                    if (!getAdLoader().isLoading()) {
//                        for (int i = 0; i < randomNumberArrayList.size(); i++) {
//                            totalDataList.add(randomNumberArrayList.get(i), ads.get(i));
//                        }
//                        notifyDataSetChanged();
//                    }
//
//                }
//            });
//            notifyDataSetChanged();
//
//        }


    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
//        if (viewType == TYPE_AD) {
//            View view = LayoutInflater.from(this.context).inflate(R.layout.ad_template_small, parent, false);
//            return new AdTemplateViewHolder(view);
//        }
        View view = LayoutInflater.from(this.context).inflate(R.layout.gallery_image_layout, parent, false);
        return new GalleryViewHolder(view);
    }

    private static Object loadModelFor(MediaModel mediaModel) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && mediaModel.getLegacyPath() != null) {
            return mediaModel.getLegacyPath();
        }
        return mediaModel.getUriPath() != null ? Uri.parse(mediaModel.getUriPath()) : mediaModel.getLegacyPath();
    }

    private static String pathOf(MediaModel mediaModel) {
        String path = Build.VERSION.SDK_INT > Build.VERSION_CODES.Q ? mediaModel.getUriPath() : mediaModel.getLegacyPath();
        return path != null ? path : mediaModel.getUriPath();
    }

    private static void applySelection(GalleryViewHolder vh, boolean selected) {
        vh.selected_media.setVisibility(selected ? View.VISIBLE : View.GONE);
        vh.un_selected_media.setVisibility(selected ? View.GONE : View.VISIBLE);
        if (!selected) {
            vh.selected_media.setBackgroundColor(Color.TRANSPARENT);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (!(totalDataList.get(position) instanceof MediaModel)) {
            return;
        }
        GalleryViewHolder galleryViewHolder = (GalleryViewHolder) holder;
        MediaModel mediaModel = (MediaModel) totalDataList.get(position);
        Object source = loadModelFor(mediaModel);
        if (source != null) {
            RequestOptions centerCrop = new RequestOptions().override(galleryViewHolder.imageView.getWidth(), galleryViewHolder.imageView.getHeight()).centerCrop();
            Glide.with(galleryViewHolder.itemView).asBitmap().apply(centerCrop).load(source).transition(BitmapTransitionOptions.withCrossFade()).into(galleryViewHolder.imageView);
        }
        galleryViewHolder.imageViewPlay.setVisibility(mediaModel.mediaType == MediaType.VIDEO ? View.VISIBLE : View.GONE);
        applySelection(galleryViewHolder, mediaModel.isSelected);

        galleryViewHolder.imageView.setOnClickListener(view -> {
            if (isLongSelected) {
                toggle(galleryViewHolder, mediaModel);
            } else {
                method.click(mediaModel.index, mediaModelList);
            }
        });

        galleryViewHolder.imageView.setOnLongClickListener(v -> {
            isLongSelected = true;
            multiSelectionListners.selectActionBar(true);
            if (!mediaModel.isSelected) {
                toggle(galleryViewHolder, mediaModel);
            }
            return true;
        });
        galleryViewHolder.un_selected_media.setOnClickListener(v -> {
            isLongSelected = true;
            multiSelectionListners.selectActionBar(true);
            if (!mediaModel.isSelected) {
                toggle(galleryViewHolder, mediaModel);
            }
        });
    }

    private void toggle(GalleryViewHolder vh, MediaModel mediaModel) {
        mediaModel.isSelected = !mediaModel.isSelected;
        applySelection(vh, mediaModel.isSelected);
        String path = pathOf(mediaModel);
        if (path == null) return;
        if (mediaModel.isSelected) {
            multiSelectionListners.selectedItem(path);
        } else {
            multiSelectionListners.removedItem(path);
        }
    }

    @Override
    public int getItemCount() {
        return totalDataList.size();
    }

    @Override
    public int getItemViewType(int position) {
        return totalDataList.get(position) instanceof NativeAd ? TYPE_AD : TYPE_NORMAL;
    }

    public void removeAllItems() {
        isLongSelected = false;
        for (Object o : totalDataList) {
            if (o instanceof MediaModel) {
                ((MediaModel) o).isSelected = false;
            }
        }
        multiSelectionListners.selectActionBar(false);
        notifyDataSetChanged();
    }
}

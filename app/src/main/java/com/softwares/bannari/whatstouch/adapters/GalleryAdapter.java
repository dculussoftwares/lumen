package com.softwares.bannari.whatstouch.adapters;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.BitmapTransitionOptions;
import com.bumptech.glide.request.BaseRequestOptions;
import com.bumptech.glide.request.RequestOptions;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.gms.ads.formats.UnifiedNativeAd;
import com.softwares.bannari.whatstouch.BuildConfig;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.Utils.AdUnifiedListening;
import com.softwares.bannari.whatstouch.Utils.AdsManager;
import com.softwares.bannari.whatstouch.helpers.MultiSelectionListners;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.viewholders.AdTemplateViewHolder;
import com.softwares.bannari.whatstouch.viewholders.GalleryViewHolder;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.softwares.bannari.whatstouch.models.Constants.ADS_BASE_CONSTANT;

public class GalleryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_AD = 0;
    private static final int TYPE_NORMAL = 1;
    private final Method method;
    private boolean isLongSelected = false;
    Context context;
    ArrayList<Integer> randomNumberArrayList = new ArrayList<>();
    private final ArrayList<Object> totalDataList = new ArrayList<>();
    MultiSelectionListners multiSelectionListners;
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
        int size = mediaModelList.size();
        if (size >= ADS_BASE_CONSTANT) {
            int numOfAds = size / ADS_BASE_CONSTANT;
            randomNumberArrayList.clear();

            Random rand = new Random();
            int res;
            for (int i = 0; i < numOfAds; i++) {
                int randomNum = rand.nextInt(ADS_BASE_CONSTANT);
                if (randomNum == 0) {
                    randomNum++;
                }
                res = randomNum + (i * ADS_BASE_CONSTANT);
                randomNumberArrayList.add(res);
            }
            AdsManager adsManager = new AdsManager(context);
            final List<UnifiedNativeAd> ads = new ArrayList<>();
            adsManager.createUnifiedAds(numOfAds, BuildConfig.DEBUG ? R.string.ads_native_uid_demo : R.string.ads_native_uid_gallery, new AdUnifiedListening() {
                @Override
                public void onUnifiedNativeAdLoaded(UnifiedNativeAd unifiedNativeAd) {
                    ads.add(unifiedNativeAd);
                    if (!getAdLoader().isLoading()) {
                        for (int i = 0; i < randomNumberArrayList.size(); i++) {
                            totalDataList.add(randomNumberArrayList.get(i), ads.get(i));
                        }
                        notifyDataSetChanged();
                    }

                }
            });
            notifyDataSetChanged();

        }


    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_AD) {
            View view = LayoutInflater.from(this.context).inflate(R.layout.ad_template_small, parent, false);
            return new AdTemplateViewHolder(view);
        }
        View view = LayoutInflater.from(this.context).inflate(R.layout.gallery_image_layout, parent, false);
        return new GalleryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int itemViewType = getItemViewType(position);
        if (itemViewType == TYPE_AD) {
            AdTemplateViewHolder vh = (AdTemplateViewHolder) holder;
            vh.setUnifiedNativeAd((UnifiedNativeAd) totalDataList.get(position));
            return;
        }
        GalleryViewHolder galleryViewHolder = (GalleryViewHolder) holder;
        MediaModel mediaModel = (MediaModel) totalDataList.get(position);
        RequestOptions centerCrop = new RequestOptions().override(galleryViewHolder.imageView.getWidth(), galleryViewHolder.imageView.getHeight()).centerCrop();
//
//        InputStream is = context.getContentResolver().openInputStream(imageUri);
//        Bitmap bitmap = BitmapFactory.decodeStream(is);
//
//        Glide.with(context).load(mediaModel.getUri()).apply((BaseRequestOptions<?>) RequestOptions.diskCacheStrategyOf(DiskCacheStrategy.NONE)).into(galleryViewHolder.imageView);
        Glide.with(context).asBitmap().apply(centerCrop).load(mediaModel.absolutePath != null ? mediaModel.absolutePath : Uri.parse(mediaModel.getUriPath())).transition(BitmapTransitionOptions.withCrossFade()).into(galleryViewHolder.imageView);


//        Glide.with(context).asBitmap().load(mediaModel.getPath()).apply((BaseRequestOptions<?>) ((RequestOptions) ((RequestOptions) ((RequestOptions) ((RequestOptions) ((RequestOptions) new RequestOptions()
//                .placeholder((int) R.drawable.ic_image)).error((int) R.drawable.ic_image)).centerCrop()).dontAnimate()).fitCenter()).dontTransform()).thumbnail(0.1f).into(new SimpleTarget<Bitmap>(this) {
//            public void onResourceReady(Bitmap bitmap, Transition<? super Bitmap> transition) {
////                fileHolder.imageViewImageMedia.setImageBitmap(bitmap);
//            }
//        });

//        Glide.with(context).load(mediaModel.getPath()).apply((BaseRequestOptions<?>) RequestOptions.diskCacheStrategyOf(DiskCacheStrategy.NONE)).into(imageView);

        if (mediaModel.mediaType == MediaType.PHOTO) {
            galleryViewHolder.imageViewPlay.setVisibility(View.GONE);
        } else if (mediaModel.mediaType == MediaType.VIDEO) {
            galleryViewHolder.imageViewPlay.setVisibility(View.VISIBLE);
        } else {
            galleryViewHolder.imageViewPlay.setVisibility(View.GONE);
        }

        galleryViewHolder.imageView.setOnClickListener(view -> {
            if (isLongSelected) {
                clickItem(galleryViewHolder, position);
            } else {
                method.click(mediaModel.index, (ArrayList<MediaModel>) mediaModelList);
            }
        });

        galleryViewHolder.imageView.setOnLongClickListener(v -> {
            mediaModel.isSelected = true;
            isLongSelected = true;
            multiSelectionListners.selectActionBar(true);
            clickItem(galleryViewHolder, position);
            return true;
        });
        galleryViewHolder.un_selected_media.setOnClickListener(v -> {
            mediaModel.isSelected = true;
            isLongSelected = true;
            multiSelectionListners.selectActionBar(true);
            clickItem(galleryViewHolder, position);
//            return true;
        });
    }

    private void clickItem(GalleryViewHolder galleryViewHolder, int position) {
        if (galleryViewHolder.selected_media.getVisibility() == View.GONE) {
            galleryViewHolder.selected_media.setVisibility(View.VISIBLE);
            galleryViewHolder.un_selected_media.setVisibility(View.GONE);
            Object mediaModel = totalDataList.get(position);
            if ((mediaModel instanceof MediaModel)) {
                if(Build.VERSION.SDK_INT>Build.VERSION_CODES.Q){
                    multiSelectionListners.selectedItem(((MediaModel) mediaModel).getUriPath());
                }
                else {
                    multiSelectionListners.selectedItem(((MediaModel) mediaModel).getLegacyPath());
                }

            }
        } else {
            galleryViewHolder.selected_media.setVisibility(View.GONE);
            galleryViewHolder.un_selected_media.setVisibility(View.VISIBLE);
            galleryViewHolder.selected_media.setBackgroundColor(Color.TRANSPARENT);

            Object mediaModel = totalDataList.get(position);
            if ((mediaModel instanceof MediaModel)) {
                multiSelectionListners.removedItem(((MediaModel) mediaModel).uriPath);
            }

        }
    }

    @Override
    public int getItemCount() {
        return totalDataList.size();
    }

    @Override
    public int getItemViewType(int position) {
        return totalDataList.get(position) instanceof UnifiedNativeAd ? TYPE_AD : TYPE_NORMAL;
    }

    public void removeAllItems() {
        isLongSelected = false;
        multiSelectionListners.selectActionBar(false);
    }
}

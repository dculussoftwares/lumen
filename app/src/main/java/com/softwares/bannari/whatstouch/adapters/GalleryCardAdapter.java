package com.softwares.bannari.whatstouch.adapters;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.BitmapTransitionOptions;
import com.bumptech.glide.request.RequestOptions;
import com.google.android.gms.ads.formats.UnifiedNativeAd;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.Utils.AdUnifiedListening;
import com.softwares.bannari.whatstouch.Utils.AdsManager;
import com.softwares.bannari.whatstouch.Utils.Util;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.Method;
import com.softwares.bannari.whatstouch.viewholders.AdTemplateViewHolderCard;
import com.softwares.bannari.whatstouch.viewholders.LatestUpdatesGalleryViewHolders;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.softwares.bannari.whatstouch.models.Constants.ADS_BASE_CONSTANT;

public class GalleryCardAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_AD = 0;
    private static final int TYPE_NORMAL = 1;
    private final Method method;
    Context context;
    private boolean isAdsLoaded = false;
    List<MediaModel> mediaModelList1;
    private final ArrayList<Object> totalDataList = new ArrayList<>();
    ArrayList<Integer> randomNumberArrayList = new ArrayList<>();

    public GalleryCardAdapter(Method method, Context context) {
        this.method = method;
        this.context = context;
    }

    public void setGallery(List<MediaModel> mediaModelList) {
        totalDataList.clear();
        mediaModelList1 = mediaModelList;
        totalDataList.addAll(mediaModelList);
        int size = mediaModelList.size();
        if (size >= ADS_BASE_CONSTANT) {
            int numOfAds = size / ADS_BASE_CONSTANT;
            randomNumberArrayList.clear();
            Random rand = new Random();
            int res;
            for (int i = 0; i < numOfAds; i++) {
                int randomNum = rand.nextInt(ADS_BASE_CONSTANT);
                res = randomNum + (i * ADS_BASE_CONSTANT);
                randomNumberArrayList.add(res);
            }
            AdsManager adsManager = new AdsManager(context);
            final List<UnifiedNativeAd> ads = new ArrayList<>();
            adsManager.createUnifiedAds(numOfAds, R.string.ads_native_uid, new AdUnifiedListening() {
                @Override
                public void onUnifiedNativeAdLoaded(UnifiedNativeAd unifiedNativeAd) {
                    ads.add(unifiedNativeAd);
                    if (!getAdLoader().isLoading()) {
                        isAdsLoaded = true;
                        for (int i = 0; i < randomNumberArrayList.size(); i++) {
                            int index=randomNumberArrayList.get(i);
                            totalDataList.add(index, ads.get(i));
                        }
                        notifyDataSetChanged();
                    } else {
                        isAdsLoaded = false;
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
            View view = LayoutInflater.from(this.context).inflate(R.layout.ad_template_small_card, parent, false);
            return new AdTemplateViewHolderCard(view);
        }
        View view = LayoutInflater.from(this.context).inflate(R.layout.older_cuts_image_layout, parent, false);
        return new LatestUpdatesGalleryViewHolders(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        int viewtype = getItemViewType(position);
        if (viewtype == TYPE_AD) {
            AdTemplateViewHolderCard vh = (AdTemplateViewHolderCard) holder;
            vh.setUnifiedNativeAd((UnifiedNativeAd) totalDataList.get(position));
            return;
        }

        LatestUpdatesGalleryViewHolders latestUpdatesGalleryViewHolders = (LatestUpdatesGalleryViewHolders) holder;
        MediaModel mediaModel = (MediaModel) totalDataList.get(position);


        RequestOptions centerCrop = new RequestOptions().override(latestUpdatesGalleryViewHolders.olderCutsThumbnail.getWidth(), latestUpdatesGalleryViewHolders.olderCutsThumbnail.getHeight()).centerCrop();
        Glide.with(context).asBitmap().apply(centerCrop).load(mediaModel.getPath()).transition(BitmapTransitionOptions.withCrossFade()).into(latestUpdatesGalleryViewHolders.olderCutsThumbnail);

        latestUpdatesGalleryViewHolders.olderCutsThumbnail.setOnClickListener(view -> {
            int adjustmentConstant = 0;
            if (randomNumberArrayList.size() > 0 && isAdsLoaded) {
                int firstMinimum = randomNumberArrayList.get(0);
                if (position >= firstMinimum) {
                    for (int randomNumber : randomNumberArrayList) {
                        if (position < randomNumber) {
                            break;
                        } else {
                            adjustmentConstant++;
                        }
                    }
                }
            }
            method.click(position - adjustmentConstant, (ArrayList<MediaModel>) mediaModelList1);
        });

        latestUpdatesGalleryViewHolders.galleryViewDeleteBtn.setOnClickListener(v -> {
            Log.i("omm", mediaModel.path+"--"+mediaModel.folderPath);
            if(mediaModel.folderPath!=null){
                deleteRecursive(new File(mediaModel.folderPath));
            }
            else if(mediaModel.path!=null)
            {
                deleteRecursive(new File(mediaModel.path));
            }
            totalDataList.remove(position);
            notifyDataSetChanged();
        });

        if (mediaModel.folderPath == null || mediaModel.folderPath.length() == 0) {
            latestUpdatesGalleryViewHolders.shareBtn.setOnClickListener(view -> {
                method.share(mediaModel.getPath(), mediaModel.mediaType);
                Log.i("omm","omm");
            });
        } else {
            latestUpdatesGalleryViewHolders.shareBtn.setOnClickListener(view -> {
                Util.shareMultipleFiles(mediaModel.folderPath, (Activity) context);
                Log.i("omm","omm");
            });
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

    void deleteRecursive(File fileOrDirectory) {
        if (fileOrDirectory.isDirectory())
            for (File child : fileOrDirectory.listFiles())
                deleteRecursive(child);

        fileOrDirectory.delete();
    }
}

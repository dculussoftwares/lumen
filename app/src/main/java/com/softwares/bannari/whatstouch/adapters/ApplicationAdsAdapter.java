package com.softwares.bannari.whatstouch.adapters;

import static com.softwares.bannari.whatstouch.utils.Util.openBrowser;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.models.ApplicationAdsModel;
import com.softwares.bannari.whatstouch.models.Constants;

import java.util.List;


public class ApplicationAdsAdapter extends RecyclerView.Adapter<ApplicationAdsAdapter.Application_Ads_ViewHolder> {

    private final List<ApplicationAdsModel> applicationAdsModelList;
    private final Context context;

    public ApplicationAdsAdapter(List<ApplicationAdsModel> applicationAdsModelList, Context context) {
        this.applicationAdsModelList = applicationAdsModelList;
        this.context = context;
    }

    @NonNull
    @Override
    public Application_Ads_ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(context).inflate(R.layout.application_ads_cardview,
                parent,
                false);
        return new Application_Ads_ViewHolder(itemView);
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    public void onBindViewHolder(@NonNull Application_Ads_ViewHolder holder, int position) {
        final ApplicationAdsModel application_ads = applicationAdsModelList.get(position);
        holder.applicationNameTextView.setText(application_ads.getApplicationName());
        holder.applicationReviewTextView.setText(application_ads.getApplicationReview());
        Glide.with(context)
                .load(application_ads.getApplicationBkgImg())
                .override(holder.applicationBkgImageView.getWidth(), holder.applicationBkgImageView.getHeight())
                .into(holder.applicationBkgImageView);
        Glide.with(context)
                .load(application_ads.getApplicationIcon())
                .override(holder.applicationIcon.getWidth(), holder.applicationIcon.getHeight())
                .into(holder.applicationIcon);
        if (application_ads.isFullScreenAd()) {
            holder.applicationInstall.setVisibility(View.GONE);
            holder.applicationIcon.setVisibility(View.GONE);
            holder.applicationNameTextView.setVisibility(View.GONE);
            holder.applicationReviewTextView.setVisibility(View.GONE);
        } else {

            holder.applicationInstall.setVisibility(View.VISIBLE);
            holder.applicationIcon.setVisibility(View.VISIBLE);
            holder.applicationNameTextView.setVisibility(View.VISIBLE);
            holder.applicationReviewTextView.setVisibility(View.VISIBLE);
        }
        if(application_ads.isGradientEnabled()){
            holder.applicationBkgImageView.setForeground(context.getDrawable(R.drawable.older_cuts_gradient));
        }


        holder.applicationAdCardNoTextView.setText(new StringBuilder().append(position + 1).append("/").append(applicationAdsModelList.size()));
        holder.applicationInstall.setOnClickListener(v -> {
            openBrowser(application_ads.getAppLink(), context);
            FirebaseAnalytics mFirebaseAnalytics = FirebaseAnalytics.getInstance(context);
            Bundle inAdsBundles = new Bundle();
            inAdsBundles.putString(Constants.ANALYTICS_API_ADS_CLICK_EVENT,application_ads.getAppLink());
            mFirebaseAnalytics.logEvent(application_ads.getAppId(), inAdsBundles);
        });
        holder.applicationInstall.setText(application_ads.getButtonName());
    }



    @Override
    public int getItemCount() {
        return this.applicationAdsModelList.size();
    }

    public static class Application_Ads_ViewHolder extends RecyclerView.ViewHolder {

        final TextView applicationNameTextView;
        final TextView applicationReviewTextView;
        final TextView applicationAdCardNoTextView;
        final ImageView applicationBkgImageView;
        final ImageView applicationIcon;
        final Button applicationInstall;

        public Application_Ads_ViewHolder(@NonNull View itemView) {
            super(itemView);
            applicationNameTextView = itemView.findViewById(R.id.application_ads_name);
            applicationReviewTextView = itemView.findViewById(R.id.application_ads_review);
            applicationBkgImageView = itemView.findViewById(R.id.application_ads_image);
            applicationAdCardNoTextView = itemView.findViewById(R.id.application_ads_card_number);
            applicationIcon = itemView.findViewById(R.id.application_ads_icon);
            applicationInstall = itemView.findViewById(R.id.application_ads_install_btn);
        }
    }
}


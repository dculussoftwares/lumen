package com.softwares.bannari.whatstouch.adapters;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.models.AppItem;
import com.softwares.bannari.whatstouch.Utils.AppUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

import antonkozyriatskyi.circularprogressindicator.CircularProgressIndicator;
import bot.box.appusage.utils.UsageUtils;

public class ApplicationUsageAdapter extends RecyclerView.Adapter<ApplicationUsageAdapter.ViewHolder> {

    Context context;
    ArrayList<AppItem> arrayList;

    public ApplicationUsageAdapter(Context context, ArrayList<AppItem> arrayList) {
        this.context = context;
        this.arrayList = arrayList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater mInflater = LayoutInflater.from(parent.getContext());

        ViewGroup mainGroup = (ViewGroup) mInflater.inflate(
                R.layout.application_usage_ui, parent, false);
        return new ViewHolder(mainGroup);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppItem appItem = arrayList.get(position);


        Glide.with(context)
                .load(UsageUtils.parsePackageIcon(appItem.mPackageName, R.mipmap.ic_launcher)).
                transition(new DrawableTransitionOptions().crossFade())
                .into(holder.appIconImageView);

        holder.mobileDataUsage.setText(UsageUtils.humanReadableByteCount(appItem.mobileData));
        holder.wifiDataUsage.setText(UsageUtils.humanReadableByteCount(appItem.wifiData));
        holder.appUsageLastLaunch.setText(new SimpleDateFormat("yyyy.MM.dd HH:mm:ss", Locale.getDefault()).format(new Date(appItem.mEventTime)));
        holder.appUsageLaunchTimes.setText(appItem.mCount + " " + context.getResources().getString(R.string.times));
        holder.appUsageAppName.setText(appItem.mName);
        long maxVal = (long) Math.pow(10, ((appItem.mUsageTime + "").length()));
        holder.circularProgress.setMaxProgress(maxVal);
        holder.circularProgress.setCurrentProgress(appItem.mUsageTime);
        holder.circularProgress.setProgressTextAdapter(currentProgress -> AppUtil.formatMilliSeconds(appItem.mUsageTime));

    }

    @Override
    public int getItemCount() {
        return (null != arrayList ? arrayList.size() : 0);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public ImageView appIconImageView;
        public TextView appUsageAppName, appUsageLaunchTimes, appUsageLastLaunch, wifiDataUsage, mobileDataUsage;
        public CircularProgressIndicator circularProgress;

        public ViewHolder(@NonNull View view) {
            super(view);

            this.circularProgress = view.findViewById(R.id.app_usage_time_spent);
            this.appIconImageView = view.findViewById(R.id.application_usage_application_icon);
            this.appUsageAppName = view.findViewById(R.id.app_usage_app_name);
            this.wifiDataUsage = view.findViewById(R.id.wifi_data_usage);
            this.mobileDataUsage = view.findViewById(R.id.mobile_data_usage);
            this.appUsageLastLaunch = view.findViewById(R.id.last_visit);
            this.appUsageLaunchTimes = view.findViewById(R.id.number_of_times_launched);

        }
    }
}

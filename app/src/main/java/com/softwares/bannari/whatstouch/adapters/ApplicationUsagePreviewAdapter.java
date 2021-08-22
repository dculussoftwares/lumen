package com.softwares.bannari.whatstouch.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.softwares.bannari.whatstouch.R;

import java.util.ArrayList;

public class ApplicationUsagePreviewAdapter extends RecyclerView.Adapter<ApplicationUsagePreviewAdapter.ViewHolder> {

    final Context context;
    final ArrayList<String> arrayList;

    public ApplicationUsagePreviewAdapter(Context context, ArrayList<String> arrayList) {
        this.context = context;
        this.arrayList = arrayList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater mInflater = LayoutInflater.from(parent.getContext());

        ViewGroup mainGroup = (ViewGroup) mInflater.inflate(
                R.layout.application_usage_preview_card, parent, false);
        return new ViewHolder(mainGroup);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Glide.with(context)
                .load(arrayList.get(position))
                .override(holder.appUsagePreviewImageView.getWidth(), holder.appUsagePreviewImageView.getHeight())
                .into(holder.appUsagePreviewImageView);
    }

    @Override
    public int getItemCount() {
        return (null != arrayList ? arrayList.size() : 0);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public final ImageView appUsagePreviewImageView;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            appUsagePreviewImageView = itemView.findViewById(R.id.application_usage_preview_imageview);
        }
    }
}

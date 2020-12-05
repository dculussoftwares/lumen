package com.softwares.bannari.whatstouch.viewholders;

import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.softwares.bannari.whatstouch.R;


public class GalleryViewHolder extends RecyclerView.ViewHolder{
    public ImageView imageView, imageViewPlay;
    public GalleryViewHolder(@NonNull View itemView) {
        super(itemView);

        this.imageView = itemView.findViewById(R.id.gallery_image);
        this.imageViewPlay = itemView.findViewById(R.id.imageView_wa_play);

    }
}

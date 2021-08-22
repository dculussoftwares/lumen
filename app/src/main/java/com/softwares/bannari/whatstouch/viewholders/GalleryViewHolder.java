package com.softwares.bannari.whatstouch.viewholders;

import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.softwares.bannari.whatstouch.R;


public class GalleryViewHolder extends RecyclerView.ViewHolder {
    public final ImageView imageView;
    public final ImageView imageViewPlay;
    public final ImageView selected_media;
    public final ImageView un_selected_media;
    public final CardView cardView;

    public GalleryViewHolder(@NonNull View itemView) {
        super(itemView);

        this.imageView = itemView.findViewById(R.id.gallery_image);
        this.imageViewPlay = itemView.findViewById(R.id.imageView_wa_play);
        this.selected_media = itemView.findViewById(R.id.selected_media);
        this.cardView = itemView.findViewById(R.id.gallery_image_layout);
        this.un_selected_media = itemView.findViewById(R.id.un_selected_media);

    }
}

package com.softwares.bannari.whatstouch.viewholders;

import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.softwares.bannari.whatstouch.R;


public class LatestUpdatesGalleryViewHolders extends RecyclerView.ViewHolder{
    public ImageView olderCutsThumbnail;
    public ImageButton shareBtn, galleryViewPlayBtn,deleteBtn;
    public LatestUpdatesGalleryViewHolders(@NonNull View itemView) {
        super(itemView);
        this.olderCutsThumbnail = itemView.findViewById(R.id.gallery_image);
        this.shareBtn = itemView.findViewById(R.id.older_share);
        this.galleryViewPlayBtn = itemView.findViewById(R.id.gallery_view_play_button);
        this.deleteBtn = itemView.findViewById(R.id.delete_btn);
    }
}

package com.softwares.bannari.whatstouch.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.groups.models.GroupResponse;

import java.util.ArrayList;
import java.util.List;

public class GroupSearchResultsAdapter extends RecyclerView.Adapter<GroupSearchResultsAdapter.GroupSearchResultsHolder> {

    private List<GroupResponse> groupResponses = new ArrayList<>();

    @NonNull
    @Override
    public GroupSearchResultsHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.group_item, parent, false);

        return new GroupSearchResultsHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupSearchResultsHolder holder, int position) {
        GroupResponse groupResponse = groupResponses.get(position);
        holder.categoryTextView.setText(groupResponse.categoryName);
        holder.groupNameTextView.setText(groupResponse.name);
        Glide.with(holder.itemView)
                .load(groupResponse.imageKey)
                .into(holder.thumbnailImageView);
    }

    @Override
    public int getItemCount() {
        return groupResponses.size();
    }

    public void setResult(List<GroupResponse> groupResponses) {
        this.groupResponses = groupResponses;
        notifyDataSetChanged();
    }

    class GroupSearchResultsHolder extends RecyclerView.ViewHolder {
        private TextView groupNameTextView;
        private TextView categoryTextView;
        //        private TextView publishedDateTextView;
        private ImageView thumbnailImageView;

        public GroupSearchResultsHolder(@NonNull View itemView) {
            super(itemView);

            groupNameTextView = itemView.findViewById(R.id.group_item_title);
            categoryTextView = itemView.findViewById(R.id.group_item_category);
//            publishedDateTextView = itemView.findViewById(R.id.book_item_publishedDate);
            thumbnailImageView = itemView.findViewById(R.id.group_item_smallThumbnail);
        }
    }
}

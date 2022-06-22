package com.softwares.bannari.whatstouch.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.groups.models.GroupResponse;
import com.softwares.bannari.whatstouch.helpers.GroupEditDetailListeners;

import java.util.ArrayList;
import java.util.List;

public class MyGroupsAdapter extends RecyclerView.Adapter<MyGroupsAdapter.MyGroupsHolder> {
    private List<GroupResponse> groupResponses = new ArrayList<>();
    private Context context;
    final GroupEditDetailListeners groupEditDetailListeners;

    public MyGroupsAdapter(Context context, GroupEditDetailListeners groupEditDetailListeners) {
        this.context = context;
        this.groupEditDetailListeners = groupEditDetailListeners;
    }

    @NonNull
    @Override
    public MyGroupsHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.group_item, parent, false);

        return new MyGroupsAdapter.MyGroupsHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MyGroupsHolder holder, int position) {
        GroupResponse groupResponse = groupResponses.get(position);

        holder.groupNameTextView.setText(groupResponse.name);
        Glide.with(holder.itemView)
                .load(groupResponse.imageKey)
                .into(holder.thumbnailImageView);
        holder.categoryChip.setText(groupResponse.categoryName);
        String totalConnections = groupResponse.totalNumberOfJoins + " " + context.getString(R.string.joins);
        holder.totalNumberOfJoinsTextView.setText(totalConnections);

        holder.groupCardFrameLayout.setOnClickListener(v -> groupEditDetailListeners.openEditWindow(groupResponse.id));
    }

    public void setResult(List<GroupResponse> groupResponses) {
        this.groupResponses = groupResponses;
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return groupResponses.size();
    }

    public class MyGroupsHolder extends RecyclerView.ViewHolder {
        private final TextView groupNameTextView;
        private final TextView totalNumberOfJoinsTextView;
        private final ImageView thumbnailImageView;
        private final Chip categoryChip;
        private final FrameLayout groupCardFrameLayout;


        public MyGroupsHolder(@NonNull View itemView) {
            super(itemView);
            groupNameTextView = itemView.findViewById(R.id.group_item_title);
            thumbnailImageView = itemView.findViewById(R.id.group_item_smallThumbnail);
            categoryChip = itemView.findViewById(R.id.group_item_category_chip);
            totalNumberOfJoinsTextView = itemView.findViewById(R.id.group_total_number_of_joins);
            groupCardFrameLayout = itemView.findViewById(R.id.group_card_frame_layout);
        }
    }
}

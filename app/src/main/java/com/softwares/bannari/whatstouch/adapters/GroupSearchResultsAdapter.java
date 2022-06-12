package com.softwares.bannari.whatstouch.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.groups.models.GroupResponse;
import com.softwares.bannari.whatstouch.helpers.OpenGroupDetailListener;

import java.util.ArrayList;
import java.util.List;

public class GroupSearchResultsAdapter extends RecyclerView.Adapter<GroupSearchResultsAdapter.GroupSearchResultsHolder> {
    private Context context;
    private OpenGroupDetailListener openGroupDetailListener;

    public GroupSearchResultsAdapter(Context context, OpenGroupDetailListener openGroupDetailListener) {
        this.context = context;
        this.openGroupDetailListener = openGroupDetailListener;
    }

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

        holder.groupNameTextView.setText(groupResponse.name);
        Glide.with(holder.itemView)
                .load(groupResponse.imageKey)
                .into(holder.thumbnailImageView);
        holder.categoryChip.setText(groupResponse.categoryName);
        String totalConnections = groupResponse.totalNumberOfJoins + " " + context.getString(R.string.joins);
        holder.totalNumberOfJoinsTextView.setText(totalConnections);
        holder.groupItemConstraintLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openGroupDetailListener.openGroupDetail(groupResponse.id);
            }
        });
    }

    @Override
    public int getItemCount() {
        return groupResponses.size();
    }

    public void setResult(List<GroupResponse> groupResponses) {
        this.groupResponses = groupResponses;
        notifyDataSetChanged();
    }
    public void updateResult(List<GroupResponse> groupResponses) {
        this.groupResponses.addAll(groupResponses);
        notifyDataSetChanged();
    }

    public void clearResult() {
        this.groupResponses.clear();
        notifyDataSetChanged();
    }

    static class GroupSearchResultsHolder extends RecyclerView.ViewHolder {
        private final TextView groupNameTextView;
        private final TextView totalNumberOfJoinsTextView;
        private final ImageView thumbnailImageView;
        private final Chip categoryChip;
        private final ConstraintLayout groupItemConstraintLayout;

        public GroupSearchResultsHolder(@NonNull View itemView) {
            super(itemView);

            groupNameTextView = itemView.findViewById(R.id.group_item_title);
            thumbnailImageView = itemView.findViewById(R.id.group_item_smallThumbnail);
            categoryChip = itemView.findViewById(R.id.group_item_category_chip);
            totalNumberOfJoinsTextView = itemView.findViewById(R.id.group_total_number_of_joins);
            groupItemConstraintLayout = itemView.findViewById(R.id.group_item_constraint_layout);
        }
    }
}

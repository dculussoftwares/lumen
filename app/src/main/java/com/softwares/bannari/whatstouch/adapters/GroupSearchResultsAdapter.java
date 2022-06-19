package com.softwares.bannari.whatstouch.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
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

public class GroupSearchResultsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private Context context;
    private OpenGroupDetailListener openGroupDetailListener;
    private final int VIEW_TYPE_ITEM = 0;
    private final int VIEW_TYPE_LOADING = 1;
    private final ArrayList<Integer> loadingArray = new ArrayList<>();

    private static final int LOADING = 0;
    private static final int ITEM = 1;
    private boolean isLoadingAdded = false;


    public GroupSearchResultsAdapter(Context context, OpenGroupDetailListener openGroupDetailListener) {
        this.context = context;
        this.openGroupDetailListener = openGroupDetailListener;
    }

    private List<GroupResponse> groupResponses = new ArrayList<>();

//    @NonNull
//    @Override
//    public GroupSearchResultsHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
//
//    }

//    @Override
//    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
//        if (viewType == VIEW_TYPE_ITEM) {}
//        else {}
//    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
//        if (viewType == VIEW_TYPE_ITEM) {
//            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.group_item, parent, false);
//
//            return new GroupSearchResultsHolder(view);
//        } else {
//            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_loading, parent, false);
//            return new LoadingViewHolder(view);
//        }

        RecyclerView.ViewHolder viewHolder = null;
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());

        switch (viewType) {
            case ITEM:
                View viewItem = inflater.inflate(R.layout.group_item, parent, false);
                viewHolder = new GroupSearchResultsHolder(viewItem);
                break;
            case LOADING:
                View viewLoading = inflater.inflate(R.layout.item_loading, parent, false);
                viewHolder = new LoadingViewHolder(viewLoading);
                break;
        }
        return viewHolder;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holders, int position) {

        GroupResponse groupResponse = groupResponses.get(position);
        switch (getItemViewType(position)) {
            case ITEM:
                GroupSearchResultsHolder holder = (GroupSearchResultsHolder) holders;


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
                break;

            case LOADING:
                LoadingViewHolder loadingViewHolder = (LoadingViewHolder) holders;
                loadingViewHolder.progressBar.setVisibility(View.VISIBLE);
                break;
        }


    }

    @Override
    public int getItemViewType(int position) {
//        return groupResponses.get(position) == null ? VIEW_TYPE_LOADING : VIEW_TYPE_ITEM;
        return (position == groupResponses.size() - 1 && isLoadingAdded) ? LOADING : ITEM;
    }
    //    @Override
//    public void onBindViewHolder(@NonNull GroupSearchResultsHolder holder, int position) {
//        GroupResponse groupResponse = groupResponses.get(position);
//
//        holder.groupNameTextView.setText(groupResponse.name);
//        Glide.with(holder.itemView)
//                .load(groupResponse.imageKey)
//                .into(holder.thumbnailImageView);
//        holder.categoryChip.setText(groupResponse.categoryName);
//        String totalConnections = groupResponse.totalNumberOfJoins + " " + context.getString(R.string.joins);
//        holder.totalNumberOfJoinsTextView.setText(totalConnections);
//        holder.groupItemConstraintLayout.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View v) {
//                openGroupDetailListener.openGroupDetail(groupResponse.id);
//            }
//        });
//    }

    @Override
    public int getItemCount() {
        return groupResponses == null ? 0 : groupResponses.size();
//        return movieList == null ? 0 : movieList.size();
    }

    public void addLoadingFooter() {
        isLoadingAdded = true;
        add(new GroupResponse());
    }

    public void removeLoadingFooter() {
        isLoadingAdded = false;

        if (groupResponses.size() != 0) {
            int position = groupResponses.size() - 1;
            GroupResponse result = getItem(position);

            if (result != null) {
                groupResponses.remove(position);
                notifyItemRemoved(position);
            }
        }
    }

    public void addAll(List<GroupResponse> moveResults) {
        for (GroupResponse result : moveResults) {
            add(result);
        }
    }

    public GroupResponse getItem(int position) {
        return groupResponses.get(position);
    }

    public void add(GroupResponse group) {
        groupResponses.add(group);
        notifyItemInserted(groupResponses.size() - 1);
    }

    public void setResult(List<GroupResponse> groupResponses) {
        this.groupResponses = groupResponses;
        notifyDataSetChanged();
    }

    public void updateResult(List<GroupResponse> groupResponses) {
        this.groupResponses.addAll(groupResponses);
        notifyDataSetChanged();
    }

    public void setLoadingResult() {

        this.groupResponses.add(null);
        int loc = this.groupResponses.size() - 1;
        loadingArray.add(loc);
        notifyDataSetChanged();
    }

    public void clearLoadingResult() {
//        for (int index : loadingArray) {
//            this.groupResponses.remove(index);
////            int scrollPosition = this.groupResponses.size();
//            notifyItemRemoved(index);
//        }

        for (int i = 0; i < this.groupResponses.size(); i++) {
            if (this.groupResponses.get(i) == null) {
                this.groupResponses.remove(i);
                notifyItemRemoved(i);
            }
        }

//        for (GroupResponse gr : this.groupResponses) {
//            if (gr == null) {
//
//            }
//        }

//        if (this.groupResponses.size() > 0 && this.groupResponses.remove(this.groupResponses.size() - 1) == null) {
//            this.groupResponses.remove(this.groupResponses.size() - 1);
//        }

    }

    public void clearResult() {
        this.groupResponses.clear();
        notifyDataSetChanged();
    }
//    private class LoadingViewHolder extends RecyclerView.ViewHolder {
//
//        ProgressBar progressBar;
//
//        public LoadingViewHolder(@NonNull View itemView) {
//            super(itemView);
//            progressBar = itemView.findViewById(R.id.progressBar);
//        }
//    }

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

    private class LoadingViewHolder extends RecyclerView.ViewHolder {

        ProgressBar progressBar;

        public LoadingViewHolder(@NonNull View itemView) {
            super(itemView);
            progressBar = itemView.findViewById(R.id.progressBar);
        }
    }
}

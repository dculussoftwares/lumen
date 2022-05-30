package com.softwares.bannari.whatstouch.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.groups.models.CategoriesResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CategoriesAdapter extends RecyclerView.Adapter<CategoriesAdapter.CategoriesViewHolder> {
    private List<CategoriesResponse> categoriesResponses = new ArrayList<>();
    private Context context;

    public CategoriesAdapter(Context context) {
        this.context = context;
    }

    @NonNull
    @Override
    public CategoriesViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.category_cardview, parent, false);

        return new CategoriesViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoriesViewHolder holder, int position) {
        CategoriesResponse groupResponse = categoriesResponses.get(position);

        holder.categoryName.setText(groupResponse.name);
        Glide.with(holder.itemView)
                .load(groupResponse.imageId)
                .into(holder.categoryImageView);

        String totalConnections = groupResponse.groupsCount + " " + (context.getString(R.string.groups).toLowerCase(Locale.ROOT));
        holder.groupsCount.setText(totalConnections);
    }

    public void setResult(List<CategoriesResponse> categoriesResponses) {
        this.categoriesResponses = categoriesResponses;
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return categoriesResponses.size();
    }

    public class CategoriesViewHolder extends RecyclerView.ViewHolder {
        private final TextView categoryName;
        private final TextView groupsCount;
        private final ImageView categoryImageView;

        public CategoriesViewHolder(@NonNull View itemView) {
            super(itemView);
            categoryName = itemView.findViewById(R.id.category_name);
            categoryImageView = itemView.findViewById(R.id.category_image);
            groupsCount = itemView.findViewById(R.id.category_group_count);
        }
    }
}

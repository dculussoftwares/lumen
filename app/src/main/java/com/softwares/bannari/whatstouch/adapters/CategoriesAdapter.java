package com.softwares.bannari.whatstouch.adapters;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.groups.models.CategoriesResponse;
import com.softwares.bannari.whatstouch.helpers.OpenGroupsByCategoryIdListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CategoriesAdapter extends RecyclerView.Adapter<CategoriesAdapter.CategoriesViewHolder> {
    private List<CategoriesResponse> categoriesResponses = new ArrayList<>();
    private final Activity activity;
    private OpenGroupsByCategoryIdListener openGroupsByCategoryIdListener;
    private Context context;

    public CategoriesAdapter(Context context, Activity activity, OpenGroupsByCategoryIdListener openGroupsByCategoryIdListener) {
        this.context = context;
        this.activity = activity;
        this.openGroupsByCategoryIdListener = openGroupsByCategoryIdListener;
    }

    @NonNull
    @Override
    public CategoriesViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.category_card_view, parent, false);

        return new CategoriesViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoriesViewHolder holder, int position) {
        CategoriesResponse categoriesResponse = categoriesResponses.get(position);

        holder.categoryName.setText(categoriesResponse.name);
        Glide.with(holder.itemView)
                .load(categoriesResponse.imageId)
                .into(holder.categoryImageView);

        String totalConnections = categoriesResponse.groupsCount + " " + (context.getString(R.string.groups).toLowerCase(Locale.ROOT));
        holder.groupsCount.setText(totalConnections);

        holder.categoryCardView.setOnClickListener(v -> {
            Log.i("CAT", categoriesResponse.id);
            openGroupsByCategoryIdListener.openGroupsByCategoryId(
                    categoriesResponse.id, categoriesResponse.name,
                    categoriesResponse.groupsCount, categoriesResponse.imageId);
        });
    }

//    private void openGroups() {
//
//        GroupsFragment groupsFragment = new GroupsFragment();
//
//        final FragmentManager fragmentManager = activity.getFragmentManager();
//        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();
//        fragmentTransaction.replace(R.id.group_frame_container, groupsFragment)
//                .commit();
//
//    }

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
        private final CardView categoryCardView;

        public CategoriesViewHolder(@NonNull View itemView) {
            super(itemView);
            categoryName = itemView.findViewById(R.id.category_name);
            categoryImageView = itemView.findViewById(R.id.category_image);
            groupsCount = itemView.findViewById(R.id.category_group_count);
            categoryCardView = itemView.findViewById(R.id.category_card_view);
        }
    }
}

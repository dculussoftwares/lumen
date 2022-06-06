package com.softwares.bannari.whatstouch.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.softwares.bannari.whatstouch.R;

import java.util.ArrayList;
import java.util.List;

public class TagsAutoCompleteAdapter2 extends ArrayAdapter<String> {
    private Context context;
    private List<String> tagsList;

    public TagsAutoCompleteAdapter2(@NonNull Context context, List<String> tagsList) {
        super(context, R.layout.place_row_layout, tagsList);
        this.context = context;
        this.tagsList = tagsList;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
//        return super.getView(position, convertView, parent);
        View view = LayoutInflater.from(context).inflate(R.layout.place_row_layout, null);
        if (tagsList != null && tagsList.size() > 0) {
            String prediction = tagsList.get(position);
            TextView textViewName = view.findViewById(R.id.textViewName);
            textViewName.setText(prediction);
        }
        return view;
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return new AutoCompleteTagsFilter(context, this);
    }

    private class AutoCompleteTagsFilter extends Filter {

        private Context context;
        private TagsAutoCompleteAdapter2 tagsAutoCompleteAdapter;

        private AutoCompleteTagsFilter(Context context, TagsAutoCompleteAdapter2 tagsAutoCompleteAdapter) {
            this.context = context;
            this.tagsAutoCompleteAdapter = tagsAutoCompleteAdapter;
        }

        @Override
        protected FilterResults performFiltering(CharSequence charSequence) {
            try {
//                tagsAutoCompleteAdapter.tagsList.clear();
                FilterResults filterResults = new FilterResults();

                if (charSequence == null || charSequence.length() == 0) {
                    filterResults.values = new ArrayList<String>();
                    filterResults.count = 0;
                } else {

                    filterResults.values = tagsList;
                    filterResults.count = tagsList.size();
//                    List<String> tagNames = new ArrayList<>();
//                    APIInterface apiInterface;
//                    apiInterface = APIClient.getApiClient().create(APIInterface.class);
//                    Call<TagSearchResponse> call = apiInterface.getTagsBySearch(charSequence.toString());
//                    call.enqueue(new Callback<TagSearchResponse>() {
//                        @Override
//                        public void onResponse(Call<TagSearchResponse> call, Response<TagSearchResponse> response) {
//                            ArrayList<String> tags = response.body().tags;
//                            tagNames.addAll(tags);
//                            filterResults.values = tagNames;
//                            filterResults.count = response.body().total;
//                        }
//
//                        @Override
//                        public void onFailure(Call<TagSearchResponse> call, Throwable t) {
//
//                        }
//                    });


                }
                return filterResults;
            } catch (Exception e) {
                return null;
            }
        }

        @Override
        protected void publishResults(CharSequence constraint, FilterResults results) {
            clear();
            if (results.values != null) {
                addAll((List<String>) results.values);
            }
            notifyDataSetChanged();
        }

        @Override
        public CharSequence convertResultToString(Object resultValue) {
            String rs = (String) resultValue;
            return rs;
        }
    }
}

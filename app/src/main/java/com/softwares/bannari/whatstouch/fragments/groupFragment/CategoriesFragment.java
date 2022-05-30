package com.softwares.bannari.whatstouch.fragments.groupFragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.adapters.CategoriesAdapter;
import com.softwares.bannari.whatstouch.groups.models.GetAllCategoriesResponse;
import com.softwares.bannari.whatstouch.viewmodels.CategoriesViewModel;

public class CategoriesFragment extends Fragment {

    private CategoriesAdapter categoriesAdapter;
    private CategoriesViewModel categoriesViewModel;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        categoriesAdapter = new CategoriesAdapter(getContext());
        categoriesViewModel = ViewModelProviders.of(this).get(CategoriesViewModel.class);
        categoriesViewModel.init();
        categoriesViewModel.getAllCategoriesResponseLiveData().observe(this, new Observer<GetAllCategoriesResponse>() {
            @Override
            public void onChanged(GetAllCategoriesResponse getAllCategoriesResponse) {
                if (getAllCategoriesResponse != null) {
                    categoriesAdapter.setResult(getAllCategoriesResponse.categories);
                }
            }
        });

    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        View view = inflater.inflate(R.layout.fragment_categories, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.categories_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(categoriesAdapter);
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        categoriesViewModel.getAllCategories();
    }
}

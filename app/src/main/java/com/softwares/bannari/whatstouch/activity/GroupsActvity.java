package com.softwares.bannari.whatstouch.activity;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.fragments.groupFragment.AccountFragment;
import com.softwares.bannari.whatstouch.fragments.groupFragment.CategoriesFragment;
import com.softwares.bannari.whatstouch.fragments.groupFragment.GroupsFragment;

public class GroupsActvity extends AppCompatActivity {

    BottomNavigationView homeBottomNavigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_groups_actvity);

        loadFragment(new GroupsFragment());

        homeBottomNavigationView = findViewById(R.id.group_navigation);
        homeBottomNavigationView.setItemIconTintList(null);
        homeBottomNavigationView.setOnItemSelectedListener(item -> {
            Fragment fragment;
            int itemId = item.getItemId();
            if (itemId == R.id.groups_bn) {
                fragment = new GroupsFragment();
            } else if (itemId == R.id.categories) {
                fragment = new CategoriesFragment();
            } else if (itemId == R.id.account) {
                fragment = new AccountFragment();
            } else {
                return false;
            }
            loadFragment(fragment);
            return true;
        });
    }

    private void loadFragment(Fragment fragment) {

        if (fragment != null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.group_frame_container, fragment)
                    .commit();
        }
    }
}
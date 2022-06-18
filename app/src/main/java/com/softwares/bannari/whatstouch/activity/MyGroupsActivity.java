package com.softwares.bannari.whatstouch.activity;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.fragments.groupFragment.CreateNewGroupsFragment;
import com.softwares.bannari.whatstouch.fragments.groupFragment.MyGroupsFragment;

public class MyGroupsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_groups);
        Fragment myGroupsFragment = new MyGroupsFragment();
        Fragment createNewGroupsFragment = new CreateNewGroupsFragment();
        String option = getIntent().getStringExtra("option");
        switch (option) {
            case "MyGroup": {
                loadFragment(myGroupsFragment);
                break;
            }
            case "CreateGroup": {
                loadFragment(createNewGroupsFragment);
                break;
            }
            default:
                loadFragment(myGroupsFragment);
        }
    }

    private void loadFragment(Fragment fragment) {

        if (fragment != null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.my_group_frame_container, fragment)
                    .commit();
        }
    }

}

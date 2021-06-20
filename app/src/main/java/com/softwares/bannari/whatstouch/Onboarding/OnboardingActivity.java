package com.softwares.bannari.whatstouch.Onboarding;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.viewpager.widget.ViewPager;

import com.akexorcist.localizationactivity.ui.LocalizationActivity;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.Utils.Util;


public class OnboardingActivity extends LocalizationActivity {

    private ViewPager viewPager;
    private OnboardingAdapter onboardingAdapter;
    private FirebaseAnalytics mFirebaseAnalytics;
    private ViewPagerAdapter viewPagerAdapter;
    private ViewPager viewPagers;
    private TabLayout tabLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        makeStatusbarTransparent();

//        viewPager = findViewById(R.id.onboarding_view_pager);
        viewPagers = findViewById(R.id.onboarding_view_pager);

        viewPagerAdapter = new ViewPagerAdapter(getSupportFragmentManager());

        // add the fragments
        viewPagerAdapter.add(new Page1(), "Page 1");
        viewPagerAdapter.add(new Page2(), "Page 2");
        viewPagerAdapter.add(new Page3(), "Page 3");

        //Set the adapter
        viewPagers.setAdapter(viewPagerAdapter);


        mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);

    }


//
    public void lauchMainScreen(View view) {
        finish();

        Util.saveSharedSetting(OnboardingActivity.this, MainActivity.PREF_USER_FIRST_TIME, "false");

    }

    //
    private void makeStatusbarTransparent() {

        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.TRANSPARENT);
        }
    }

    public void changeLanguage(View view) {
        String lang = "ta";
        setLanguage(lang);
        Bundle langBundles = new Bundle();
        langBundles.putString("value", lang);
        mFirebaseAnalytics.logEvent(lang, langBundles);
    }

    public void changeLanguageToEnglish(View view) {
        String lang = "en";
        setLanguage(lang);
        Bundle langBundles = new Bundle();
        langBundles.putString("value", lang);
        mFirebaseAnalytics.logEvent(lang, langBundles);
    }

    public void changeLanguageToTamil(View view) {
        String lang = "ta";
        setLanguage(lang);
        Bundle langBundles = new Bundle();
        langBundles.putString("value", lang);
        mFirebaseAnalytics.logEvent(lang, langBundles);
    }
}

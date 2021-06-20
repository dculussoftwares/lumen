package com.softwares.bannari.whatstouch.Onboarding;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.viewpager.widget.ViewPager;

import com.akexorcist.localizationactivity.ui.LocalizationActivity;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.Utils.Util;


public class OnboardingActivity extends LocalizationActivity {

    private ViewPager viewPager;
    private OnboardingAdapter onboardingAdapter;
    private FirebaseAnalytics mFirebaseAnalytics;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        makeStatusbarTransparent();

        viewPager = findViewById(R.id.onboarding_view_pager);

        onboardingAdapter = new OnboardingAdapter(this);
        viewPager.setAdapter(onboardingAdapter);
//        viewPager.setPageTransformer(false, new OnboardingPageTransformer());
        mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);

    }


    // Listener for next button press
    public void nextPage(View view) {
        if (view.getId() == R.id.button2) {
            if (viewPager.getCurrentItem() < onboardingAdapter.getCount() - 1) {
                viewPager.setCurrentItem(viewPager.getCurrentItem() + 1, true);
            }
        }

    }

    public void lauchMainScreen(View view) {
        finish();
        if (view.getId() == R.id.finishOnBoarding) {
//            Util.saveSharedSetting(OnboardingActivity.this, MainActivity.PREF_USER_FIRST_TIME, "false");
        }
    }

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

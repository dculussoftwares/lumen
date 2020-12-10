package com.softwares.bannari.whatstouch;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.nabinbhandari.android.permissions.PermissionHandler;
import com.nabinbhandari.android.permissions.Permissions;
import com.softwares.bannari.whatstouch.fragments.HomeScreenFragment;
import com.softwares.bannari.whatstouch.fragments.SavedStatusFragment;
import com.softwares.bannari.whatstouch.fragments.SettingsFragment;
import com.softwares.bannari.whatstouch.fragments.TodayStatusFragment;
import com.softwares.bannari.whatstouch.fragments.VideoSlicerFragment;
import com.softwares.bannari.whatstouch.helpers.ActionDialog;
import com.softwares.bannari.whatstouch.helpers.BottomNavigationBehavior;
import com.softwares.bannari.whatstouch.helpers.DialogClickListener;
import com.softwares.bannari.whatstouch.models.Constants;
import com.suddenh4x.ratingdialog.AppRating;
import com.suddenh4x.ratingdialog.buttons.ConfirmButtonClickListener;
import com.suddenh4x.ratingdialog.preferences.MailSettings;
import com.suddenh4x.ratingdialog.preferences.RatingThreshold;

import java.util.ArrayList;

import bot.box.appusage.handler.Monitor;

public class MainActivity extends AppCompatActivity {
    BottomNavigationView navigation;
    private static final String TAG = "MainActivity";
    private FirebaseAnalytics mFirebaseAnalytics;
    Bundle buttonBundles;
    @SuppressLint("NonConstantResourceId")


    @Override
    protected void onCreate(Bundle savedInstanceState) {

        setStatusBar(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        buttonBundles = new Bundle();
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, Constants.MAIN_ACTIVITY_SCREEN_NAME);
        bundle.putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivityClass");
        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);

        Bundle bundles = new Bundle();
        bundles.putString(FirebaseAnalytics.Param.ITEM_ID,"h");
        bundles.putString(FirebaseAnalytics.Param.ITEM_NAME, "name");
        bundles.putString(FirebaseAnalytics.Param.CONTENT_TYPE, "image");
        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SELECT_CONTENT, bundle);
        loadFragment(new HomeScreenFragment());
        requestAllPermission();
        navigation = findViewById(R.id.navigation);
        navigation.setItemIconTintList(null);
        navigation.setOnNavigationItemSelectedListener(item -> {
            Fragment fragment;
            String buttonName="None";
            switch (item.getItemId()) {
                case R.id.home:
                    fragment = new HomeScreenFragment();
                    loadFragment(fragment);
                    buttonName="Home_Fragment_Button";
                    buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(item.getItemId()));
                    break;

                case R.id.status:

                    fragment = new TodayStatusFragment();
                    loadFragment(fragment);
                    buttonName="Status_Fragment_Button";
                    buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(item.getItemId()));
                    break;

                case R.id.saved:

                    fragment = new SavedStatusFragment();
                    loadFragment(fragment);
                    buttonName="Saved_Fragment_Button";
                    buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(item.getItemId()));
                    break;

                case R.id.vedio:

                    fragment = new VideoSlicerFragment();
                    loadFragment(fragment);
                    buttonName="Video_Fragment_Button";
                    buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(item.getItemId()));
                    break;


                case R.id.settings:
                    fragment = new SettingsFragment();
                    loadFragment(fragment);
                    buttonName="Settings_Fragment_Button";
                    buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(item.getItemId()));
                    break;

                default:
                    return false;
            }
            mFirebaseAnalytics.logEvent(buttonName, buttonBundles);
            return true;
        });

        SharedPreferences sharedPref =
                PreferenceManager.getDefaultSharedPreferences(this);
        boolean hideNavigationMenu = sharedPref.getBoolean
                (getResources().getString(R.string.hide_navigation_menu_key), false);
//        Toast.makeText(this, switchPref.toString(), Toast.LENGTH_SHORT).show();
        if (hideNavigationMenu) {
            CoordinatorLayout.LayoutParams layoutParams = (CoordinatorLayout.LayoutParams) navigation.getLayoutParams();
            layoutParams.setBehavior(new BottomNavigationBehavior());
        }

        AppRating.Builder appRattingBuilder = new AppRating.Builder(this);
        appRattingBuilder.setMinimumLaunchTimes(Constants.REVIEW_MINIMUM_LAUNCH_TIMES)
                .setMinimumDays(Constants.REVIEW_MINIMUM_DAYS)
                .setMinimumLaunchTimesToShowAgain(Constants.REVIEW_MINIMUM_LAUNCH_TIMES_TO_SHOW_AGAIN)
                .setMinimumDaysToShowAgain(Constants.REVIEW_MINIMUM_DAYS_TO_SHOW_AGAIN)
                .setRatingThreshold(RatingThreshold.FOUR)
//                .useGoogleInAppReview()
                .setConfirmButtonClickListener(new ConfirmButtonClickListener() {
                    @Override
                    public void onClick(float v) {
                        Log.i("siv",v+"--");
                        buttonBundles.putString(Constants.ANALYTICS_APP_RATING_DIALOG, String.valueOf(v));
                        mFirebaseAnalytics.logEvent(Constants.ANALYTICS_APP_RATING_DIALOG, buttonBundles);
                        buttonBundles.putString(Constants.ANALYTICS_APP_RATING_DIALOG+v, String.valueOf(v));
                        mFirebaseAnalytics.logEvent(Constants.ANALYTICS_APP_RATING_DIALOG+v, buttonBundles);
                        bundle.putString(FirebaseAnalytics.Param.CURRENCY, String.valueOf(v));
                        buttonBundles = new Bundle();
                        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.BEGIN_CHECKOUT, bundle);

                        //SEND THIS TO GOOGLE ANALYTICS
                    }
                })
                .setMailSettingsForFeedbackDialog(new MailSettings(Constants.REVIEW_FEEDBACK_EMAIL_ADDRESS, Constants.REVIEW_FEEDBACK_EMAIL_SUBJECT, Constants.REVIEW_FEEDBACK_EMAIL_TEXT, Constants.REVIEW_FEEDBACK_EMAIL_ERROR))
                .showIfMeetsConditions();
    }

    public void setStatusBar(Activity activity) {
        Window window = activity.getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(activity.getResources().getColor(R.color.my_statusbar_color));
    }

    private void loadFragment(Fragment fragment) {

        if (fragment != null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.main_frame_container, fragment)
                    .commit();
        }
    }


    public void requestAllPermission() {
        String[] permissions = {Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.READ_PHONE_STATE};


        String rationale = "Please provide all permission so that you can ...";
        Permissions.Options options = new Permissions.Options()
                .setRationaleDialogTitle(getResources().getString(R.string.permission_title))
                .setRationaleDialogMessage(getResources().getString(R.string.permission_request_msg))
                .setRationalePositiveBtn(getResources().getString(R.string.grant_permission))
                .setRationaleNegativeBtn(getResources().getString(R.string.exit_app))

                .setSettingsDialogTitle(getResources().getString(R.string.permission_title))
                .setDialogPositiveBtn(getResources().getString(R.string.permission_request_goto_settings_msg))
                .setDialogNegativeBtn(getResources().getString(R.string.exit_app))
                .setSettingsDialogMessage(getResources().getString(R.string.permission_request_msg));

        Permissions.check(this, permissions, rationale, options, new PermissionHandler() {
            @Override
            public void onGranted() {
                Toast.makeText(MainActivity.this, "Permission granted.", Toast.LENGTH_SHORT).show();
                if (!Monitor.hasUsagePermission()) {
                    ActionDialog actionDialog = new ActionDialog(getResources().getString(R.string.usage_access_title), getResources().getString(R.string.usage_access_subject)
                            , getResources().getString(R.string.usage_access_positive), getResources().getString(R.string.usage_access_negative), MainActivity.this,

                            new DialogClickListener() {
                                @Override
                                public void positiveClick(ActionDialog actionDialog) {
                                    Monitor.requestUsagePermission();
                                    actionDialog.dismiss();
                                }

                                @Override
                                public void negativeClick(ActionDialog actionDialog) {
                                    actionDialog.dismiss();
                                }
                            });
                    actionDialog.showDialog();
                } else {
                    Toast.makeText(MainActivity.this, "Usage granted.", Toast.LENGTH_SHORT).show();

                }
            }

            @Override
            public void onDenied(Context context, ArrayList<String> deniedPermissions) {
                Toast.makeText(MainActivity.this, "Permission denied.", Toast.LENGTH_SHORT).show();
                requestAllPermission();
            }


            @Override
            public void onJustBlocked(Context context, ArrayList<String> justBlockedList, ArrayList<String> deniedPermissions) {
                super.onJustBlocked(context, justBlockedList, deniedPermissions);
                requestAllPermission();
            }
        });

    }


}
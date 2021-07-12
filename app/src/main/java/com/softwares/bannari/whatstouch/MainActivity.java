package com.softwares.bannari.whatstouch;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.Nullable;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.fragment.app.Fragment;

import com.akexorcist.localizationactivity.ui.LocalizationActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.nabinbhandari.android.permissions.PermissionHandler;
import com.nabinbhandari.android.permissions.Permissions;
import com.softwares.bannari.whatstouch.Onboarding.OnboardingActivity;
import com.softwares.bannari.whatstouch.Utils.Util;
import com.softwares.bannari.whatstouch.fragments.HomeScreenFragment;
import com.softwares.bannari.whatstouch.fragments.SavedStatusFragment;
import com.softwares.bannari.whatstouch.fragments.SettingsFragment;
import com.softwares.bannari.whatstouch.fragments.TodayStatusFragment;
import com.softwares.bannari.whatstouch.fragments.VideoSlicerFragment;
import com.softwares.bannari.whatstouch.helpers.ActionDialog;
import com.softwares.bannari.whatstouch.helpers.BottomNavigationBehavior;
import com.softwares.bannari.whatstouch.helpers.DialogClickListener;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.tasks.DailyNotifiedBroadcast;
import com.suddenh4x.ratingdialog.AppRating;
import com.suddenh4x.ratingdialog.buttons.ConfirmButtonClickListener;
import com.suddenh4x.ratingdialog.preferences.MailSettings;
import com.suddenh4x.ratingdialog.preferences.RatingThreshold;

import java.util.ArrayList;
import java.util.Calendar;

import bot.box.appusage.handler.Monitor;
import eu.dkaratzas.android.inapp.update.InAppUpdateManager;
import eu.dkaratzas.android.inapp.update.InAppUpdateStatus;

/*OMM NAMA SHIVAYA,PARAVATHY,BANNARI AMMAN,AMMAN,OMM MURUGA,VINAYAGA,BHARAMA,VISHNU,KRISHANA,DURGAI,MUTHU MUNIYAPA,ANANAITHU KADAVULGALUM THUNAI*/

public class MainActivity extends LocalizationActivity implements InAppUpdateManager.InAppUpdateHandler {
    BottomNavigationView navigation;
    private static final int REQ_CODE_VERSION_UPDATE = 530;
    private FirebaseAnalytics mFirebaseAnalytics;
    Bundle buttonBundles;
    SharedPreferences sharedPref;
    boolean isUserFirstTime;
    boolean requestPermission = true;
    public static final String PREF_USER_FIRST_TIME = "user_first_time";

    @SuppressLint("NonConstantResourceId")


    @Override
    protected void onCreate(Bundle savedInstanceState) {

        setStatusBar(this);
        super.onCreate(savedInstanceState);

       // isUserFirstTime = Boolean.valueOf(Util.readSharedSetting(MainActivity.this, PREF_USER_FIRST_TIME, "true"));
//        Intent introIntent = new Intent(MainActivity.this, OnboardingActivity.class);
//        introIntent.putExtra(PREF_USER_FIRST_TIME, isUserFirstTime);

//        if (isUserFirstTime)
//            startActivity(introIntent);
//        else {
//
//        }
        requestAllPermission();

        setContentView(R.layout.activity_main);

        createNotificationChannnel();
        InAppUpdateManager inAppUpdateManager = InAppUpdateManager.Builder(this, REQ_CODE_VERSION_UPDATE)
                .resumeUpdates(true) // Resume the update, if the update was stalled. Default is true
                .mode(eu.dkaratzas.android.inapp.update.Constants.UpdateMode.FLEXIBLE)
                .snackBarMessage(getString(R.string.in_app_update_msg))
                .snackBarAction(getString(R.string.in_app_update_restart))
                .handler(this);

        inAppUpdateManager.checkForAppUpdate();

        mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        buttonBundles = new Bundle();

        loadFragment(new HomeScreenFragment());

        navigation = findViewById(R.id.navigation);
        navigation.setItemIconTintList(null);
        navigation.setOnNavigationItemSelectedListener(item -> {
            Fragment fragment;
            String buttonName;
            switch (item.getItemId()) {
                case R.id.home:
                    fragment = new HomeScreenFragment();
                    loadFragment(fragment);
                    buttonName = "Home_Fragment_Button";
                    buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(item.getItemId()));
                    break;

                case R.id.status:

                    fragment = new TodayStatusFragment();
                    loadFragment(fragment);
                    buttonName = "Status_Fragment_Button";
                    buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(item.getItemId()));
                    break;

                case R.id.saved:

                    fragment = new SavedStatusFragment();
                    loadFragment(fragment);
                    buttonName = "Saved_Fragment_Button";
                    buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(item.getItemId()));
                    break;

                case R.id.vedio:

                    fragment = new VideoSlicerFragment();
                    loadFragment(fragment);
                    buttonName = "Video_Fragment_Button";
                    buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(item.getItemId()));
                    break;


                case R.id.settings:
                    fragment = new SettingsFragment();
                    loadFragment(fragment);
                    buttonName = "Settings_Fragment_Button";
                    buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(item.getItemId()));
                    break;

                default:
                    return false;
            }
            mFirebaseAnalytics.logEvent(buttonName, buttonBundles);
            return true;
        });

        sharedPref =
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
                .setConfirmButtonClickListener((ConfirmButtonClickListener) v -> {

                    buttonBundles = new Bundle();
                    buttonBundles.putString("value", String.valueOf(v));
                    mFirebaseAnalytics.logEvent("in_app_ratings", buttonBundles);

                    //SEND THIS TO GOOGLE ANALYTICS
                })
                .setMailSettingsForFeedbackDialog(new MailSettings(Constants.REVIEW_FEEDBACK_EMAIL_ADDRESS, Constants.REVIEW_FEEDBACK_EMAIL_SUBJECT, Constants.REVIEW_FEEDBACK_EMAIL_TEXT, Constants.REVIEW_FEEDBACK_EMAIL_ERROR))
                .showIfMeetsConditions();

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 19);
        calendar.set(Calendar.MINUTE, 15);
        calendar.set(Calendar.SECOND, 10);

        Intent dailyNotifyRemainder = new Intent(MainActivity.this, DailyNotifiedBroadcast.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(MainActivity.this, 0, dailyNotifyRemainder, 0);
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
//        alarmManager.set(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + (10000), pendingIntent);//TESTING

        sharedPref =
                PreferenceManager.getDefaultSharedPreferences(this);
        boolean dailyNotification = sharedPref.getBoolean
                (getResources().getString(R.string.daily_notification_key), false);
        if (!dailyNotification) {
            alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pendingIntent);
        } else {
            alarmManager.cancel(pendingIntent);
        }

    }

    public void setStatusBar(Activity activity) {
        Window window = activity.getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(activity.getResources().getColor(R.color.my_statusbar_color));
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        if (isUserFirstTime && requestPermission) {
            requestAllPermission();
            requestPermission = false;

        }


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
//        String[] permissions = new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.READ_PHONE_STATE};

        ArrayList<String> permissionList = new ArrayList<String>();

        permissionList.add(Manifest.permission.READ_PHONE_STATE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                ActionDialog actionDialog = new ActionDialog(getResources().getString(R.string.external_file_access_title), getResources().getString(R.string.external_file_access_subject)
                        , getResources().getString(R.string.external_file_access_positive), getResources().getString(R.string.external_file_access_negative), R.drawable.all_file_access, MainActivity.this,

                        new DialogClickListener() {
                            @Override
                            public void positiveClick(ActionDialog actionDialog) {
                                try {
                                    Uri uri = Uri.parse("package:" + BuildConfig.APPLICATION_ID);
                                    Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, uri);
                                    startActivity(intent);
                                } catch (Exception ex) {
                                    Intent intent = new Intent();
                                    intent.setAction(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                                    startActivity(intent);
                                }
                                actionDialog.dismiss();
                                requestNativePermissions(permissionList);
                            }

                            @Override
                            public void negativeClick(ActionDialog actionDialog) {
                                actionDialog.dismiss();
                                requestNativePermissions(permissionList);
                            }
                        });
                actionDialog.showDialog();
            } else {
                requestNativePermissions(permissionList);
            }


        } else {
            permissionList.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            permissionList.add(Manifest.permission.READ_EXTERNAL_STORAGE);
            requestNativePermissions(permissionList);
        }

    }

    private void requestNativePermissions(ArrayList<String> permissionList) {
        String rationale = getString(R.string.rational_usage_access_tittle);
        Permissions.Options options = new Permissions.Options()
                .setRationaleDialogTitle(getResources().getString(R.string.permission_title))
                .setRationaleDialogMessage(getResources().getString(R.string.permission_request_msg))
                .setRationalePositiveBtn(getResources().getString(R.string.grant_permission))
                .setRationaleNegativeBtn(getResources().getString(R.string.exit_app))

                .setSettingsDialogTitle(getResources().getString(R.string.permission_title))
                .setDialogPositiveBtn(getResources().getString(R.string.permission_request_goto_settings_msg))
                .setDialogNegativeBtn(getResources().getString(R.string.exit_app))
                .setSettingsDialogMessage(getResources().getString(R.string.permission_request_msg));

        Permissions.check(this, permissionList.toArray(new String[permissionList.size()]), rationale, options, new PermissionHandler() {
            @Override
            public void onGranted() {
                if (!Monitor.hasUsagePermission()) {
                    ActionDialog actionDialog = new ActionDialog(getResources().getString(R.string.usage_access_title), getResources().getString(R.string.usage_access_subject)
                            , getResources().getString(R.string.usage_access_positive), getResources().getString(R.string.usage_access_negative), R.drawable.usageaccesshelper, MainActivity.this,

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
                }
            }

            @Override
            public void onDenied(Context context, ArrayList<String> deniedPermissions) {
                requestAllPermission();
            }


            @Override
            public void onJustBlocked(Context context, ArrayList<String> justBlockedList, ArrayList<String> deniedPermissions) {
                super.onJustBlocked(context, justBlockedList, deniedPermissions);
                requestAllPermission();
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        if (requestCode == REQ_CODE_VERSION_UPDATE) {
            if (resultCode != RESULT_OK) {
                // If the update is cancelled or fails,
                // you can request to start the update again.
            }
        }

        super.onActivityResult(requestCode, resultCode, data);

    }

    @Override
    public void onInAppUpdateError(int code, Throwable error) {
        /*
         * Called when some error occurred. See Constants class for more details
         */
    }

    @Override
    public void onInAppUpdateStatus(InAppUpdateStatus status) {
        /*
         * Called when the update status change occurred. See Constants class for more details
         */
    }

    private void createNotificationChannnel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "WhatsTouchChannel";
            String description = "WhatsTouch Notifi Channel";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel("dailyNotify", name, importance);
            channel.setDescription(description);
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    public void changeLang(String lang) {
        setLanguage(lang);
        Bundle langBundles = new Bundle();
        langBundles.putString("value", lang);
        mFirebaseAnalytics.logEvent(lang, langBundles);
    }
}
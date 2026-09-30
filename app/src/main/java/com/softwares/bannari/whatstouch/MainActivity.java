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
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.Window;
import android.view.WindowManager;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.fragment.app.Fragment;

import com.akexorcist.localizationactivity.ui.LocalizationActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.appupdate.AppUpdateOptions;
import com.google.android.play.core.install.InstallStateUpdatedListener;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;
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
import com.softwares.bannari.whatstouch.tasks.DailyNotifiedBroadcast;
import com.softwares.bannari.whatstouch.utils.UsageMonitor;
import com.suddenh4x.ratingdialog.AppRating;
import com.suddenh4x.ratingdialog.buttons.ConfirmButtonClickListener;
import com.suddenh4x.ratingdialog.preferences.MailSettings;
import com.suddenh4x.ratingdialog.preferences.RatingThreshold;

import java.util.ArrayList;
import java.util.Calendar;

/*OMM NAMA SHIVAYA,PARAVATHY,BANNARI AMMAN,AMMAN,OMM MURUGA,VINAYAGA,BHARAMA,VISHNU,KRISHANA,DURGAI,MUTHU MUNIYAPA,ANANAITHU KADAVULGALUM THUNAI*/

public class MainActivity extends LocalizationActivity {
    BottomNavigationView homeBottomNavigationView;
    private static final int REQ_CODE_VERSION_UPDATE = 530;
    private static final int REQUEST_ACTION_OPEN_DOCUMENT_TREE = 534;
    private FirebaseAnalytics mFirebaseAnalytics;
    private AppUpdateManager appUpdateManager;
    private final InstallStateUpdatedListener installStateUpdatedListener = state -> {
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            showUpdateReadySnackbar();
        }
    };
    private final ActivityResultLauncher<IntentSenderRequest> appUpdateLauncher =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), result -> {
            });
    Bundle buttonBundles;
    SharedPreferences sharedPref;
    boolean isUserFirstTime;
    boolean requestPermission = true;
    public static final String TAG = "OMM";

    @SuppressLint("NonConstantResourceId")


    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setStatusBar(this);

        requestAllPermission();

        setContentView(R.layout.activity_main);

        createNotificationChannnel();
        checkForAppUpdate();

        mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        buttonBundles = new Bundle();

        loadFragment(new HomeScreenFragment());

        homeBottomNavigationView = findViewById(R.id.home_navigation);
        homeBottomNavigationView.setItemIconTintList(null);
        homeBottomNavigationView.setOnItemSelectedListener(item -> {
            Fragment fragment;
            String buttonName;
            int itemId = item.getItemId();
            if (itemId == R.id.home) {
                fragment = new HomeScreenFragment();
                buttonName = "Home_Fragment_Button";
            } else if (itemId == R.id.status) {
                fragment = new TodayStatusFragment();
                buttonName = "Status_Fragment_Button";
            } else if (itemId == R.id.saved) {
                fragment = new SavedStatusFragment();
                buttonName = "Saved_Fragment_Button";
            } else if (itemId == R.id.vedio) {
                fragment = new VideoSlicerFragment();
                buttonName = "Video_Fragment_Button";
            } else if (itemId == R.id.settings) {
                fragment = new SettingsFragment();
                buttonName = "Settings_Fragment_Button";
            } else {
                return false;
            }
            loadFragment(fragment);
            buttonBundles.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(itemId));
            mFirebaseAnalytics.logEvent(buttonName, buttonBundles);
            return true;
        });


        sharedPref =
                PreferenceManager.getDefaultSharedPreferences(this);
        boolean hideNavigationMenu = sharedPref.getBoolean
                (getResources().getString(R.string.hide_navigation_menu_key), false);
        if (hideNavigationMenu) {
            CoordinatorLayout.LayoutParams layoutParams = (CoordinatorLayout.LayoutParams) homeBottomNavigationView.getLayoutParams();
            layoutParams.setBehavior(new BottomNavigationBehavior());
        }

        AppRating.Builder appRattingBuilder = new AppRating.Builder(this);
        appRattingBuilder.setMinimumLaunchTimes(Constants.REVIEW_MINIMUM_LAUNCH_TIMES)
                .setMinimumDays(Constants.REVIEW_MINIMUM_DAYS)
                .setMinimumLaunchTimesToShowAgain(Constants.REVIEW_MINIMUM_LAUNCH_TIMES_TO_SHOW_AGAIN)
                .setMinimumDaysToShowAgain(Constants.REVIEW_MINIMUM_DAYS_TO_SHOW_AGAIN)
                .setRatingThreshold(RatingThreshold.FOUR)
                .setConfirmButtonClickListener((ConfirmButtonClickListener) v -> {

                    buttonBundles = new Bundle();
                    buttonBundles.putString("value", String.valueOf(v));
                    mFirebaseAnalytics.logEvent("in_app_ratings", buttonBundles);

                })
                .setMailSettingsForFeedbackDialog(new MailSettings(Constants.REVIEW_FEEDBACK_EMAIL_ADDRESS, Constants.REVIEW_FEEDBACK_EMAIL_SUBJECT, Constants.REVIEW_FEEDBACK_EMAIL_TEXT, Constants.REVIEW_FEEDBACK_EMAIL_ERROR))
                .showIfMeetsConditions();

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 19);
        calendar.set(Calendar.MINUTE, 15);
        calendar.set(Calendar.SECOND, 10);

        Intent dailyNotifyRemainder = new Intent(MainActivity.this, DailyNotifiedBroadcast.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(MainActivity.this, 0, dailyNotifyRemainder, PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);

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

        ArrayList<String> permissionList = new ArrayList<>();

        permissionList.add(Manifest.permission.READ_PHONE_STATE);
        permissionList.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
        permissionList.add(Manifest.permission.READ_EXTERNAL_STORAGE);
        requestNativePermissions(permissionList);
//        }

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

                sharedPref =
                        PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                boolean monitorDialogVisibility = sharedPref.getBoolean
                        (getResources().getString(R.string.dont_ask_again_for_usage_access), false);
                if (!UsageMonitor.hasUsagePermission(MainActivity.this) && !monitorDialogVisibility) {

                    ActionDialog actionDialog = new ActionDialog(getResources().getString(R.string.usage_access_title), getResources().getString(R.string.usage_access_subject)
                            , getResources().getString(R.string.usage_access_positive), getResources().getString(R.string.usage_access_negative), R.drawable.usageaccesshelper, MainActivity.this,

                            new DialogClickListener() {
                                @Override
                                public void positiveClick(ActionDialog actionDialog) {
                                    UsageMonitor.requestUsagePermission(MainActivity.this);
                                    actionDialog.dismiss();
                                }

                                @Override
                                public void negativeClick(ActionDialog actionDialog) {
                                    actionDialog.dismiss();
                                }

                                @Override
                                public void doNotAskAgain(boolean status) {
                                    Log.i("Omm", status + "");
                                    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
                                    SharedPreferences.Editor editor = prefs.edit();
                                    editor.putBoolean(getResources().getString(R.string.dont_ask_again_for_usage_access), status);
                                    editor.commit();
                                }


                            }, true);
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
        super.onActivityResult(requestCode, resultCode, data);
        Log.i(TAG, "ACTIVITY RESULT_ACTIVITY");

        if (requestCode == REQ_CODE_VERSION_UPDATE) {
        }

        if (requestCode == REQUEST_ACTION_OPEN_DOCUMENT_TREE) {
            if (resultCode != RESULT_OK) {

                Log.d(TAG, "Activity Result");
            }
        } else {
            Log.d(TAG, "No Activity Result");
        }


    }

    private void checkForAppUpdate() {
        appUpdateManager = AppUpdateManagerFactory.create(this);
        appUpdateManager.registerListener(installStateUpdatedListener);
        appUpdateManager.getAppUpdateInfo().addOnSuccessListener(appUpdateInfo -> {
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                    && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                appUpdateManager.startUpdateFlowForResult(appUpdateInfo, appUpdateLauncher,
                        AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build());
            }
        });
    }

    private void showUpdateReadySnackbar() {
        Snackbar.make(findViewById(android.R.id.content), R.string.in_app_update_msg, Snackbar.LENGTH_INDEFINITE)
                .setAction(R.string.in_app_update_restart, v -> appUpdateManager.completeUpdate())
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (appUpdateManager != null) {
            appUpdateManager.getAppUpdateInfo().addOnSuccessListener(appUpdateInfo -> {
                if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                    showUpdateReadySnackbar();
                }
            });
        }
    }

    @Override
    protected void onDestroy() {
        if (appUpdateManager != null) {
            appUpdateManager.unregisterListener(installStateUpdatedListener);
        }
        super.onDestroy();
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

package com.softwares.bannari.whatstouch;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.akexorcist.localizationactivity.ui.LocalizationActivity;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.appupdate.AppUpdateOptions;
import com.google.android.play.core.install.InstallStateUpdatedListener;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.helpers.HandlesInsets;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.notify.Notifications;
import com.softwares.bannari.whatstouch.tasks.BackgroundWork;
import com.softwares.bannari.whatstouch.tasks.DailyNotifiedBroadcast;
import com.softwares.bannari.whatstouch.ui.KeptFragment;
import com.softwares.bannari.whatstouch.ui.StudioFragment;
import com.softwares.bannari.whatstouch.ui.TodayFragment;
import com.softwares.bannari.whatstouch.ui.YouFragment;
import com.softwares.bannari.whatstouch.view.NavBar;
import com.suddenh4x.ratingdialog.AppRating;
import com.suddenh4x.ratingdialog.buttons.ConfirmButtonClickListener;
import com.suddenh4x.ratingdialog.preferences.MailSettings;
import com.suddenh4x.ratingdialog.preferences.RatingThreshold;

/*OMM NAMA SHIVAYA,PARAVATHY,BANNARI AMMAN,AMMAN,OMM MURUGA,VINAYAGA,BHARAMA,VISHNU,KRISHANA,DURGAI,MUTHU MUNIYAPA,ANANAITHU KADAVULGALUM THUNAI*/

/** Hosts the four tabs: Today, Kept, Long video and You. */
public class MainActivity extends LocalizationActivity implements HandlesInsets {
    public static final String EXTRA_TAB = "tab";
    public static final int TAB_TODAY = 0, TAB_KEPT = 1, TAB_STUDIO = 2, TAB_YOU = 3;
    private static final String[] TAGS = {"today", "kept", "studio", "you"};
    private static final String[] EVENTS = {"Today_Tab", "Kept_Tab", "Studio_Tab", "You_Tab"};
    public static final String TAG = "OMM";

    private FirebaseAnalytics analytics;
    private NavBar nav;
    private int current = -1;

    private AppUpdateManager appUpdateManager;
    private final InstallStateUpdatedListener installStateUpdatedListener = state -> {
        if (state.installStatus() == InstallStatus.DOWNLOADED) showUpdateReadySnackbar();
    };
    private final ActivityResultLauncher<IntentSenderRequest> appUpdateLauncher =
            registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), result -> {
            });
    private final ActivityResultLauncher<String[]> storagePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        analytics = FirebaseAnalytics.getInstance(this);

        nav = findViewById(R.id.home_navigation);
        applyWindowInsets();
        Notifications.ensureChannels(this);
        retireDailyReminder();
        requestLegacyStoragePermission();
        checkForAppUpdate();
        BackgroundWork.sync(this);

        nav.setListener((index, reselected) -> {
            if (!reselected) show(index);
        });
        int start = getIntent().getIntExtra(EXTRA_TAB, TAB_TODAY);
        if (savedInstanceState != null) start = savedInstanceState.getInt("tab", start);
        show(start);

        new AppRating.Builder(this)
                .setMinimumLaunchTimes(Constants.REVIEW_MINIMUM_LAUNCH_TIMES)
                .setMinimumDays(Constants.REVIEW_MINIMUM_DAYS)
                .setMinimumLaunchTimesToShowAgain(Constants.REVIEW_MINIMUM_LAUNCH_TIMES_TO_SHOW_AGAIN)
                .setMinimumDaysToShowAgain(Constants.REVIEW_MINIMUM_DAYS_TO_SHOW_AGAIN)
                .setRatingThreshold(RatingThreshold.FOUR)
                .setConfirmButtonClickListener((ConfirmButtonClickListener) v -> {
                    Bundle b = new Bundle();
                    b.putString("value", String.valueOf(v));
                    analytics.logEvent("in_app_ratings", b);
                })
                .setMailSettingsForFeedbackDialog(new MailSettings(Constants.REVIEW_FEEDBACK_EMAIL_ADDRESS,
                        Constants.REVIEW_FEEDBACK_EMAIL_SUBJECT, Constants.REVIEW_FEEDBACK_EMAIL_TEXT, Constants.REVIEW_FEEDBACK_EMAIL_ERROR))
                .showIfMeetsConditions();
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.hasExtra(EXTRA_TAB)) show(intent.getIntExtra(EXTRA_TAB, TAB_TODAY));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("tab", current);
    }

    /** Switch tab programmatically (used by "See all" style links). */
    public void openTab(int index) {
        show(index);
    }

    private void show(int index) {
        if (index < 0 || index >= TAGS.length || index == current) {
            if (nav != null && index >= 0) nav.select(Math.max(index, 0));
            return;
        }
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction().setReorderingAllowed(true);
        if (current >= 0) {
            Fragment old = fm.findFragmentByTag(TAGS[current]);
            if (old != null) tx.hide(old);
        }
        Fragment next = fm.findFragmentByTag(TAGS[index]);
        if (next == null) {
            tx.add(R.id.main_frame_container, create(index), TAGS[index]);
        } else {
            tx.show(next);
        }
        tx.commitAllowingStateLoss();
        current = index;
        nav.select(index);
        Bundle b = new Bundle();
        b.putString(Constants.ANALYTICS_BUTTON_EVENT, String.valueOf(index));
        analytics.logEvent(EVENTS[index], b);
    }

    private static Fragment create(int index) {
        switch (index) {
            case TAB_KEPT: return new KeptFragment();
            case TAB_STUDIO: return new StudioFragment();
            case TAB_YOU: return new YouFragment();
            default: return new TodayFragment();
        }
    }

    /** Content sits under the status bar and the tab bar reaches behind the gesture bar. */
    private void applyWindowInsets() {
        final View root = findViewById(R.id.main_root);
        final View container = findViewById(R.id.main_frame_container);
        final int navBottom = nav.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            container.setPadding(bars.left, bars.top, bars.right, 0);
            nav.setPadding(bars.left, 0, bars.right, navBottom + bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
    }

    /** Only Android 9 and older still read status folders directly and write to Pictures. */
    private void requestLegacyStoragePermission() {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) return;
        storagePermissionLauncher.launch(new String[]{
                Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE});
    }

    /** Earlier versions scheduled a daily marketing reminder. The expiring-soon alert replaces it. */
    private void retireDailyReminder() {
        try {
            AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (am != null) {
                am.cancel(PendingIntent.getBroadcast(this, 0, new Intent(this, DailyNotifiedBroadcast.class),
                        PendingIntent.FLAG_IMMUTABLE));
            }
        } catch (Exception e) {
            Log.w(TAG, "Unable to cancel old reminder", e);
        }
    }

    // ------------------------------------------------------------------ in-app update

    private void checkForAppUpdate() {
        appUpdateManager = AppUpdateManagerFactory.create(this);
        appUpdateManager.registerListener(installStateUpdatedListener);
        appUpdateManager.getAppUpdateInfo().addOnSuccessListener(info -> {
            if (!isFinishing() && !isDestroyed()
                    && info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                    && info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                appUpdateManager.startUpdateFlowForResult(info, appUpdateLauncher,
                        AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build());
            }
        });
    }

    private void showUpdateReadySnackbar() {
        if (isFinishing() || isDestroyed()) return;
        Snackbar.make(findViewById(R.id.main_root), R.string.in_app_update_msg, Snackbar.LENGTH_INDEFINITE)
                .setAnchorView(nav)
                .setAction(R.string.in_app_update_restart, v -> appUpdateManager.completeUpdate())
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (appUpdateManager != null) {
            appUpdateManager.getAppUpdateInfo().addOnSuccessListener(info -> {
                if (info.installStatus() == InstallStatus.DOWNLOADED) showUpdateReadySnackbar();
            });
        }
    }

    @Override
    protected void onDestroy() {
        if (appUpdateManager != null) appUpdateManager.unregisterListener(installStateUpdatedListener);
        super.onDestroy();
    }

    public void changeLang(String lang) {
        setLanguage(lang);
        Bundle b = new Bundle();
        b.putString("value", lang);
        analytics.logEvent(lang, b);
    }

    /** Shared with settings: theme, language and the like read the same prefs. */
    public LumenPrefs prefs() {
        return new LumenPrefs(this);
    }
}

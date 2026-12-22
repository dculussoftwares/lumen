package com.softwares.bannari.whatstouch.ui;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.snackbar.Snackbar;
import com.softwares.bannari.whatstouch.data.AppLanguage;
import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.ads.MyApplication;
import com.softwares.bannari.whatstouch.data.KeptBackup;
import com.softwares.bannari.whatstouch.data.KeptStore;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.helpers.ThemeHelper;
import com.softwares.bannari.whatstouch.models.WhatsappType;
import com.softwares.bannari.whatstouch.notify.Notifications;
import com.softwares.bannari.whatstouch.tasks.BackgroundWork;
import com.softwares.bannari.whatstouch.tasks.BackupJob;
import com.softwares.bannari.whatstouch.utils.Bg;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** You: what Lumen does for you, switched on or off. Nothing here needs an account. */
public class YouFragment extends Fragment {
    private LumenPrefs prefs;
    private View autoSave, gallery, expiring, folders, theme, background, privacy, feedback, backup, restore;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // Only the alert switch asks, so this still works if the screen was rebuilt meanwhile.
                setExpiring(true);
                if (!canNotify()) explainBlocked();
            });

    private final ActivityResultLauncher<String> backupTarget =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/zip"), uri -> {
                if (uri != null) BackupJob.start(requireContext(), uri, false);
            });
    /** Some file apps do not know zip files by their type, so other types are allowed and checked when read. */
    private final ActivityResultLauncher<String[]> restoreSource =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) BackupJob.start(requireContext(), uri, true);
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_you, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        prefs = new LumenPrefs(requireContext());
        autoSave = v.findViewById(R.id.you_auto_save);
        gallery = v.findViewById(R.id.you_gallery);
        expiring = v.findViewById(R.id.you_expiring);
        folders = v.findViewById(R.id.you_folders);
        theme = v.findViewById(R.id.you_theme);
        background = v.findViewById(R.id.you_background);
        backup = v.findViewById(R.id.you_backup);
        restore = v.findViewById(R.id.you_restore);
        privacy = v.findViewById(R.id.you_privacy);
        feedback = v.findViewById(R.id.you_feedback);

        label(autoSave, R.string.pref_auto_save, R.string.pref_auto_save_sub);
        label(gallery, R.string.pref_gallery, R.string.pref_gallery_sub);
        label(expiring, R.string.pref_expiring, R.string.pref_expiring_sub);
        label(folders, R.string.pref_folders, 0);
        label(theme, R.string.pref_theme_language, 0);
        label(background, R.string.pref_background, R.string.pref_background_sub);
        label(backup, R.string.pref_backup, R.string.pref_backup_sub);
        label(restore, R.string.pref_restore, R.string.pref_restore_sub);
        label(privacy, R.string.pref_privacy_choices, R.string.pref_privacy_choices_sub);
        label(feedback, R.string.pref_feedback, R.string.pref_feedback_sub);
        ((TextView) background.findViewById(R.id.pref_action)).setText(R.string.open_settings);
        ((TextView) privacy.findViewById(R.id.pref_action)).setText(R.string.manage);
        ((TextView) feedback.findViewById(R.id.pref_action)).setText(R.string.pref_feedback_action);
        ((TextView) folders.findViewById(R.id.pref_action)).setText(R.string.manage);
        ((TextView) theme.findViewById(R.id.pref_action)).setText(R.string.edit);

        toggle(autoSave).setOnCheckedChangeListener((b, on) -> {
            if (!b.isPressed()) return;
            setAutoSave(on);
        });
        toggle(gallery).setOnCheckedChangeListener((b, on) -> {
            if (!b.isPressed()) return;
            prefs.setShowInGallery(on);
            refresh();
        });
        toggle(expiring).setOnCheckedChangeListener((b, on) -> {
            if (!b.isPressed()) return;
            if (on) turnOnExpiring();
            else setExpiring(false);
        });
        folders.findViewById(R.id.pref_action).setOnClickListener(x -> startActivity(new Intent(requireContext(), FoldersActivity.class)));
        theme.findViewById(R.id.pref_action).setOnClickListener(x -> editThemeAndLanguage());
        background.findViewById(R.id.pref_action).setOnClickListener(x -> startActivity(new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", requireContext().getPackageName(), null))));
        privacy.findViewById(R.id.pref_action).setOnClickListener(x -> ((MyApplication) requireActivity().getApplication())
                .showPrivacyOptions(requireActivity(), () -> snack(R.string.privacy_choices_error)));
        feedback.findViewById(R.id.pref_action).setOnClickListener(x -> sendFeedback());
        backup.findViewById(R.id.pref_action).setOnClickListener(x -> {
            if (BackupJob.isRunning()) BackupJob.cancel();
            else startBackup();
        });
        restore.findViewById(R.id.pref_action).setOnClickListener(x -> {
            if (BackupJob.isRunning()) BackupJob.cancel();
            else pick(() -> restoreSource.launch(new String[]{"application/zip", "application/x-zip-compressed", "application/octet-stream"}));
        });
        UiBits.limitWidth(v.findViewById(R.id.you_content));
        renderBackup(null); // nothing is delivered until the first job runs
        BackupJob.state().observe(getViewLifecycleOwner(), this::renderBackup);
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) refresh();
    }

    private void refresh() {
        if (getView() == null) return;
        toggle(autoSave).setChecked(prefs.autoSave());
        toggle(gallery).setChecked(prefs.showInGallery());
        toggle(expiring).setChecked(prefs.expiringAlert() && canNotify());
        ((TextView) gallery.findViewById(R.id.pref_sub)).setText(
                prefs.showInGallery() ? R.string.pref_gallery_sub : R.string.pref_gallery_off_sub);
        background.setVisibility(prefs.autoSave() || prefs.expiringAlert() ? View.VISIBLE : View.GONE);
        long lastScan = prefs.lastScan();
        ((TextView) background.findViewById(R.id.pref_sub)).setText(lastScan == 0
                ? getString(R.string.pref_background_sub)
                : getString(R.string.pref_background_sub) + "\n" + getString(R.string.pref_background_last,
                        DateUtils.getRelativeTimeSpanString(requireContext(), lastScan)));
        privacy.setVisibility(MyApplication.privacyOptionsRequired(requireContext()) ? View.VISIBLE : View.GONE);
        ((TextView) theme.findViewById(R.id.pref_sub)).setText(themeLanguageSummary());

        List<String> names = new ArrayList<>();
        for (WhatsappType t : WhatsappType.values()) {
            if (StatusRepository.isConnected(requireContext(), t)) names.add(shortName(t));
        }
        ((TextView) folders.findViewById(R.id.pref_sub)).setText(names.isEmpty()
                ? getString(R.string.pref_folders_none)
                : getString(R.string.pref_folders_sub, join(names)));
    }

    // ------------------------------------------------------------------ backup

    private void startBackup() {
        final Context app = requireContext().getApplicationContext();
        Bg.load(() -> KeptStore.get(app).stats()[0], count -> {
            if (!isAdded() || count == null) return;
            if (count == 0) snack(R.string.backup_nothing);
            else pick(() -> backupTarget.launch("Lumen-backup-" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()) + ".zip"));
        });
    }

    private void pick(Runnable launch) {
        try {
            launch.run();
        } catch (ActivityNotFoundException e) {
            snack(R.string.folders_picker_error);
        }
    }

    private void renderBackup(@Nullable BackupJob.State s) {
        boolean running = s != null && s.outcome == null;
        renderBackupRow(backup, running && !s.restoring ? s : null, running, R.string.pref_backup_sub, R.string.pref_backup_action);
        renderBackupRow(restore, running && s.restoring ? s : null, running, R.string.pref_restore_sub, R.string.pref_restore_action);
        if (s == null || s.outcome == null) return;
        BackupJob.clearOutcome();
        String message = backupMessage(s.restoring, s.outcome);
        Snackbar bar = bar(R.string.done);
        bar.setText(message);
        bar.show();
    }

    /** @param mine the state when this row is the one working, else null */
    private void renderBackupRow(View row, @Nullable BackupJob.State mine, boolean anyRunning, int sub, int action) {
        ((TextView) row.findViewById(R.id.pref_sub)).setText(mine == null ? getString(sub)
                : mine.total == 0 ? getString(R.string.preparing) : getString(R.string.backup_progress, mine.done + 1, mine.total));
        TextView button = row.findViewById(R.id.pref_action);
        button.setText(mine == null ? action : R.string.cancel);
        // One at a time: while one works, the other waits.
        boolean enabled = mine != null || !anyRunning;
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.4f);
    }

    private String backupMessage(boolean restoring, BackupJob.Outcome o) {
        switch (o.end) {
            case CANCELLED: return getString(restoring ? R.string.restore_cancelled : R.string.backup_cancelled);
            case NOT_A_BACKUP: return getString(R.string.restore_not_a_backup);
            case FAILED: return getString(restoring ? R.string.restore_failed : R.string.backup_failed);
            default:
        }
        KeptBackup.Result r = o.result;
        if (r.noSpace) return getString(R.string.studio_no_space);
        if (r.failed > 0) return getString(restoring ? R.string.restore_partial : R.string.backup_partial, r.done, r.failed);
        if (restoring && r.done == 0) return getString(R.string.restore_nothing_new);
        return getString(restoring ? R.string.restore_done : R.string.backup_done, r.done);
    }

    // ------------------------------------------------------------------ switches

    private void setAutoSave(boolean on) {
        prefs.setAutoSave(on);
        BackgroundWork.sync(requireContext());
        if (on) BackgroundWork.scanNow(requireContext());
        refresh();
    }

    private void setExpiring(boolean on) {
        prefs.setExpiringAlert(on);
        BackgroundWork.sync(requireContext());
        if (on) BackgroundWork.scanNow(requireContext());
        refresh();
    }

    private boolean canNotify() {
        return Notifications.canPost(requireContext());
    }

    /** The alert needs the notification permission on Android 13+. */
    private void turnOnExpiring() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            setExpiring(true);
            if (!canNotify()) explainBlocked();
        }
    }

    private void explainBlocked() {
        if (getView() == null) return;
        Snackbar bar = bar(R.string.notifications_blocked);
        bar.setAction(R.string.open_settings, x -> {
            Intent settings = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            // Notifications allowed but the "Expiring soon" channel is off: go straight to the channel.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && NotificationManagerCompat.from(requireContext()).areNotificationsEnabled()) {
                settings = new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_CHANNEL_ID, Notifications.CHANNEL_EXPIRING);
            }
            settings.putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
            // Android 7 has no public notification settings screen; the app's details page leads there.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                settings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", requireContext().getPackageName(), null));
            }
            startActivity(settings);
        });
        bar.show();
    }

    private Snackbar bar(int message) {
        View nav = requireActivity().findViewById(R.id.home_navigation);
        Snackbar bar = Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG);
        if (nav != null) bar.setAnchorView(nav);
        return bar;
    }

    private void snack(int message) {
        if (getView() != null) bar(message).show();
    }

    private void sendFeedback() {
        try {
            startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + getString(R.string.feedback_email)
                    + "?subject=" + Uri.encode(getString(R.string.app_name)))));
        } catch (ActivityNotFoundException e) {
            snack(R.string.share_no_app);
        }
    }

    // ------------------------------------------------------------------ theme and language

    private void editThemeAndLanguage() {
        View content = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_theme_language, null);
        final RadioGroup themeGroup = content.findViewById(R.id.dialog_theme);
        final RadioGroup langGroup = content.findViewById(R.id.dialog_language);
        String t = prefs.theme();
        themeGroup.check(ThemeHelper.LIGHT_MODE.equals(t) ? R.id.theme_light : ThemeHelper.DARK_MODE.equals(t) ? R.id.theme_dark : R.id.theme_default);
        langGroup.check(AppLanguage.TAMIL.equals(AppLanguage.current(requireContext())) ? R.id.lang_ta : R.id.lang_en);
        new AlertDialog.Builder(requireContext(), R.style.Lumen_Dialog)
                .setTitle(R.string.pref_theme_language)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.done, (d, w) -> {
                    int ti = themeGroup.getCheckedRadioButtonId();
                    String theme = ti == R.id.theme_light ? ThemeHelper.LIGHT_MODE : ti == R.id.theme_dark ? ThemeHelper.DARK_MODE : "default";
                    String lang = langGroup.getCheckedRadioButtonId() == R.id.lang_ta ? "ta" : "en";
                    boolean langChanged = !lang.equals(AppLanguage.current(requireContext()));
                    if (!theme.equals(prefs.theme())) {
                        prefs.setTheme(theme);
                        ThemeHelper.applyTheme(theme);
                    }
                    if (langChanged) {
                        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).changeLang(lang);
                    }
                    refresh();
                })
                .show();
    }

    private String themeLanguageSummary() {
        String t = prefs.theme();
        String theme = getString(ThemeHelper.LIGHT_MODE.equals(t) ? R.string.theme_light : ThemeHelper.DARK_MODE.equals(t) ? R.string.theme_dark : R.string.theme_system);
        String lang = getString(AppLanguage.TAMIL.equals(AppLanguage.current(requireContext())) ? R.string.language_tamil : R.string.language_english);
        return theme + " · " + lang;
    }

    // ------------------------------------------------------------------ small helpers

    private static void label(View row, int title, int sub) {
        ((TextView) row.findViewById(R.id.pref_title)).setText(title);
        TextView s = row.findViewById(R.id.pref_sub);
        if (sub != 0) s.setText(sub);
    }

    private static SwitchMaterial toggle(View row) {
        return row.findViewById(R.id.pref_switch);
    }

    private String shortName(WhatsappType t) {
        switch (t) {
            case BusinessWhatsapp: return getString(R.string.tab_business);
            case DualWhatsapp: return getString(R.string.tab_dual);
            default: return getString(R.string.tab_whatsapp);
        }
    }

    private static String join(List<String> parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) sb.append(i == 0 ? "" : ", ").append(parts.get(i));
        return sb.toString();
    }
}

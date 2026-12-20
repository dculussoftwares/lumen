package com.softwares.bannari.whatstouch.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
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
import com.softwares.bannari.whatstouch.MainActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.LumenPrefs;
import com.softwares.bannari.whatstouch.data.StatusRepository;
import com.softwares.bannari.whatstouch.helpers.ThemeHelper;
import com.softwares.bannari.whatstouch.models.WhatsappType;
import com.softwares.bannari.whatstouch.tasks.BackgroundWork;

import java.util.ArrayList;
import java.util.List;

/** You: what Lumen does for you, switched on or off. Nothing here needs an account. */
public class YouFragment extends Fragment {
    private LumenPrefs prefs;
    private View autoSave, gallery, expiring, folders, theme;
    private Runnable afterPermission;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                Runnable next = afterPermission;
                afterPermission = null;
                if (next != null) next.run();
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

        label(autoSave, R.string.pref_auto_save, R.string.pref_auto_save_sub);
        label(gallery, R.string.pref_gallery, R.string.pref_gallery_sub);
        label(expiring, R.string.pref_expiring, R.string.pref_expiring_sub);
        label(folders, R.string.pref_folders, 0);
        label(theme, R.string.pref_theme_language, 0);
        ((TextView) folders.findViewById(R.id.pref_action)).setText(R.string.manage);
        ((TextView) theme.findViewById(R.id.pref_action)).setText(R.string.edit);

        toggle(autoSave).setOnCheckedChangeListener((b, on) -> {
            if (!b.isPressed()) return;
            if (on) whenNotificationsAllowed(() -> setAutoSave(true));
            else setAutoSave(false);
        });
        toggle(gallery).setOnCheckedChangeListener((b, on) -> {
            if (b.isPressed()) prefs.setShowInGallery(on);
        });
        toggle(expiring).setOnCheckedChangeListener((b, on) -> {
            if (!b.isPressed()) return;
            if (on) whenNotificationsAllowed(() -> setExpiring(true));
            else setExpiring(false);
        });
        folders.findViewById(R.id.pref_action).setOnClickListener(x -> startActivity(new Intent(requireContext(), FoldersActivity.class)));
        theme.findViewById(R.id.pref_action).setOnClickListener(x -> editThemeAndLanguage());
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
        ((TextView) theme.findViewById(R.id.pref_sub)).setText(themeLanguageSummary());

        List<String> names = new ArrayList<>();
        for (WhatsappType t : WhatsappType.values()) {
            if (StatusRepository.isConnected(requireContext(), t)) names.add(shortName(t));
        }
        ((TextView) folders.findViewById(R.id.pref_sub)).setText(names.isEmpty()
                ? getString(R.string.pref_folders_none)
                : getString(R.string.pref_folders_sub, join(names)));
    }

    // ------------------------------------------------------------------ switches

    private void setAutoSave(boolean on) {
        prefs.setAutoSave(on);
        BackgroundWork.sync(requireContext());
        if (on) BackgroundWork.scanNow(requireContext());
    }

    private void setExpiring(boolean on) {
        prefs.setExpiringAlert(on);
        BackgroundWork.sync(requireContext());
        if (on) BackgroundWork.scanNow(requireContext());
        refresh();
    }

    private boolean canNotify() {
        return NotificationManagerCompat.from(requireContext()).areNotificationsEnabled();
    }

    /** Alerts and auto-save notices need the notification permission on Android 13+. Asked only when the person turns something on. */
    private void whenNotificationsAllowed(final Runnable then) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            afterPermission = () -> {
                then.run();
                if (!canNotify()) explainBlocked();
                refresh();
            };
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            then.run();
            if (!canNotify()) explainBlocked();
            refresh();
        }
    }

    private void explainBlocked() {
        if (getView() == null) return;
        View nav = requireActivity().findViewById(R.id.home_navigation);
        Snackbar bar = Snackbar.make(getView(), R.string.notifications_blocked, Snackbar.LENGTH_LONG);
        if (nav != null) bar.setAnchorView(nav);
        bar.setAction(R.string.open_settings, x -> startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName())));
        bar.show();
    }

    // ------------------------------------------------------------------ theme and language

    private void editThemeAndLanguage() {
        View content = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_theme_language, null);
        final RadioGroup themeGroup = content.findViewById(R.id.dialog_theme);
        final RadioGroup langGroup = content.findViewById(R.id.dialog_language);
        String t = prefs.theme();
        themeGroup.check(ThemeHelper.LIGHT_MODE.equals(t) ? R.id.theme_light : ThemeHelper.DARK_MODE.equals(t) ? R.id.theme_dark : R.id.theme_default);
        langGroup.check("ta".equals(prefs.language()) ? R.id.lang_ta : R.id.lang_en);
        new AlertDialog.Builder(requireContext(), R.style.Lumen_Dialog)
                .setTitle(R.string.pref_theme_language)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.done, (d, w) -> {
                    int ti = themeGroup.getCheckedRadioButtonId();
                    String theme = ti == R.id.theme_light ? ThemeHelper.LIGHT_MODE : ti == R.id.theme_dark ? ThemeHelper.DARK_MODE : "default";
                    String lang = langGroup.getCheckedRadioButtonId() == R.id.lang_ta ? "ta" : "en";
                    boolean langChanged = !lang.equals(prefs.language());
                    if (!theme.equals(prefs.theme())) {
                        prefs.setTheme(theme);
                        ThemeHelper.applyTheme(theme);
                    }
                    if (langChanged) {
                        prefs.setLanguage(lang);
                        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).changeLang(lang);
                    }
                    refresh();
                })
                .show();
    }

    private String themeLanguageSummary() {
        String t = prefs.theme();
        String theme = getString(ThemeHelper.LIGHT_MODE.equals(t) ? R.string.theme_light : ThemeHelper.DARK_MODE.equals(t) ? R.string.theme_dark : R.string.theme_system);
        String lang = getString("ta".equals(prefs.language()) ? R.string.language_tamil : R.string.language_english);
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

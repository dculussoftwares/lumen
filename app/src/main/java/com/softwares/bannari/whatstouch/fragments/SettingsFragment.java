package com.softwares.bannari.whatstouch.fragments;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentActivity;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.google.firebase.analytics.FirebaseAnalytics;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.helpers.ThemeHelper;

import org.jetbrains.annotations.NotNull;

import java.util.prefs.PreferenceChangeListener;

public class SettingsFragment extends PreferenceFragmentCompat {
    FirebaseAnalytics mFirebaseAnalytics;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mFirebaseAnalytics = FirebaseAnalytics.getInstance(getContext());
        Bundle bundle = new Bundle();
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, "SettingsScreen");
        mFirebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle);
    }

    public SettingsFragment() {

    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {

        View view = super.onCreateView(inflater, container, savedInstanceState);
        view.setBackgroundColor(getResources().getColor(R.color.layout_background_start));
        return view;
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);

        ListPreference themePreference = findPreference("themePref");
        if (themePreference != null) {
            themePreference.setOnPreferenceChangeListener(
                    (preference, newValue) -> {
                        String themeOption = (String) newValue;
                        ThemeHelper.applyTheme(themeOption);
                        Bundle bundle = new Bundle();
                        bundle.putString("type", themeOption);
                        mFirebaseAnalytics.logEvent("screen_mode", bundle);
                        return true;
                    });
        }
//        String KEY_PREFERENCE_LANGUAGE = "language";
//        Preference languagePreference = findPreference(KEY_PREFERENCE_LANGUAGE);
//        if (languagePreference != null) {
//            languagePreference.setOnPreferenceChangeListener(((preference, newValue) -> {
//                String language = newValue.toString();
//                FragmentActivity settingsFragmentActivity = SettingsFragment.this.getActivity();
//                ((SettingsFragment.PreferenceChangeListener) settingsFragmentActivity).onLanguagePreferenceChanged(language);
//                return true;
//            }));
//        }

        Preference var10000 = this.findPreference((CharSequence)"language");
        if (var10000 != null) {
            var10000.setOnPreferenceChangeListener((Preference.OnPreferenceChangeListener)(new Preference.OnPreferenceChangeListener() {
                public final boolean onPreferenceChange(Preference $noName_0, Object newValue) {
                    String language = newValue.toString();
                    FragmentActivity var10000 = SettingsFragment.this.getActivity();
                    if (var10000 == null) {
                        return false;
//                        throw new TypeCastException("null cannot be cast to non-null type com.akexorcist.localizationapp.preferences.LanguagePreferenceFragment.PreferenceChangeListener");
                    } else {
                        ((PreferenceChangeListener)var10000).onLanguagePreferenceChanged(language);
                        return true;
                    }
                }
            }));
        }


    }

    public interface PreferenceChangeListener {
        void onLanguagePreferenceChanged(@NotNull String var1);
    }

}

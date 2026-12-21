package com.softwares.bannari.whatstouch.data;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.os.LocaleListCompat;

/** The app's language, stored by Android (13+) or AppCompat, not by us. */
public final class AppLanguage {
    public static final String ENGLISH = "en";
    public static final String TAMIL = "ta";

    private AppLanguage() {
    }

    /** "ta" or "en": the chosen language, else whichever of the two the phone is showing. */
    public static String current(Context context) {
        return supported(ContextCompat.getContextForLanguage(context)
                .getResources().getConfiguration().getLocales().get(0).getLanguage());
    }

    static String supported(String language) {
        return TAMIL.equals(language) ? TAMIL : ENGLISH;
    }

    public static void set(String language) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(supported(language)));
    }

    /**
     * Moves a choice saved by an earlier version to Android, once. People who never chose one now follow the
     * phone's language. Call after Activity.onCreate().
     */
    public static void migrate(LumenPrefs prefs) {
        String saved = prefs.savedLanguage();
        if (saved == null) return;
        prefs.clearSavedLanguage();
        set(saved);
    }
}

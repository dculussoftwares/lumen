package com.softwares.bannari.whatstouch.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

/** All Lumen settings in one place. Backed by the default shared preferences. */
public final class LumenPrefs {
    public static final String AUTO_SAVE = "lumen_auto_save";
    public static final String SHOW_IN_GALLERY = "lumen_show_in_gallery";
    public static final String EXPIRING_ALERT = "lumen_expiring_alert";
    public static final String THEME = "themePref";
    public static final String LANGUAGE = "language";

    private static final String LAST_TAB = "lumen_last_tab";
    private static final String AWAY_COUNT = "lumen_away_count";
    private static final String AWAY_BYTES = "lumen_away_bytes";
    private static final String NUMBER_CLIPS = "lumen_number_clips";
    private static final String CLIP_SECONDS = "lumen_clip_seconds";
    private static final String LAST_SCAN = "lumen_last_scan";
    private static final String ALERTED_FOR = "lumen_alerted_for";
    private static final String LEGACY_IMPORTED = "lumen_legacy_imported";
    private static final String ALERT_HINT_DISMISSED = "lumen_alert_hint_dismissed";
    private static final String RECONNECT_DISMISSED = "lumen_reconnect_dismissed";
    private static final String MIGRATED_NOTIFY = "lumen_notify_migrated";

    private final SharedPreferences p;

    public LumenPrefs(Context context) {
        p = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
    }

    public boolean autoSave() { return p.getBoolean(AUTO_SAVE, false); }
    public void setAutoSave(boolean v) { p.edit().putBoolean(AUTO_SAVE, v).apply(); }

    public boolean showInGallery() { return p.getBoolean(SHOW_IN_GALLERY, true); }
    public void setShowInGallery(boolean v) { p.edit().putBoolean(SHOW_IN_GALLERY, v).apply(); }

    public boolean expiringAlert() { return p.getBoolean(EXPIRING_ALERT, true); }
    public void setExpiringAlert(boolean v) { p.edit().putBoolean(EXPIRING_ALERT, v).apply(); }

    public String theme() { return p.getString(THEME, "default"); }
    public void setTheme(String v) { p.edit().putString(THEME, v).apply(); }

    public String language() { return p.getString(LANGUAGE, "en"); }
    public void setLanguage(String v) { p.edit().putString(LANGUAGE, v).apply(); }

    public String lastTab() { return p.getString(LAST_TAB, null); }
    public void setLastTab(String v) { p.edit().putString(LAST_TAB, v).apply(); }

    /** Statuses auto-saved since the person last looked at Today. */
    public int awayCount() { return p.getInt(AWAY_COUNT, 0); }
    public long awayBytes() { return p.getLong(AWAY_BYTES, 0L); }
    public void addAway(int count, long bytes) {
        p.edit().putInt(AWAY_COUNT, awayCount() + count).putLong(AWAY_BYTES, awayBytes() + bytes).apply();
    }
    public void clearAway() { p.edit().putInt(AWAY_COUNT, 0).putLong(AWAY_BYTES, 0L).apply(); }

    public boolean numberClips() { return p.getBoolean(NUMBER_CLIPS, true); }
    public void setNumberClips(boolean v) { p.edit().putBoolean(NUMBER_CLIPS, v).apply(); }

    public int clipSeconds() { return p.getInt(CLIP_SECONDS, 30); }
    public void setClipSeconds(int v) { p.edit().putInt(CLIP_SECONDS, v).apply(); }

    public long lastScan() { return p.getLong(LAST_SCAN, 0L); }
    public void setLastScan(long v) { p.edit().putLong(LAST_SCAN, v).apply(); }

    /** Expiry time (ms) of the soonest status we already alerted about, so we alert once. */
    public long alertedFor() { return p.getLong(ALERTED_FOR, 0L); }
    public void setAlertedFor(long v) { p.edit().putLong(ALERTED_FOR, v).apply(); }

    public boolean legacyImported() { return p.getBoolean(LEGACY_IMPORTED, false); }
    public void setLegacyImported() { p.edit().putBoolean(LEGACY_IMPORTED, true).apply(); }

    public boolean alertHintDismissed() { return p.getBoolean(ALERT_HINT_DISMISSED, false); }
    public void dismissAlertHint() { p.edit().putBoolean(ALERT_HINT_DISMISSED, true).apply(); }

    public boolean reconnectDismissed(String type) { return p.getBoolean(RECONNECT_DISMISSED + type, false); }
    public void setReconnectDismissed(String type, boolean v) { p.edit().putBoolean(RECONNECT_DISMISSED + type, v).apply(); }
}

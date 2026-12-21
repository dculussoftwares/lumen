package com.softwares.bannari.whatstouch.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import java.util.HashSet;
import java.util.Set;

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
    private static final String ALERTED_KEYS = "lumen_alerted_keys";
    private static final String LAST_ALERT = "lumen_last_alert";
    private static final String NOTIFICATION_ASKED = "lumen_notification_asked";
    private static final String STORAGE_ASKED = "lumen_storage_asked";
    private static final String REVIEW_ASKED_AT = "lumen_review_asked_at";
    private static final String SESSIONS = "lumen_sessions";
    private static final String SESSION_AT = "lumen_session_at";
    private static final String APP_OPEN_AD_AT = "lumen_app_open_ad_at";
    private static final String UPDATE_PROMPT_AT = "lumen_update_prompt_at";
    private static final String LEGACY_IMPORTED = "lumen_legacy_imported_v2";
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

    /** The language picked in an earlier version, until {@link AppLanguage#migrate} moves it; else null. */
    String savedLanguage() { return p.getString(LANGUAGE, null); }
    void clearSavedLanguage() { p.edit().remove(LANGUAGE).apply(); }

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

    /** Keys of the statuses we already alerted about, so each one is announced once. */
    public Set<String> alertedKeys() { return new HashSet<>(p.getStringSet(ALERTED_KEYS, new HashSet<>())); }
    public long lastAlert() { return p.getLong(LAST_ALERT, 0L); }
    public void setAlerted(Set<String> keys, long at) {
        p.edit().putStringSet(ALERTED_KEYS, keys).putLong(LAST_ALERT, at).apply();
    }

    /** True once storage access has been asked for at launch; after that only Connect asks. */
    public boolean storageAsked() { return p.getBoolean(STORAGE_ASKED, false); }
    public void setStorageAsked() { p.edit().putBoolean(STORAGE_ASKED, true).apply(); }

    /** True once the launch-time notification permission prompt has been shown. */
    public boolean notificationAsked() { return p.getBoolean(NOTIFICATION_ASKED, false); }
    public void setNotificationAsked() { p.edit().putBoolean(NOTIFICATION_ASKED, true).apply(); }

    /** Counts a visit (returns within 30 minutes are the same one) and returns the total. */
    public int countSession(long now) {
        int n = p.getInt(SESSIONS, 0);
        if (now - p.getLong(SESSION_AT, 0L) >= 30 * 60_000L) n++;
        p.edit().putInt(SESSIONS, n).putLong(SESSION_AT, now).apply();
        return n;
    }

    public int sessions() { return p.getInt(SESSIONS, 0); }

    public long reviewAskedAt() { return p.getLong(REVIEW_ASKED_AT, 0L); }
    public void setReviewAskedAt(long v) { p.edit().putLong(REVIEW_ASKED_AT, v).apply(); }

    public long appOpenAdAt() { return p.getLong(APP_OPEN_AD_AT, 0L); }
    public void setAppOpenAdAt(long v) { p.edit().putLong(APP_OPEN_AD_AT, v).apply(); }

    public long updatePromptAt() { return p.getLong(UPDATE_PROMPT_AT, 0L); }
    public void setUpdatePromptAt(long v) { p.edit().putLong(UPDATE_PROMPT_AT, v).apply(); }

    public boolean legacyImported() { return p.getBoolean(LEGACY_IMPORTED, false); }
    public void setLegacyImported() { p.edit().putBoolean(LEGACY_IMPORTED, true).apply(); }

    public boolean alertHintDismissed() { return p.getBoolean(ALERT_HINT_DISMISSED, false); }
    public void dismissAlertHint() { p.edit().putBoolean(ALERT_HINT_DISMISSED, true).apply(); }

    public boolean reconnectDismissed(String type) { return p.getBoolean(RECONNECT_DISMISSED + type, false); }
    public void setReconnectDismissed(String type, boolean v) { p.edit().putBoolean(RECONNECT_DISMISSED + type, v).apply(); }
}

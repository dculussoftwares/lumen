package com.softwares.bannari.whatstouch.stats;

import androidx.annotation.Nullable;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** The body of an OpenPanel "track" request. Values are our own constants, never text from the person. */
public final class StatsPayload {
    private StatsPayload() {
    }

    public static String track(String event, @Nullable String value, String appVersion, long at) {
        // Locale.US: some languages would write the digits in their own script.
        SimpleDateFormat time = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        time.setTimeZone(TimeZone.getTimeZone("UTC"));
        return "{\"type\":\"track\",\"payload\":{\"name\":" + quote(event) + ",\"properties\":{"
                + "\"platform\":\"android\",\"app_version\":" + quote(appVersion)
                + (value == null ? "" : ",\"value\":" + quote(value))
                + ",\"__timestamp\":" + quote(time.format(new Date(at))) + "}}}";
    }

    private static String quote(String s) {
        return '"' + s.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}

package com.softwares.bannari.whatstouch.data;

import android.content.Context;

import com.softwares.bannari.whatstouch.R;

/**
 * Turns an estimated time left into the short labels used on tiles ("~1 h 12 m", "~9 h").
 * The maths is plain Java so it can be unit tested without Android.
 */
public final class TimeLeft {
    public enum Kind { ANY_MOMENT, MINUTES, HOURS_MINUTES, HOURS }

    public static final class Bucket {
        public final Kind kind;
        public final int hours;
        public final int minutes;

        Bucket(Kind kind, int hours, int minutes) {
            this.kind = kind;
            this.hours = hours;
            this.minutes = minutes;
        }
    }

    private TimeLeft() {
    }

    /**
     * Under 3 hours the label is precise to the minute (to the nearest 5 so it does not flicker),
     * from 3 hours it is whole hours.
     */
    public static Bucket of(long leftMs) {
        if (leftMs <= 60_000L) return new Bucket(Kind.ANY_MOMENT, 0, 0);
        long totalMin = (leftMs + 59_999L) / 60_000L;
        if (leftMs >= StatusItem.URGENT_MS) {
            long hours = Math.round(leftMs / 3_600_000.0);
            return new Bucket(Kind.HOURS, (int) hours, 0);
        }
        if (totalMin < 60) {
            int rounded = (int) Math.max(5, ((totalMin + 2) / 5) * 5);
            if (rounded >= 60) return new Bucket(Kind.HOURS_MINUTES, 1, 0);
            return new Bucket(Kind.MINUTES, 0, rounded);
        }
        int h = (int) (totalMin / 60);
        int m = (int) (totalMin % 60);
        m = ((m + 2) / 5) * 5;
        if (m >= 60) {
            h += 1;
            m = 0;
        }
        return new Bucket(Kind.HOURS_MINUTES, h, m);
    }

    /** "~1 h 12 m", "~45 m", "~9 h", or "Any moment". */
    public static String label(Context c, long leftMs) {
        Bucket b = of(leftMs);
        switch (b.kind) {
            case ANY_MOMENT:
                return c.getString(R.string.left_any_moment);
            case MINUTES:
                return c.getString(R.string.left_minutes, b.minutes);
            case HOURS_MINUTES:
                return b.minutes == 0
                        ? c.getString(R.string.left_hours, b.hours)
                        : c.getString(R.string.left_hours_minutes, b.hours, b.minutes);
            default:
                return c.getString(R.string.left_hours, b.hours);
        }
    }

    /** Compact form for small tiles: "~1h", "~45m". */
    public static String compact(Context c, long leftMs) {
        Bucket b = of(leftMs);
        switch (b.kind) {
            case ANY_MOMENT:
                return c.getString(R.string.left_any_moment_short);
            case MINUTES:
                return c.getString(R.string.left_minutes_compact, b.minutes);
            case HOURS_MINUTES:
                return b.minutes == 0
                        ? c.getString(R.string.left_hours_compact, b.hours)
                        : c.getString(R.string.left_hours_minutes_compact, b.hours, b.minutes);
            default:
                return c.getString(R.string.left_hours_compact, b.hours);
        }
    }

    /** "m:ss" for video length. */
    public static String clock(long ms) {
        long s = Math.max(0, Math.round(ms / 1000.0));
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }
}

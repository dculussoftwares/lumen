package com.softwares.bannari.whatstouch.data;

import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.WhatsappType;

import java.io.Serializable;
import java.util.Objects;

/**
 * One media file Lumen can show: either a status in a WhatsApp folder (source != null) or a copy
 * the person has kept (keptId >= 0). Time left is only ever an estimate, see {@link #expiresAtMs()}.
 */
public class StatusItem implements Serializable {
    private static final long serialVersionUID = 2L;

    /** A status lasts about a day after it is posted. The file's time is when this phone got it. */
    public static final long LIFETIME_MS = 24L * 60 * 60 * 1000;
    /** Under this much time left a status counts as needing attention (red, hero card). */
    public static final long URGENT_MS = 3L * 60 * 60 * 1000;

    /** content:// document, file:// path or a plain path. */
    public final String uri;
    public final String name;
    public final MediaType type;
    public final long modifiedMs;
    public final long sizeBytes;
    /** Null for items that come from the Kept library. */
    public final WhatsappType source;

    public long durationMs;
    public boolean kept;
    public boolean keptAuto;
    public long keptAtMs;
    public String keptUri;
    public long keptId = -1;
    public boolean favourite;

    public StatusItem(String uri, String name, MediaType type, long modifiedMs, long sizeBytes, WhatsappType source) {
        this.uri = uri;
        this.name = name == null ? "" : name;
        this.type = type;
        this.modifiedMs = modifiedMs;
        this.sizeBytes = sizeBytes;
        this.source = source;
    }

    /** Stable id used to recognise the same status again (the folder reuses no names). */
    public String key() {
        return name + "|" + sizeBytes;
    }

    public boolean isVideo() {
        return type == MediaType.VIDEO;
    }

    public boolean isFromLibrary() {
        return keptId >= 0 && source == null;
    }

    /** Best guess for when WhatsApp removes the status. */
    public long expiresAtMs() {
        return modifiedMs + LIFETIME_MS;
    }

    public long timeLeftMs(long nowMs) {
        return expiresAtMs() - nowMs;
    }

    public boolean isUrgent(long nowMs) {
        long left = timeLeftMs(nowMs);
        return !kept && left > 0 && left < URGENT_MS;
    }

    /** The uri to open, preferring the kept copy when there is one. */
    public String playableUri() {
        return (isFromLibrary() && keptUri != null) ? keptUri : uri;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StatusItem)) return false;
        StatusItem that = (StatusItem) o;
        return Objects.equals(uri, that.uri) && keptId == that.keptId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(uri, keptId);
    }
}

package com.softwares.bannari.whatstouch.data;

import android.content.Context;
import android.util.Log;

import com.softwares.bannari.whatstouch.models.MediaType;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Kept as one zip file, saved wherever the person chooses. It holds the photos and videos too, not just
 * favourites and albums: after a reinstall Android no longer lets Lumen read the files it saved before.
 *
 * <p>The list ({@value #LIST}) comes first, so a backup can be restored in a single pass.
 */
public final class KeptBackup {
    private static final String TAG = "KeptBackup";
    private static final String LIST = "lumen.json";
    private static final int VERSION = 1;
    private static final int MAX_LIST_BYTES = 32 * 1024 * 1024;

    private KeptBackup() {
    }

    public interface Progress {
        void at(int done, int total);
    }

    public static final class Result {
        /** Files written to the backup, or added to Kept. */
        public int done;
        /** Backup: could not be read. Restore: could not be saved. */
        public int failed;
        /** Restore: already in Kept (favourite and album are still brought back). */
        public int already;
        public boolean noSpace;
    }

    public static final class CancelledException extends IOException {
    }

    /** The chosen file is not a Lumen backup, or comes from a newer version. */
    public static final class NotABackupException extends IOException {
        NotABackupException(Throwable cause) {
            super("Not a Lumen backup", cause);
        }
    }

    // ------------------------------------------------------------------ write

    public static Result write(Context context, OutputStream target, AtomicBoolean cancel, Progress progress) throws IOException {
        Result result = new Result();
        List<KeptStore.Entry> entries = KeptStore.get(context).entries();
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(target))) {
            // Photos and videos are compressed already.
            zip.setLevel(Deflater.NO_COMPRESSION);
            zip.putNextEntry(new ZipEntry(LIST));
            zip.write(list(entries).getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            for (int i = 0; i < entries.size(); i++) {
                progress.at(i, entries.size());
                try (InputStream in = openOrNull(context, entries.get(i).item.keptUri)) {
                    if (in == null) {
                        result.failed++;
                        continue;
                    }
                    zip.putNextEntry(new ZipEntry(mediaName(i)));
                    copy(in, zip, cancel);
                    zip.closeEntry();
                    result.done++;
                }
            }
        }
        return result;
    }

    private static InputStream openOrNull(Context context, String uri) {
        try {
            return uri == null ? null : KeepManager.open(context, uri);
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "left out " + uri, e);
            return null;
        }
    }

    private static String mediaName(int index) {
        return "media/" + index;
    }

    private static String list(List<KeptStore.Entry> entries) throws IOException {
        try {
            JSONArray items = new JSONArray();
            for (int i = 0; i < entries.size(); i++) {
                KeptStore.Entry e = entries.get(i);
                JSONObject o = new JSONObject();
                o.put("file", mediaName(i));
                o.put("key", e.key);
                o.put("name", e.item.name);
                o.put("video", e.item.isVideo());
                o.put("size", e.item.sizeBytes);
                o.put("duration", e.item.durationMs);
                o.put("source_time", e.sourceTimeMs);
                o.put("kept_at", e.item.keptAtMs);
                o.put("origin", e.origin);
                o.put("favourite", e.item.favourite);
                if (e.album != null) o.put("album", e.album);
                items.put(o);
            }
            return new JSONObject().put("version", VERSION).put("items", items).toString();
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    // ------------------------------------------------------------------ restore

    /** Adds what is missing. Nothing already in Kept is removed or replaced. */
    public static Result restore(Context context, InputStream source, AtomicBoolean cancel, Progress progress) throws IOException {
        Result result = new Result();
        KeptStore store = KeptStore.get(context);
        try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(source))) {
            Map<String, KeptStore.Entry> byFile = readList(zip);
            int seen = 0;
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (cancel.get()) throw new CancelledException();
                // Entry names are only looked up, never used as a path.
                KeptStore.Entry e = byFile.get(entry.getName());
                if (e == null) continue;
                progress.at(seen++, byFile.size());

                long id = store.idForKey(e.key);
                if (id >= 0 && !KeepManager.isMissing(context, store.byId(id).keptUri)) {
                    result.already++;
                } else {
                    if (id >= 0) store.delete(id);
                    id = add(context, zip, e, cancel, result);
                }
                if (id >= 0) store.bringBack(id, e.item.favourite, e.album);
            }
        }
        return result;
    }

    /** @return the new row id, or -1 */
    private static long add(Context context, InputStream zip, KeptStore.Entry e, AtomicBoolean cancel, Result result) throws IOException {
        if (!KeepManager.hasRoomFor(context, 2 * e.item.sizeBytes)) {
            result.noSpace = true;
            result.failed++;
            return -1;
        }
        // Unpacked aside first: reading to the end checks the zip's checksum before anything reaches the gallery.
        File tmp = File.createTempFile("restore_", null, context.getCacheDir());
        try {
            try (OutputStream out = new FileOutputStream(tmp)) {
                copy(zip, out, cancel);
            }
            long id = KeepManager.keepRestored(context, tmp, e);
            if (id >= 0) result.done++;
            else result.failed++;
            return id;
        } finally {
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
        }
    }

    private static Map<String, KeptStore.Entry> readList(ZipInputStream zip) throws IOException {
        try {
            ZipEntry first = zip.getNextEntry();
            if (first == null || !LIST.equals(first.getName())) throw new NotABackupException(null);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = zip.read(buf)) > 0) {
                bytes.write(buf, 0, n);
                if (bytes.size() > MAX_LIST_BYTES) throw new NotABackupException(null);
            }
            JSONObject root = new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            if (root.getInt("version") > VERSION) throw new NotABackupException(null);
            JSONArray items = root.getJSONArray("items");
            Map<String, KeptStore.Entry> out = new HashMap<>();
            for (int i = 0; i < items.length(); i++) {
                JSONObject o = items.getJSONObject(i);
                StatusItem item = new StatusItem(null, o.getString("name"),
                        o.getBoolean("video") ? MediaType.VIDEO : MediaType.PHOTO, o.getLong("kept_at"), o.getLong("size"), null);
                item.keptAtMs = item.modifiedMs;
                item.durationMs = o.getLong("duration");
                item.favourite = o.getBoolean("favourite");
                out.put(o.getString("file"), new KeptStore.Entry(item, o.getString("key"), o.getInt("origin"),
                        o.getLong("source_time"), o.has("album") ? o.getString("album") : null));
            }
            return out;
        } catch (JSONException | IllegalArgumentException e) {
            throw new NotABackupException(e);
        }
    }

    private static void copy(InputStream in, OutputStream out, AtomicBoolean cancel) throws IOException {
        byte[] buf = new byte[64 * 1024];
        int n;
        while ((n = in.read(buf)) > 0) {
            if (cancel.get()) throw new CancelledException();
            out.write(buf, 0, n);
        }
    }
}

package com.softwares.bannari.whatstouch.data;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Log;
import android.webkit.MimeTypeMap;

import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.MediaType;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Keeping a status = copying it out of WhatsApp's folder before it vanishes. Copies go to
 * Pictures/Lumen and Movies/Lumen (or inside the app when "Show in phone gallery" is off).
 * The same status is never kept twice. Call from a background thread.
 */
public final class KeepManager {
    private static final String TAG = "KeepManager";

    private KeepManager() {
    }

    public static final class Result {
        public int kept;
        public int skipped;
        public int failed;
        public long bytes;
        /** Kept, but only inside the app although "Show in phone gallery" is on. */
        public int appOnly;
        /** At least one failure was because the phone is out of space. */
        public boolean noSpace;
    }

    private interface Src {
        InputStream open() throws IOException;
    }

    private static final class Saved {
        final String uri;
        final boolean inGallery;
        final long bytes;

        Saved(String uri, boolean inGallery, long bytes) {
            this.uri = uri;
            this.inGallery = inGallery;
            this.bytes = bytes;
        }
    }

    // ------------------------------------------------------------------ keep

    /** Keeps many. Already kept ones are counted as skipped, not copied again. */
    public static Result keepAll(Context context, List<StatusItem> items, int origin) {
        Result r = new Result();
        KeptStore store = KeptStore.get(context);
        boolean gallery = new LumenPrefs(context).showInGallery();
        for (StatusItem item : items) {
            if (item.kept || store.isKept(item.key())
                    || (origin == KeptStore.ORIGIN_AUTO && store.isDismissed(item.key()))) {
                r.skipped++;
                continue;
            }
            long id = keepOne(context, item, origin);
            if (id > 0) {
                r.kept++;
                r.bytes += item.sizeBytes;
                if (gallery && store.appOnlyIds().contains(id)) r.appOnly++;
            } else if (id == -2) {
                r.skipped++;
            } else {
                r.failed++;
                if (!hasRoomFor(context, item.sizeBytes)) r.noSpace = true;
            }
        }
        return r;
    }

    /** True when this copy stayed inside the app although "Show in phone gallery" is on. */
    public static boolean stayedInApp(Context context, long id) {
        return id > 0 && new LumenPrefs(context).showInGallery() && KeptStore.get(context).appOnlyIds().contains(id);
    }

    /** @return row id, -2 when it was already kept, -1 when copying failed */
    public static long keepOne(Context context, StatusItem item, int origin) {
        KeptStore store = KeptStore.get(context);
        if (store.isKept(item.key())) return -2;
        if (!hasRoomFor(context, item.sizeBytes)) return -1;
        if (item.isVideo() && item.durationMs == 0) item.durationMs = VideoClipper.durationOf(context, Uri.parse(item.uri));
        Saved saved = null;
        try {
            saved = save(context, () -> open(context, item.uri), newName(item), mimeOf(item.name, item.type), item.type == MediaType.VIDEO);
        } catch (Exception e) {
            Log.w(TAG, "keep failed for " + item.name, e);
        }
        if (saved == null) return -1;
        if (saved.bytes < item.sizeBytes) {
            // Fewer bytes than the status has: a broken copy is worse than none.
            Log.w(TAG, "short copy of " + item.name);
            discard(context, saved.uri);
            return -1;
        }
        long id;
        try {
            id = store.insert(item, saved.uri, origin, saved.inGallery, null);
        } catch (RuntimeException e) {
            // For example a full disk: don't leave a copy that nothing points to.
            Log.w(TAG, "could not record " + item.name, e);
            discard(context, saved.uri);
            return -1;
        }
        if (id < 0) {
            discard(context, saved.uri);
            return -2;
        }
        item.kept = true;
        item.keptId = id;
        item.keptUri = saved.uri;
        return id;
    }

    /** Keeps just a part of a video. Clips are separate keeps, keyed by their range. */
    public static long keepClip(Context context, StatusItem item, long startMs, long endMs, AtomicBoolean cancel) {
        String key = item.key() + "|" + startMs + "-" + endMs;
        KeptStore store = KeptStore.get(context);
        if (store.isKept(key)) return -2;
        File tmp = new File(context.getCacheDir(), "clip_" + System.nanoTime() + ".mp4");
        try {
            if (!VideoClipper.trim(context, Uri.parse(item.uri), startMs, endMs, tmp, cancel, null)) return -1;
            Saved saved = save(context, () -> new FileInputStream(tmp), "Lumen_clip_" + stamp() + ".mp4", "video/mp4", true);
            if (saved == null) return -1;
            StatusItem clip = new StatusItem(item.uri, item.name, MediaType.VIDEO, item.modifiedMs, tmp.length(), item.source);
            clip.durationMs = Math.max(0, endMs - startMs);
            return recordClip(context, clip, saved, key);
        } catch (Exception e) {
            Log.w(TAG, "keepClip failed", e);
            return -1;
        } finally {
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
        }
    }

    /** Keeps a file Lumen made itself (a Long video clip). Not tied to any status, so it has no expiry. */
    public static long keepFile(Context context, File file, String displayName, long durationMs, String key) {
        KeptStore store = KeptStore.get(context);
        if (key != null && store.isKept(key)) return -2;
        try {
            Saved saved = save(context, () -> new FileInputStream(file), displayName, "video/mp4", true);
            if (saved == null) return -1;
            StatusItem item = new StatusItem(Uri.fromFile(file).toString(), displayName, MediaType.VIDEO, System.currentTimeMillis(), file.length(), null);
            item.durationMs = durationMs;
            return recordClip(context, item, saved, key);
        } catch (Exception e) {
            Log.w(TAG, "keepFile failed", e);
            return -1;
        }
    }

    /** Keeps a file from a backup under its old date. @return row id, or -1 when it could not be saved */
    static long keepRestored(Context context, File file, KeptStore.Entry entry) {
        Saved saved;
        try {
            saved = save(context, () -> new FileInputStream(file), newName(entry.item),
                    mimeOf(entry.item.name, entry.item.type), entry.item.isVideo());
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "restore failed for " + entry.item.name, e);
            return -1;
        }
        if (saved == null) return -1;
        long id = -1;
        try {
            id = KeptStore.get(context).insertRestored(entry, saved.uri, saved.bytes, saved.inGallery);
        } catch (RuntimeException e) {
            Log.w(TAG, "could not record " + entry.item.name, e);
        }
        if (id < 0) discard(context, saved.uri);
        return id;
    }

    private static long recordClip(Context context, StatusItem item, Saved saved, String key) {
        long id;
        try {
            id = KeptStore.get(context).insert(item, saved.uri, KeptStore.ORIGIN_CLIP, saved.inGallery, key);
        } catch (RuntimeException e) {
            Log.w(TAG, "could not record " + item.name, e);
            discard(context, saved.uri);
            return -1;
        }
        if (id < 0) discard(context, saved.uri);
        return id < 0 ? -2 : id;
    }

    /** False only when the phone clearly has too little free space for a file of this size. */
    public static boolean hasRoomFor(Context context, long bytes) {
        File root = context.getExternalFilesDir(null);
        if (root == null) root = context.getFilesDir();
        if (root == null || !root.exists()) return true;
        return root.getUsableSpace() > Math.max(0, bytes) + 1024 * 1024;
    }

    // ------------------------------------------------------------------ delete

    /**
     * Removes a kept copy from the phone and from the library.
     *
     * @return false when the file could not be deleted; the entry then stays in Kept
     */
    public static synchronized boolean remove(Context context, StatusItem item) {
        if (item.keptId < 0) return false;
        KeptStore store = KeptStore.get(context);
        // The row knows where the file is now (it may have moved to the gallery since item was read).
        // Never fall back to item.uri: for a status on Today that is WhatsApp's own file.
        StatusItem row = store.byId(item.keptId);
        String uri = row != null ? row.keptUri : item.keptUri;
        // Dismiss first, so a scan running right now cannot auto-save it again.
        store.dismiss(store.keyForId(item.keptId));
        if (!discard(context, uri)) return false;
        store.delete(item.keptId);
        return true;
    }

    /** Forgets an entry whose file the system has already deleted for us. */
    public static synchronized void forget(Context context, StatusItem item) {
        if (item.keptId < 0) return;
        KeptStore store = KeptStore.get(context);
        store.dismiss(store.keyForId(item.keptId));
        store.delete(item.keptId);
    }

    /**
     * True for a save from before an upgrade to Android 11+: the file is there, but this install may no
     * longer open or delete it. Only the gallery can.
     */
    public static boolean isLocked(String uriString) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || uriString == null) return false;
        Uri uri = Uri.parse(uriString);
        if (!"file".equals(uri.getScheme()) || uri.getPath() == null) return false;
        File file = new File(uri.getPath());
        return file.exists() && !file.canRead();
    }

    /** @return true when the file is gone */
    static boolean discard(Context context, String uriString) {
        if (uriString == null) return true;
        try {
            Uri uri = Uri.parse(uriString);
            if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
                File file = new File(uri.getPath());
                if (file.exists()) {
                    if (!file.delete() && file.exists()) return false;
                } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !canReadShared(context)) {
                    return false;
                }
                // Tell the gallery, or it keeps showing a broken thumbnail.
                MediaScannerConnection.scanFile(context, new String[]{file.getAbsolutePath()}, null, null);
                return true;
            }
            if (uri.getAuthority() != null && uri.getAuthority().startsWith(context.getPackageName())) {
                File f = fileFromProviderUri(context, uri);
                return f != null && (f.delete() || !f.exists());
            }
            return context.getContentResolver().delete(uri, null, null) > 0
                    || presence(context, uriString) == Presence.MISSING;
        } catch (Exception e) {
            // Includes SecurityException for a gallery file this install does not own.
            Log.w(TAG, "delete failed " + uriString, e);
            return false;
        }
    }

    // ------------------------------------------------------------------ move

    /** Moves a copy that lives only inside the app out to the phone gallery. */
    public static synchronized boolean moveToGallery(Context context, long id) {
        KeptStore store = KeptStore.get(context);
        if (!store.appOnlyIds().contains(id)) return false;
        StatusItem row = store.byId(id);
        if (row == null || row.keptUri == null) return false;
        Uri old = Uri.parse(row.keptUri);
        File source = fileFromProviderUri(context, old);
        if (source == null || !source.isFile() || !hasRoomFor(context, source.length())) return false;
        Saved saved = null;
        try (InputStream in = new FileInputStream(source)) {
            saved = saveToGallery(context, in, source.getName(), mimeOf(source.getName(), row.type), row.isVideo());
            if (saved == null || saved.bytes != source.length()) {
                if (saved != null) discard(context, saved.uri);
                return false;
            }
            // Point the entry at the new copy before the old one goes, so there is never no copy.
            store.setLocation(id, saved.uri, true);
        } catch (Exception e) {
            Log.w(TAG, "move to gallery failed " + row.name, e);
            if (saved != null) discard(context, saved.uri);
            return false;
        }
        discard(context, row.keptUri);
        return true;
    }

    // ------------------------------------------------------------------ checks

    enum Presence {PRESENT, TRASHED, MISSING, UNKNOWN}

    /** False when the file was removed outside Lumen (for example from the gallery). */
    public static boolean exists(Context context, String uriString) {
        return presence(context, uriString) == Presence.PRESENT;
    }

    /**
     * True only when the file is positively gone. Errors and unreachable storage count as "unknown",
     * so a library entry is never forgotten because of a hiccup.
     */
    public static boolean isMissing(Context context, String uriString) {
        return presence(context, uriString) == Presence.MISSING;
    }

    static Presence presence(Context context, String uriString) {
        if (uriString == null) return Presence.MISSING;
        try {
            Uri uri = Uri.parse(uriString);
            if ("file".equals(uri.getScheme())) {
                if (uri.getPath() == null) return Presence.MISSING;
                if (new File(uri.getPath()).exists()) return Presence.PRESENT;
                // Without the permission (Android 7-9), or behind scoped storage (10+), "not there"
                // may only mean "not allowed to look".
                boolean canJudge = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && canReadShared(context)
                        && Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState());
                return canJudge ? Presence.MISSING : Presence.UNKNOWN;
            }
            if (uri.getAuthority() != null && uri.getAuthority().startsWith(context.getPackageName())) {
                File f = fileFromProviderUri(context, uri);
                if (f == null) return Presence.UNKNOWN;
                return f.exists() ? Presence.PRESENT : Presence.MISSING;
            }
            if (!Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState())) return Presence.UNKNOWN;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && MediaStore.AUTHORITY.equals(uri.getAuthority())) {
                // Files in the gallery's trash are hidden from plain queries but can be restored.
                Bundle args = new Bundle();
                args.putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE);
                try (Cursor c = context.getContentResolver().query(uri, new String[]{MediaStore.MediaColumns.IS_TRASHED}, args, null)) {
                    if (c == null) return Presence.UNKNOWN;
                    if (!c.moveToFirst()) return Presence.MISSING;
                    return c.getInt(0) == 1 ? Presence.TRASHED : Presence.PRESENT;
                }
            }
            try (Cursor c = context.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (c == null) return Presence.UNKNOWN;
                return c.moveToFirst() ? Presence.PRESENT : Presence.MISSING;
            }
        } catch (Exception e) {
            return Presence.UNKNOWN;
        }
    }

    private static boolean canReadShared(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    // ------------------------------------------------------------------ saving

    private static Saved save(Context context, Src src, String name, String mime, boolean video) throws IOException {
        if (new LumenPrefs(context).showInGallery()) {
            try (InputStream in = src.open()) {
                if (in == null) return null;
                Saved s = saveToGallery(context, in, name, mime, video);
                if (s != null) return s;
            } catch (IOException | RuntimeException e) {
                // MediaStore also throws IllegalState/IllegalArgumentException on some phones.
                Log.w(TAG, "Shared folder not writable, keeping inside the app instead", e);
            }
        }
        // "Show in phone gallery" is off, or the shared folder could not be written.
        try (InputStream in = src.open()) {
            return in == null ? null : saveToPrivate(context, in, name);
        }
    }

    private static Saved saveToGallery(Context context, InputStream in, String name, String mime, boolean video) throws IOException {
        ContentResolver resolver = context.getContentResolver();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Uri collection = video
                    ? MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    : MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, video ? Constants.GALLERY_VIDEO_RELATIVE : Constants.GALLERY_IMAGE_RELATIVE);
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri target = resolver.insert(collection, v);
            if (target == null) return null;
            try (OutputStream out = resolver.openOutputStream(target, "w")) {
                if (out == null) throw new IOException("No output stream");
                long bytes = copy(in, out);
                v.clear();
                v.put(MediaStore.MediaColumns.IS_PENDING, 0);
                resolver.update(target, v, null, null);
                return new Saved(target.toString(), true, bytes);
            } catch (IOException | RuntimeException e) {
                try {
                    resolver.delete(target, null, null);
                } catch (Exception ignored) {
                }
                throw e;
            }
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(
                video ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_PICTURES), Constants.GALLERY_DIR);
        if (!dir.exists() && !dir.mkdirs()) return null;
        File dest = new File(dir, name);
        long bytes = writeWhole(in, dest);
        MediaScannerConnection.scanFile(context, new String[]{dest.getAbsolutePath()}, new String[]{mime}, null);
        return new Saved(Uri.fromFile(dest).toString(), true, bytes);
    }

    private static Saved saveToPrivate(Context context, InputStream in, String name) throws IOException {
        File base = context.getExternalFilesDir(Constants.PRIVATE_DIR);
        if (base == null) base = new File(context.getFilesDir(), Constants.PRIVATE_DIR);
        if (!base.exists() && !base.mkdirs()) return null;
        File dest = new File(base, name);
        long bytes = writeWhole(in, dest);
        try {
            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", dest);
            return new Saved(uri.toString(), false, bytes);
        } catch (RuntimeException e) {
            //noinspection ResultOfMethodCallIgnored
            dest.delete();
            throw e;
        }
    }

    /** Writes under a temporary name first, so a half copy never carries the real one. */
    private static long writeWhole(InputStream in, File dest) throws IOException {
        File tmp = new File(dest.getPath() + ".tmp");
        boolean done = false;
        try {
            long bytes;
            try (OutputStream out = new FileOutputStream(tmp)) {
                bytes = copy(in, out);
            }
            if (!tmp.renameTo(dest)) throw new IOException("Could not rename " + tmp.getName());
            done = true;
            return bytes;
        } finally {
            //noinspection ResultOfMethodCallIgnored
            if (!done) tmp.delete();
        }
    }

    private static File fileFromProviderUri(Context context, Uri uri) {
        List<String> seg = uri.getPathSegments();
        if (seg.size() < 2) return null;
        File base = context.getExternalFilesDir(Constants.PRIVATE_DIR);
        File candidate = base == null ? null : new File(base, seg.get(seg.size() - 1));
        if (candidate != null && candidate.exists()) return candidate;
        File internal = new File(new File(context.getFilesDir(), Constants.PRIVATE_DIR), seg.get(seg.size() - 1));
        return internal.exists() ? internal : candidate;
    }

    // ------------------------------------------------------------------ helpers

    static InputStream open(Context context, String uriString) throws IOException {
        Uri uri = Uri.parse(uriString);
        if (uri.getScheme() == null) return new FileInputStream(new File(uriString));
        if ("file".equals(uri.getScheme())) return new FileInputStream(new File(uri.getPath()));
        return context.getContentResolver().openInputStream(uri);
    }

    private static long copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[64 * 1024];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            total += n;
        }
        out.flush();
        return total;
    }

    private static final AtomicInteger NAMES = new AtomicInteger();

    /** Never the same twice: outside MediaStore a second file with one name would replace the first. */
    static String stamp() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date()) + "_" + NAMES.incrementAndGet();
    }

    private static String newName(StatusItem item) {
        String ext = extensionOf(item.name);
        if (ext == null) ext = item.type == MediaType.VIDEO ? "mp4" : "jpg";
        
        return "Lumen_" + stamp() + "." + ext;
    }

    private static String extensionOf(String name) {
        int dot = name == null ? -1 : name.lastIndexOf('.');
        return dot < 0 ? null : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    static String mimeOf(String name, MediaType type) {
        String ext = extensionOf(name);
        String mime = ext == null ? null : MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        if (mime == null || (type == MediaType.VIDEO && !mime.startsWith("video/")) || (type == MediaType.PHOTO && !mime.startsWith("image/"))) {
            return type == MediaType.VIDEO ? "video/mp4" : "image/jpeg";
        }
        return mime;
    }
}

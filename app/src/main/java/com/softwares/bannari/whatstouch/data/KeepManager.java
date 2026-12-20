package com.softwares.bannari.whatstouch.data;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Log;
import android.webkit.MimeTypeMap;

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
            } else if (id == -2) {
                r.skipped++;
            } else {
                r.failed++;
            }
        }
        return r;
    }

    /** @return row id, -2 when it was already kept, -1 when copying failed */
    public static long keepOne(Context context, StatusItem item, int origin) {
        KeptStore store = KeptStore.get(context);
        if (store.isKept(item.key())) return -2;
        if (item.isVideo() && item.durationMs == 0) item.durationMs = VideoClipper.durationOf(context, Uri.parse(item.uri));
        Saved saved = null;
        try {
            saved = save(context, () -> open(context, item.uri), newName(item), mimeOf(item.name, item.type), item.type == MediaType.VIDEO);
        } catch (Exception e) {
            Log.w(TAG, "keep failed for " + item.name, e);
        }
        if (saved == null) return -1;
        long id = store.insert(item, saved.uri, origin, saved.inGallery, null);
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
            long id = store.insert(clip, saved.uri, KeptStore.ORIGIN_CLIP, saved.inGallery, key);
            if (id < 0) discard(context, saved.uri);
            return id < 0 ? -2 : id;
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
            long id = store.insert(item, saved.uri, KeptStore.ORIGIN_CLIP, saved.inGallery, key);
            if (id < 0) discard(context, saved.uri);
            return id < 0 ? -2 : id;
        } catch (Exception e) {
            Log.w(TAG, "keepFile failed", e);
            return -1;
        }
    }

    // ------------------------------------------------------------------ delete

    /** Removes a kept copy from the phone and from the library. */
    public static void remove(Context context, StatusItem item) {
        if (item.keptId < 0) return;
        KeptStore store = KeptStore.get(context);
        String uri = item.keptUri;
        if (uri == null) {
            StatusItem row = store.byId(item.keptId);
            uri = row != null ? row.keptUri : null;
        }
        // Never fall back to item.uri: for a status on Today that is WhatsApp's own file.
        discard(context, uri);
        String key = store.keyForId(item.keptId);
        if (key != null) store.dismiss(key);
        store.delete(item.keptId);
    }

    static void discard(Context context, String uriString) {
        if (uriString == null) return;
        try {
            Uri uri = Uri.parse(uriString);
            if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
                //noinspection ResultOfMethodCallIgnored
                new File(uri.getPath()).delete();
            } else if (uri.getAuthority() != null && uri.getAuthority().startsWith(context.getPackageName())) {
                File f = fileFromProviderUri(context, uri);
                if (f != null) //noinspection ResultOfMethodCallIgnored
                    f.delete();
            } else {
                context.getContentResolver().delete(uri, null, null);
            }
        } catch (SecurityException e) {
            Log.w(TAG, "Not allowed to delete " + uriString, e);
        } catch (Exception e) {
            Log.w(TAG, "delete failed " + uriString, e);
        }
    }

    // ------------------------------------------------------------------ checks

    /** False when the file was removed outside Lumen (for example from the gallery). */
    public static boolean exists(Context context, String uriString) {
        if (uriString == null) return false;
        try {
            Uri uri = Uri.parse(uriString);
            if ("file".equals(uri.getScheme())) return uri.getPath() != null && new File(uri.getPath()).exists();
            if (uri.getAuthority() != null && uri.getAuthority().startsWith(context.getPackageName())) {
                File f = fileFromProviderUri(context, uri);
                return f != null && f.exists();
            }
            try (Cursor c = context.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                return c != null && c.moveToFirst();
            }
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * True only when the file is positively gone. Errors and unreachable storage count as "unknown",
     * so a library entry is never forgotten because of a hiccup.
     */
    public static boolean isMissing(Context context, String uriString) {
        if (uriString == null) return true;
        try {
            Uri uri = Uri.parse(uriString);
            if ("file".equals(uri.getScheme())) return uri.getPath() == null || !new File(uri.getPath()).exists();
            if (uri.getAuthority() != null && uri.getAuthority().startsWith(context.getPackageName())) {
                File f = fileFromProviderUri(context, uri);
                return f != null && !f.exists();
            }
            try (Cursor c = context.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                return c != null && !c.moveToFirst();
            }
        } catch (Exception e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ saving

    private static Saved save(Context context, Src src, String name, String mime, boolean video) throws IOException {
        if (new LumenPrefs(context).showInGallery()) {
            try (InputStream in = src.open()) {
                if (in == null) return null;
                Saved s = saveToGallery(context, in, name, mime, video);
                if (s != null) return s;
            } catch (IOException | SecurityException e) {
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
        try (OutputStream out = new FileOutputStream(dest)) {
            long bytes = copy(in, out);
            MediaScannerConnection.scanFile(context, new String[]{dest.getAbsolutePath()}, new String[]{mime}, null);
            return new Saved(Uri.fromFile(dest).toString(), true, bytes);
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            dest.delete();
            throw e;
        }
    }

    private static Saved saveToPrivate(Context context, InputStream in, String name) throws IOException {
        File base = context.getExternalFilesDir(Constants.PRIVATE_DIR);
        if (base == null) base = new File(context.getFilesDir(), Constants.PRIVATE_DIR);
        if (!base.exists() && !base.mkdirs()) return null;
        File dest = new File(base, name);
        try (OutputStream out = new FileOutputStream(dest)) {
            long bytes = copy(in, out);
            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", dest);
            return new Saved(uri.toString(), false, bytes);
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            dest.delete();
            throw e;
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

    private static String stamp() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + "_" + (System.nanoTime() % 10000);
    }

    private static String newName(StatusItem item) {
        String ext = extensionOf(item.name);
        if (ext == null) ext = item.type == MediaType.VIDEO ? "mp4" : "jpg";
        if (ext.equals("gif")) ext = "mp4";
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

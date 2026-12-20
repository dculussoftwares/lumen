package com.softwares.bannari.whatstouch.data;

import static android.content.Context.MODE_PRIVATE;
import static com.softwares.bannari.whatstouch.models.Constants.WHATSAPP_URIS;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.util.Log;

import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.WhatsappType;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Reads the status folders the person connected. Nothing here throws: a failure gives an empty
 * or partial list. Call from a background thread.
 */
public final class StatusRepository {
    private static final String TAG = "StatusRepository";

    private StatusRepository() {
    }

    // ------------------------------------------------------------------ folder state

    public static boolean isInstalled(Context context, WhatsappType type) {
        String pkg = type.getPackageName();
        if (pkg == null) return false;
        try {
            context.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** True when a tree uri is stored for the type AND the app still holds a read grant for it. */
    public static boolean hasTreeAccess(Context context, WhatsappType type) {
        String stored = storedTree(context, type);
        if (stored == null) return false;
        try {
            Uri uri = Uri.parse(stored);
            for (UriPermission permission : context.getContentResolver().getPersistedUriPermissions()) {
                if (permission.getUri().equals(uri) && permission.isReadPermission()) return true;
            }
        } catch (Exception e) {
            Log.w(TAG, "hasTreeAccess failed", e);
        }
        return false;
    }

    /** A stored folder whose grant is gone: shown as "Business access reset". */
    public static boolean wasConnectedBefore(Context context, WhatsappType type) {
        return storedTree(context, type) != null && !hasTreeAccess(context, type);
    }

    public static boolean isConnected(Context context, WhatsappType type) {
        if (hasTreeAccess(context, type)) return true;
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && type != WhatsappType.DualWhatsapp
                && legacyDir(type).canRead() && legacyDir(type).isDirectory();
    }

    public static String storedTree(Context context, WhatsappType type) {
        String s = context.getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE).getString(type.toString(), null);
        return (s == null || s.isEmpty()) ? null : s;
    }

    public static void saveTree(Context context, WhatsappType type, Uri tree) {
        context.getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE).edit().putString(type.toString(), tree.toString()).apply();
    }

    /** Forget the folder and give the grant back to Android. */
    public static void disconnect(Context context, WhatsappType type) {
        String stored = storedTree(context, type);
        SharedPreferences prefs = context.getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
        prefs.edit().remove(type.toString()).apply();
        if (stored != null) {
            try {
                context.getContentResolver().releasePersistableUriPermission(Uri.parse(stored),
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION | android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception e) {
                Log.w(TAG, "release failed", e);
            }
        }
    }

    /** Document id of a picked tree, e.g. primary:Android/media/com.whatsapp/WhatsApp/Media/.Statuses */
    public static String treeDocId(Uri tree) {
        try {
            return DocumentsContract.getTreeDocumentId(tree);
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ listing

    /** Statuses of one source, soonest to vanish first. Kept flags are filled in. */
    public static List<StatusItem> load(Context context, WhatsappType type) {
        ArrayList<StatusItem> out = new ArrayList<>();
        if (context == null || type == null) return out;
        context = context.getApplicationContext();

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && type != WhatsappType.DualWhatsapp) {
            listFiles(legacyDir(type), type, out);
        }
        if (hasTreeAccess(context, type)) {
            listTree(context, Uri.parse(storedTree(context, type)), type, out);
        }
        Collections.sort(out, (a, b) -> Long.compare(a.modifiedMs, b.modifiedMs));
        KeptStore.get(context).annotate(out);
        return out;
    }

    /** Every connected source together. */
    public static List<StatusItem> loadAll(Context context) {
        ArrayList<StatusItem> all = new ArrayList<>();
        for (WhatsappType t : WhatsappType.values()) {
            if (isConnected(context, t)) all.addAll(load(context, t));
        }
        Collections.sort(all, (a, b) -> Long.compare(a.modifiedMs, b.modifiedMs));
        return all;
    }

    /** Reads the length of each video so tiles can say "0:30". Skips ones already known. */
    public static void hydrateDurations(Context context, List<StatusItem> items) {
        for (StatusItem item : items) {
            if (!item.isVideo() || item.durationMs > 0) continue;
            Long cached = DURATIONS.get(item.uri);
            if (cached == null) {
                cached = VideoClipper.durationOf(context, Uri.parse(item.uri));
                DURATIONS.put(item.uri, cached);
            }
            item.durationMs = cached;
        }
    }

    private static final java.util.Map<String, Long> DURATIONS = new java.util.concurrent.ConcurrentHashMap<>();

    private static File legacyDir(WhatsappType type) {
        return new File(type.getOldStatusUriPath());
    }

    private static void listFiles(File dir, WhatsappType type, List<StatusItem> out) {
        try {
            File[] files = dir.listFiles();
            if (files == null) return;
            for (File f : files) {
                if (!f.isFile()) continue;
                MediaType mt = typeOf(f.getName(), null);
                if (mt == null) continue;
                out.add(new StatusItem(Uri.fromFile(f).toString(), f.getName(), mt, f.lastModified(), f.length(), type));
            }
        } catch (Exception e) {
            Log.w(TAG, "legacy listing failed", e);
        }
    }

    private static void listTree(Context context, Uri tree, WhatsappType type, List<StatusItem> out) {
        Cursor c = null;
        try {
            String docId = DocumentsContract.getTreeDocumentId(tree);
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId);
            ContentResolver cr = context.getContentResolver();
            c = cr.query(children, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                    DocumentsContract.Document.COLUMN_SIZE,
                    DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null);
            if (c == null) return;
            while (c.moveToNext()) {
                String id = c.getString(0);
                String name = c.getString(1);
                long modified = c.isNull(2) ? 0L : c.getLong(2);
                long size = c.isNull(3) ? 0L : c.getLong(3);
                String mime = c.getString(4);
                MediaType mt = typeOf(name, mime);
                if (mt == null) continue;
                Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, id);
                out.add(new StatusItem(doc.toString(), name, mt, modified, size, type));
            }
        } catch (Exception e) {
            Log.w(TAG, "SAF listing failed", e);
        } finally {
            if (c != null) c.close();
        }
    }

    /** Photo, video, or null for anything that is not a status (".nomedia", thumbnails). */
    static MediaType typeOf(String name, String mime) {
        if (name == null) return null;
        String n = name.toLowerCase(Locale.ROOT);
        if (n.startsWith(".")) return null;
        if (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp")) return MediaType.PHOTO;
        if (n.endsWith(".mp4") || n.endsWith(".avi") || n.endsWith(".mkv") || n.endsWith(".gif") || n.endsWith(".3gp")) return MediaType.VIDEO;
        if (mime != null) {
            if (mime.startsWith("image/")) return MediaType.PHOTO;
            if (mime.startsWith("video/")) return MediaType.VIDEO;
        }
        return null;
    }
}

package com.softwares.bannari.whatstouch.data;

import android.Manifest;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;

import androidx.core.content.ContextCompat;

import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.MediaType;

import java.io.File;
import java.util.Locale;

/**
 * Statuses saved by earlier versions (Pictures/WhatsTouch, Movies/WhatsTouch/VideoStatus) become
 * part of Kept once, so nobody loses their library in the redesign.
 */
public final class LegacyImporter {
    private static final String TAG = "LegacyImporter";
    /** 1.1.48 on Android 11+ named its folder after the translated app name. */
    private static final String[] OLD_FOLDERS = {Constants.APP_NAME, "வாட்ஸ் டச்"};

    private LegacyImporter() {
    }

    public static void importOnce(Context context) {
        LumenPrefs prefs = new LumenPrefs(context);
        if (prefs.legacyImported()) return;
        try {
            boolean read = true;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                for (String folder : OLD_FOLDERS) {
                    read &= importCollection(context, MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                            "Pictures/" + folder + "/%", MediaType.PHOTO);
                    read &= importCollection(context, MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                            "Movies/" + folder + "/%", MediaType.VIDEO);
                }
            }
            // Android 10 and older saved to /sdcard/WhatsTouch. Without the permission the folder
            // looks empty or absent, so that must not count as "done".
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                read &= ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE)
                        == PackageManager.PERMISSION_GRANTED
                        && importFolder(context, new File(Constants.OLD_STATUS_SAVING_PATH));
            }
            // Android 9 and older: cut videos had their own folder. Newer versions find it through MediaStore above.
            if (read && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                read = importFolder(context, new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_MOVIES), Constants.APP_NAME + "/SlicedVideos"));
            }
            // Only done once the old saves could really be read; otherwise try again next time
            // (for example before the storage permission has been answered).
            if (read) prefs.setLegacyImported();
        } catch (Exception e) {
            Log.w(TAG, "legacy import failed", e);
        }
    }

    private static boolean importCollection(Context context, Uri collection, String relativeLike, MediaType type) {
        String[] projection = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DATE_ADDED};
        try (Cursor c = context.getContentResolver().query(collection, projection,
                MediaStore.MediaColumns.RELATIVE_PATH + " LIKE ?", new String[]{relativeLike}, null)) {
            if (c == null) return false;
            KeptStore store = KeptStore.get(context);
            while (c.moveToNext()) {
                Uri uri = ContentUris.withAppendedId(collection, c.getLong(0));
                StatusItem item = new StatusItem(uri.toString(), c.getString(1), type, c.getLong(3) * 1000L, c.getLong(2), null);
                store.insert(item, uri.toString(), KeptStore.ORIGIN_LEGACY, true, "legacy:" + uri);
            }
            return true;
        }
    }

    private static boolean importFolder(Context context, File dir) {
        if (!dir.exists()) return true;
        File[] files = dir.listFiles();
        if (files == null) return false;
        KeptStore store = KeptStore.get(context);
        for (File f : files) {
            if (!f.isFile()) continue;
            String n = f.getName().toLowerCase(Locale.ROOT);
            MediaType type = n.endsWith(".mp4") ? MediaType.VIDEO : (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png")) ? MediaType.PHOTO : null;
            if (type == null) continue;
            Uri uri = Uri.fromFile(f);
            StatusItem item = new StatusItem(uri.toString(), f.getName(), type, f.lastModified(), f.length(), null);
            store.insert(item, uri.toString(), KeptStore.ORIGIN_LEGACY, true, "legacy:" + uri);
        }
        return true;
    }
}

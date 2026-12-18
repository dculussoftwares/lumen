package com.softwares.bannari.whatstouch.utils;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.util.Log;
import android.webkit.MimeTypeMap;

import androidx.documentfile.provider.DocumentFile;

import com.softwares.bannari.whatstouch.models.Constants;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Locale;

/**
 * Saving statuses to the gallery and deleting them again. Nothing in here throws: failures are
 * logged and the operation is skipped so one bad item can't kill a whole batch / the service.
 */
public class FileUtils {
    private static final String TAG = "FileUtils";

    /** Relative folder names under Pictures/ and Movies/. Must match Constants.NEW_SAVED_STATUS_*. */
    private static final String IMAGE_RELATIVE_PATH = android.os.Environment.DIRECTORY_PICTURES + File.separator + Constants.APP_NAME;
    private static final String VIDEO_RELATIVE_PATH = android.os.Environment.DIRECTORY_MOVIES + File.separator + Constants.APP_NAME + File.separator + "VideoStatus";

    public static void addToGallery(String uriPath, Context context) {
        if (uriPath == null || context == null) return;
        try {
            Uri uri = Uri.parse(uriPath);
            if (uri.getScheme() == null) {
                uri = Uri.fromFile(new File(uriPath));
            }
            String type = resolveMimeType(context, uri);
            if (type != null && type.startsWith("video/")) {
                addVideoToGallery(uri, context);
            } else {
                addImageToGallery(uri, context);
            }
        } catch (Exception e) {
            Log.e(TAG, "addToGallery failed for " + uriPath, e);
        }
    }

    public static void addVideoToGallery(Uri uri, Context context) {
        String name = displayNameOf(uri);
        if (!name.contains(".")) name = name + ".mp4";
        String mime = resolveMimeType(context, uri);
        if (mime == null || !mime.startsWith("video/")) mime = "video/mp4";
        saveToGallery(uri, context, name, mime, true);
    }

    public static void addImageToGallery(Uri uri, Context context) {
        String mime = resolveMimeType(context, uri);
        if (mime == null || !mime.startsWith("image/")) mime = "image/jpeg";
        String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
        if (ext == null) ext = "jpg";
        saveToGallery(uri, context, System.currentTimeMillis() + "." + ext, mime, false);
    }

    private static void saveToGallery(Uri source, Context context, String displayName, String mime, boolean video) {
        ContentResolver resolver = context.getContentResolver();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Uri collection = video
                    ? MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    : MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, displayName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, video ? VIDEO_RELATIVE_PATH : IMAGE_RELATIVE_PATH);
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri target = null;
            try {
                target = resolver.insert(collection, values);
                if (target == null) {
                    Log.e(TAG, "MediaStore insert returned null");
                    return;
                }
                try (InputStream in = resolver.openInputStream(source);
                     OutputStream out = resolver.openOutputStream(target, "w")) {
                    if (in == null || out == null) throw new IOException("Unable to open streams");
                    copy(in, out);
                }
                values.clear();
                values.put(MediaStore.MediaColumns.IS_PENDING, 0);
                resolver.update(target, values, null, null);
            } catch (Exception e) {
                Log.e(TAG, "Saving to MediaStore failed", e);
                if (target != null) {
                    try {
                        resolver.delete(target, null, null);
                    } catch (Exception ignored) {
                    }
                }
            }
        } else {
            File dir = new File(Constants.OLD_STATUS_SAVING_PATH);
            if (!dir.exists() && !dir.mkdirs()) {
                Log.e(TAG, "Unable to create " + dir);
                return;
            }
            File dest = new File(dir, displayName);
            try (InputStream in = resolver.openInputStream(source);
                 OutputStream out = new FileOutputStream(dest)) {
                if (in == null) throw new IOException("Unable to open source");
                copy(in, out);
                MediaScannerConnection.scanFile(context, new String[]{dest.getAbsolutePath()}, new String[]{mime}, null);
            } catch (Exception e) {
                Log.e(TAG, "Saving to legacy storage failed", e);
                //noinspection ResultOfMethodCallIgnored
                dest.delete();
            }
        }
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[16 * 1024];
        int len;
        while ((len = in.read(buf)) > 0) {
            out.write(buf, 0, len);
        }
        out.flush();
    }

    private static String displayNameOf(Uri uri) {
        String path = uri.getLastPathSegment();
        if (path == null) path = uri.getPath();
        if (path == null) return System.currentTimeMillis() + ".mp4";
        int slash = path.lastIndexOf('/');
        String name = slash >= 0 ? path.substring(slash + 1) : path;
        int colon = name.lastIndexOf(':');
        if (colon >= 0) name = name.substring(colon + 1);
        return name.isEmpty() ? System.currentTimeMillis() + ".mp4" : name;
    }

    private static String resolveMimeType(Context context, Uri uri) {
        String type = null;
        try {
            type = context.getContentResolver().getType(uri);
        } catch (Exception ignored) {
        }
        if (type == null || type.equals("application/octet-stream")) {
            String name = displayNameOf(uri).toLowerCase(Locale.ROOT);
            int dot = name.lastIndexOf('.');
            if (dot >= 0) {
                String guessed = MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substring(dot + 1));
                if (guessed != null) type = guessed;
            }
        }
        return type;
    }

    public static void deleteAssetsInGallery(String uriPath, Context context) {
        if (uriPath == null || context == null) return;
        Log.i(TAG, "delete " + uriPath);
        try {
            Uri uri = Uri.parse(uriPath);
            String scheme = uri.getScheme();
            if ("content".equals(scheme)) {
                if (DocumentsContract.isDocumentUri(context, uri) || uri.getPath() != null && uri.getPath().contains("/document/")) {
                    DocumentFile srcDoc = DocumentFile.fromSingleUri(context, uri);
                    if (srcDoc != null) {
                        srcDoc.delete();
                    }
                } else {
                    context.getContentResolver().delete(uri, null, null);
                }
            } else if ("file".equals(scheme) && uri.getPath() != null) {
                File target = new File(uri.getPath());
                deleteFileOrFolder(context, target);
            } else if (scheme == null) {
                deleteFileOrFolder(context, new File(uriPath));
            }
        } catch (SecurityException e) {
            // Not our file (e.g. media owned by a previous install) -> needs user consent; skip.
            Log.w(TAG, "Not allowed to delete " + uriPath, e);
        } catch (Exception e) {
            Log.e(TAG, "delete failed for " + uriPath, e);
        }
    }

    private static void deleteFileOrFolder(Context context, File target) {
        if (target.isDirectory()) {
            File[] children = target.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteFileOrFolder(context, child);
                }
            }
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            return;
        }
        String path = target.getAbsolutePath();
        boolean deleted = target.delete();
        if (!deleted) {
            // Fall back to MediaStore (works for media this app inserted on Q+).
            deleteFileFromMediaStore(context, path);
        } else {
            MediaScannerConnection.scanFile(context, new String[]{path}, null, null);
        }
    }

    public static void deleteFileFromMediaStore(Context context, String fileFullPath) {
        if (fileFullPath == null) return;
        File file = new File(fileFullPath);

        ArrayList<String> paths = new ArrayList<>();
        try {
            paths.add(file.getAbsolutePath());
            String canonical = file.getCanonicalPath();
            if (!canonical.equalsIgnoreCase(paths.get(0))) paths.add(canonical);
        } catch (Exception ex) {
            // keep whatever we have
        }
        if (paths.isEmpty()) return;

        ContentResolver resolver = context.getContentResolver();
        Uri uri = MediaStore.Files.getContentUri("external");
        for (String path : paths) {
            try {
                resolver.delete(uri, MediaStore.Files.FileColumns.DATA + "=?", new String[]{path});
            } catch (SecurityException e) {
                Log.w(TAG, "MediaStore delete not permitted for " + path, e);
            } catch (Exception e) {
                Log.w(TAG, "MediaStore delete failed for " + path, e);
            }
        }
    }

}

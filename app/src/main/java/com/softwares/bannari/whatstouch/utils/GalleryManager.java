package com.softwares.bannari.whatstouch.utils;


import static android.content.Context.MODE_PRIVATE;
import static com.softwares.bannari.whatstouch.models.Constants.NEW_SAVED_STATUS_IMAGES_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.NEW_SAVED_STATUS_VIDEO_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.OLD_STATUS_SAVING_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.WHATSAPP_URIS;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.documentfile.provider.DocumentFile;

import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.WhatsappType;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads WhatsApp statuses (legacy file path and/or SAF tree) and the app's own saved statuses.
 * Every method is null-safe and never throws: failures yield an empty / partial list.
 */
public class GalleryManager {
    private static final String TAG = "GalleryManager";

    private static final int FILTER_PHOTO = 1;
    private static final int FILTER_VIDEO = 2;
    private static final int FILTER_ALL = FILTER_PHOTO | FILTER_VIDEO;

    // ---------------------------------------------------------------- SAF access helpers

    /** True when a tree URI is stored for the type AND the app still holds a persisted read grant for it. */
    public static boolean hasStatusAccess(Context context, WhatsappType type) {
        try {
            String uriString = context.getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE).getString(type.toString(), null);
            if (uriString == null || uriString.isEmpty()) return false;
            Uri uri = Uri.parse(uriString);
            for (UriPermission permission : context.getContentResolver().getPersistedUriPermissions()) {
                if (permission.getUri().equals(uri) && permission.isReadPermission()) {
                    return true;
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "hasStatusAccess failed", e);
        }
        return false;
    }

    public static void clearStatusAccess(Context context, WhatsappType type) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
            if (prefs.contains(type.toString())) {
                prefs.edit().remove(type.toString()).apply();
            }
        } catch (Exception e) {
            Log.w(TAG, "clearStatusAccess failed", e);
        }
    }

    // ---------------------------------------------------------------- WhatsApp statuses

    public static ArrayList<MediaModel> getStatus(WhatsappType whatsupType, Context context) {
        return loadWhatsappStatus(whatsupType, context, FILTER_ALL);
    }

    public static ArrayList<MediaModel> getPhotoStatus(WhatsappType whatsupType, Context context) {
        return loadWhatsappStatus(whatsupType, context, FILTER_PHOTO);
    }

    public static ArrayList<MediaModel> getVedioStatus(WhatsappType whatsupType, Context context) {
        return loadWhatsappStatus(whatsupType, context, FILTER_VIDEO);
    }

    private static ArrayList<MediaModel> loadWhatsappStatus(WhatsappType whatsupType, Context context, int filter) {
        ArrayList<MediaModel> list = new ArrayList<>();
        if (whatsupType == null || context == null) return list;

        // Legacy direct file access (only works before scoped storage is enforced).
        try {
            addFilesFromDirectory(new File(whatsupType.getOldStatusUriPath()), filter, true, list);
        } catch (Exception e) {
            Log.w(TAG, "legacy listing failed", e);
        }

        // SAF tree granted by the user.
        try {
            String uriString = context.getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE).getString(whatsupType.toString(), null);
            if (uriString != null && !uriString.isEmpty() && hasStatusAccess(context, whatsupType)) {
                DocumentFile docFile = DocumentFile.fromTreeUri(context, Uri.parse(uriString));
                if (docFile != null && docFile.exists()) {
                    for (DocumentFile file : docFile.listFiles()) {
                        MediaType type = typeOf(file.getName(), filter);
                        if (type == null) continue;
                        MediaModel model = new MediaModel(file.getUri().getPath());
                        model.mediaType = type;
                        model.setUriPath(file.getUri().toString());
                        model.index = list.size();
                        list.add(model);
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "SAF listing failed", e);
        }
        return list;
    }

    // ---------------------------------------------------------------- saved statuses

    public static ArrayList getSavedAllStatus() {
        return loadSaved(FILTER_ALL);
    }

    public static ArrayList getSavedPhotoStatus() {
        return loadSaved(FILTER_PHOTO);
    }

    public static ArrayList getSavedVideoStatus() {
        return loadSaved(FILTER_VIDEO);
    }

    private static ArrayList<MediaModel> loadSaved(int filter) {
        ArrayList<MediaModel> list = new ArrayList<>();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // On API 29 the rest of the app still takes the "legacy path" branches, so keep it populated there.
                boolean legacy = Build.VERSION.SDK_INT == Build.VERSION_CODES.Q;
                if ((filter & FILTER_PHOTO) != 0) {
                    addFilesFromDirectory(new File(NEW_SAVED_STATUS_IMAGES_PATH), FILTER_PHOTO, legacy, list);
                }
                if ((filter & FILTER_VIDEO) != 0) {
                    addFilesFromDirectory(new File(NEW_SAVED_STATUS_VIDEO_PATH), FILTER_VIDEO, legacy, list);
                }
            } else {
                addFilesFromDirectory(new File(OLD_STATUS_SAVING_PATH), filter, true, list);
            }
        } catch (Exception e) {
            Log.w(TAG, "saved listing failed", e);
        }
        return list;
    }

    // ---------------------------------------------------------------- helpers

    private static void addFilesFromDirectory(File dir, int filter, boolean setLegacyPath, List<MediaModel> out) {
        if (dir == null || !dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (!file.isFile()) continue;
            MediaType type = typeOf(file.getName(), filter);
            if (type == null) continue;
            MediaModel model = new MediaModel();
            model.mediaType = type;
            if (setLegacyPath) {
                model.setLegacyPath(file.getAbsolutePath());
            }
            model.setUriPath(DocumentFile.fromFile(file).getUri().toString());
            model.index = out.size();
            out.add(model);
        }
    }

    /** Returns the media type for a file name if it matches the filter, otherwise null. */
    private static MediaType typeOf(String name, int filter) {
        if (name == null) return null;
        String n = name.toLowerCase(Locale.ROOT);
        if ((filter & FILTER_PHOTO) != 0 && (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png"))) {
            return MediaType.PHOTO;
        }
        if ((filter & FILTER_VIDEO) != 0 && (n.endsWith(".mp4") || n.endsWith(".avi") || n.endsWith(".mkv") || n.endsWith(".gif"))) {
            return MediaType.VIDEO;
        }
        return null;
    }
}

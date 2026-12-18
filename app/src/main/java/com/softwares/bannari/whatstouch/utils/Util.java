package com.softwares.bannari.whatstouch.utils;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.util.Log;

import androidx.core.content.FileProvider;

import com.softwares.bannari.whatstouch.R;

import org.apache.commons.io.comparator.LastModifiedFileComparator;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class Util {
    static final String IMAGE_EXTENSION_JPG = "jpg";
    static final String IMAGE_EXTENSION_PNG = "png";

    public String StringJoin(List<String> stringList, String delimeter) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < stringList.size(); i++) {
            sb.append(stringList.get(i));
            if (i != stringList.size() - 1) {
                sb.append(delimeter);
            }
        }

        return sb.toString();
    }

    public static void shareMultipleFiles(String path, Activity activity) {
        if (path == null || activity == null) return;
        File folder = new File(path);
        final File[] sortedByDate = folder.listFiles();
        if (sortedByDate == null || sortedByDate.length == 0) {
            return;
        }

        Arrays.sort(sortedByDate, LastModifiedFileComparator.LASTMODIFIED_COMPARATOR);
        ArrayList<Uri> uris = new ArrayList<>();
        for (File file : sortedByDate) {
            Uri uri = toShareableUri(activity, Uri.fromFile(file));
            if (uri != null) uris.add(uri);
        }
        startShareIntent(activity, uris);
    }

    public static void shareMultipleWithPath(List<String> files, Activity activity) {
        if (files == null || files.size() == 0 || activity == null) {
            return;
        }
        ArrayList<Uri> uris = new ArrayList<>();
        for (String file : files) {
            if (file == null) continue;
            Uri uri = Uri.parse(file);
            if (uri.getScheme() == null) {
                uri = Uri.fromFile(new File(file));
            }
            uri = toShareableUri(activity, uri);
            if (uri != null) uris.add(uri);
        }
        startShareIntent(activity, uris);
    }

    /**
     * file:// URIs must never leave the app on API 24+ (FileUriExposedException / unreadable on
     * scoped storage), so they are mapped to our FileProvider. content:// URIs are passed through.
     */
    public static Uri toShareableUri(Context context, Uri uri) {
        if (uri == null) return null;
        if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
            try {
                return FileProvider.getUriForFile(context, context.getPackageName() + ".provider", new File(uri.getPath()));
            } catch (IllegalArgumentException e) {
                Log.w("Util", "File is outside FileProvider paths: " + uri, e);
                return null;
            }
        }
        return uri;
    }

    private static void startShareIntent(Activity activity, ArrayList<Uri> uris) {
        if (uris.isEmpty()) return;
        final Intent intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
        intent.setType("*/*");
        intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ClipData clipData = ClipData.newRawUri("", uris.get(0));
        for (int i = 1; i < uris.size(); i++) {
            clipData.addItem(new ClipData.Item(uris.get(i)));
        }
        intent.setClipData(clipData);
        try {
            activity.startActivity(Intent.createChooser(intent, activity.getResources().getString(R.string.share_to)));
        } catch (ActivityNotFoundException e) {
            Log.w("Util", "No activity to share with", e);
        }
    }

    public static void shareText(Activity activity, String shareBody) {
        if (activity == null) return;
        Intent intent = new Intent(Intent.ACTION_SEND);

        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, shareBody);

        try {
            activity.startActivity(Intent.createChooser(intent, activity.getResources().getString(R.string.share_to)));
        } catch (ActivityNotFoundException e) {
            Log.w("Util", "No activity to share with", e);
        }
    }

    public static void openBrowser(String url, Context context) {
        if (url == null || context == null) return;
        if (!url.startsWith("http://") && !url.startsWith("https://"))
            url = "https://" + url;
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setData(Uri.parse(url));
        if (!(context instanceof Activity)) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        try {
            context.startActivity(i);
        } catch (ActivityNotFoundException e) {
            Log.w("Util", "No browser available", e);
        }
    }


    public static String getImageExtension(Bitmap.CompressFormat format) {

        switch (format) {
            case PNG: {
                return IMAGE_EXTENSION_PNG;
            }
            case JPEG: {
                return IMAGE_EXTENSION_JPG;
            }
            default:
                return IMAGE_EXTENSION_JPG;

        }
    }

    public static Bitmap.CompressFormat getImageFormat(String type) {
        if (type == null) {
            return Bitmap.CompressFormat.JPEG;
        }
        String t = type.toLowerCase(java.util.Locale.ROOT);
        if (t.equals("png") || t.equals("image/png")) {
            return Bitmap.CompressFormat.PNG;
        } else if (t.equals("webp") || t.equals("image/webp")) {
            return Bitmap.CompressFormat.WEBP;
        }
        return Bitmap.CompressFormat.JPEG;
    }

    public static void deleteRecursive(File fileOrDirectory) {
        if (fileOrDirectory == null) return;
        if (fileOrDirectory.isDirectory()) {
            File[] children = fileOrDirectory.listFiles();
            if (children != null) {
                for (File child : children)
                    deleteRecursive(child);
            }
        }

        fileOrDirectory.delete();
    }
}

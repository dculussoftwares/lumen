package com.softwares.bannari.whatstouch.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.StrictMode;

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

        File folder = new File(path);
        final File[] sortedByDate = folder.listFiles();
        if (Objects.requireNonNull(sortedByDate).length == 0) {
            return;
        }

        Arrays.sort(sortedByDate, LastModifiedFileComparator.LASTMODIFIED_COMPARATOR);
        shareMultiple(Arrays.asList(sortedByDate), activity);
    }

    private static void shareMultiple(List<File> files, Activity activity) {
        StrictMode.VmPolicy.Builder builder = new StrictMode.VmPolicy.Builder();
        StrictMode.setVmPolicy(builder.build());

        ArrayList<Uri> uris = new ArrayList<>();
        for (File file : files) {
            uris.add(Uri.fromFile(file));
        }
        startShareIntent(activity, uris);
    }

    public static void shareMultipleWithPath(List<String> files, Activity activity) {
        StrictMode.VmPolicy.Builder builder = new StrictMode.VmPolicy.Builder();
        StrictMode.setVmPolicy(builder.build());

        if (files.size() == 0) {
            return;
        }
        ArrayList<Uri> uris = new ArrayList<>();
        for (String file : files) {
            uris.add(Uri.parse(file));
        }
        startShareIntent(activity, uris);
    }

    private static void startShareIntent(Activity activity, ArrayList<Uri> uris) {
        final Intent intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
        intent.setType("video/*");
        intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        activity.startActivity(Intent.createChooser(intent, activity.getResources().getString(R.string.share_to)));
    }

    public static void shareText(Activity activity, String shareBody) {

        Intent intent = new Intent(Intent.ACTION_SEND);

        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, shareBody);

        activity.startActivity(Intent.createChooser(intent, activity.getResources().getString(R.string.share_to)));
    }

    public static void openBrowser(String url, Context context) {
        if (!url.startsWith("http://") && !url.startsWith("https://"))
            url = "http://" + url;
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setData(Uri.parse(url));
        context.startActivity(i);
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


        if (type.equals(Bitmap.CompressFormat.PNG.name())) {
            return Bitmap.CompressFormat.PNG;
        } else if (type.equals(Bitmap.CompressFormat.JPEG.name())) {
            return Bitmap.CompressFormat.JPEG;
        } else if (type.equals(Bitmap.CompressFormat.WEBP.name())) {
            return Bitmap.CompressFormat.WEBP;
        } else {
            return Bitmap.CompressFormat.JPEG;
        }


    }

    public static void deleteRecursive(File fileOrDirectory) {
        if (fileOrDirectory.isDirectory())
            for (File child : Objects.requireNonNull(fileOrDirectory.listFiles()))
                deleteRecursive(child);

        fileOrDirectory.delete();
    }
}

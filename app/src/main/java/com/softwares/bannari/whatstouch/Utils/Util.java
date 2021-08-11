package com.softwares.bannari.whatstouch.Utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.StrictMode;
import android.util.Log;

import com.softwares.bannari.whatstouch.R;

import org.apache.commons.io.comparator.LastModifiedFileComparator;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Util {

    private static final String PREFERENCES_FILE = "whatstouch_settings";
    static final String IMAGE_EXTENSION_JPG = "jpg";
    static final String IMAGE_EXTENSION_PNG = "png";

    public static void shareMultipleFiles(String path, Activity activity) {

        File folder = new File(path);
        final File[] sortedByDate = folder.listFiles();
        if (sortedByDate.length == 0) {
            return;
        }

//        if (sortedByDate != null && sortedByDate.length > 1) {
//            Arrays.sort(sortedByDate, (object1, object2) -> (int) (Math.min( object2.lastModified(),object1.lastModified())));
//        }
        assert sortedByDate != null;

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
//        intent.putExtra(android.content.Intent.EXTRA_SUBJECT, "subject");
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

    public static void deleteFiles(File fileOrDirectory) {
        if (fileOrDirectory.exists()) {
            fileOrDirectory.delete();
        }
    }

    public static String readSharedSetting(Context ctx, String settingName, String defaultValue) {
        SharedPreferences sharedPref = ctx.getSharedPreferences(PREFERENCES_FILE, Context.MODE_PRIVATE);
        return sharedPref.getString(settingName, defaultValue);
    }

    public static void saveSharedSetting(Context ctx, String settingName, String settingValue) {
        SharedPreferences sharedPref = ctx.getSharedPreferences(PREFERENCES_FILE, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.putString(settingName, settingValue);
        editor.apply();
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
            for (File child : fileOrDirectory.listFiles())
                deleteRecursive(child);

        fileOrDirectory.delete();
    }
}

package com.softwares.bannari.whatstouch.utils;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import java.io.File;

public class Util {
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

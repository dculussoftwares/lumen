package com.softwares.bannari.whatstouch.Utils;

import static com.softwares.bannari.whatstouch.Utils.Util.getImageExtension;
import static com.softwares.bannari.whatstouch.Utils.Util.getImageFormat;
import static com.softwares.bannari.whatstouch.models.Constants.NEW_SAVED_STATUS_IMAGES_PATH;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.util.Log;

import androidx.annotation.RequiresApi;
import androidx.documentfile.provider.DocumentFile;

import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;

public class FileUtils {
    private static final String TAG = "FileUtils";

    public static void addToGallery(String uriPath, Context context) {
        Log.i("siva", uriPath);
        Uri uri = (Uri.parse(uriPath));
        String type = context.getContentResolver().getType(uri);
        if (!type.equals("video/mp4")) {
            FileUtils.addImageToGallery(uri, context);
        } else {
            FileUtils.addVideoToGallery(Uri.parse(uriPath), context);

        }
    }

    public static void addVideoToGallery(Uri uri, Context context) {
        File videoFile = new File(uri.getPath());
        Uri uriSavedVideo;
        File createdvideo = null;
        ContentResolver resolver = context.getContentResolver();
//        DocumentFileUtils.copyFileTo(DocumentFile.fromFile(videoFile),getApplicationContext(), new MediaFile());

        String path = videoFile.getAbsolutePath();
        String videoFileName = path.substring(path.lastIndexOf("/") + 1);
        ContentValues valuesvideos;
        valuesvideos = new ContentValues();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            File fx = new File(Environment.DIRECTORY_MOVIES, context.getString(R.string.app_name) + File.separator + "VideoStatus");
            Log.i(TAG, "addVideoToGallery: " + fx.toString());
            valuesvideos.put(MediaStore.Video.Media.RELATIVE_PATH, fx.toString());
            valuesvideos.put(MediaStore.Video.Media.TITLE, videoFileName);
            valuesvideos.put(MediaStore.Video.Media.DISPLAY_NAME, videoFileName);
            valuesvideos.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            valuesvideos.put(MediaStore.Video.Media.DATE_ADDED, System.currentTimeMillis() / 1000);
            Uri collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            uriSavedVideo = resolver.insert(collection, valuesvideos);
        } else {
            String directory = Environment.getExternalStorageDirectory().getAbsolutePath() + File.separator + Environment.DIRECTORY_MOVIES + File.separator + context.getString(R.string.app_name);
            createdvideo = new File(directory, videoFileName);
            valuesvideos.put(MediaStore.Video.Media.TITLE, videoFileName);
            valuesvideos.put(MediaStore.Video.Media.DISPLAY_NAME, videoFileName);
            valuesvideos.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            valuesvideos.put(MediaStore.Video.Media.DATE_ADDED, System.currentTimeMillis() / 1000);
            valuesvideos.put(MediaStore.Video.Media.DATA, createdvideo.getAbsolutePath());
            uriSavedVideo = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, valuesvideos);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            valuesvideos.put(MediaStore.Video.Media.DATE_TAKEN, System.currentTimeMillis());
            valuesvideos.put(MediaStore.Video.Media.IS_PENDING, 1);
        }

        ParcelFileDescriptor pfd;
        try {
            pfd = resolver.openFileDescriptor(uriSavedVideo, "w");
            FileOutputStream out = new FileOutputStream(pfd.getFileDescriptor());
//            FileInputStream in = new FileInputStream(videoFile);
            InputStream in = context.getContentResolver().openInputStream(uri);
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            out.close();
            in.close();
            pfd.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            valuesvideos.clear();
            valuesvideos.put(MediaStore.Video.Media.IS_PENDING, 0);
            resolver.update(uriSavedVideo, valuesvideos, null, null);
        }
    }


    public static void addImageToGallery(Uri uri, Context context) {
        String type = context.getContentResolver().getType(uri);

        Bitmap.CompressFormat format = getImageFormat(type);

        try {
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(context.getContentResolver(), uri);
            Uri collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);

            File imageFolder = new File(Environment.DIRECTORY_PICTURES, context.getString(R.string.app_name));

            long date = System.currentTimeMillis();
            String extension = getImageExtension(format);

            Log.i("Omm", "saveImage: " + imageFolder.toString());
            ContentValues newImage = new ContentValues();


            newImage.put(MediaStore.Images.Media.DISPLAY_NAME, date + "." + extension);
            newImage.put(MediaStore.MediaColumns.MIME_TYPE, "image/" + extension);
            newImage.put(MediaStore.MediaColumns.DATE_ADDED, date);
            newImage.put(MediaStore.MediaColumns.DATE_MODIFIED, date);
            newImage.put(MediaStore.MediaColumns.SIZE, bitmap.getByteCount());
            newImage.put(MediaStore.MediaColumns.WIDTH, bitmap.getWidth());
            newImage.put(MediaStore.MediaColumns.HEIGHT, bitmap.getHeight());
            newImage.put(MediaStore.MediaColumns.RELATIVE_PATH, imageFolder.toString());
            newImage.put(MediaStore.Images.Media.IS_PENDING, 1);

            Uri newImageUri = context.getContentResolver().insert(collection, newImage);

            final OutputStream outputStream = context.getContentResolver().openOutputStream(newImageUri, "w");
            bitmap.compress(format, 100, outputStream);
            newImage.clear();
            newImage.put(MediaStore.Images.Media.IS_PENDING, 0);
            context.getContentResolver().update(newImageUri, newImage, null, null);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void deleteAssetsInGallery(String uriPath, Context context) {
        Log.i(TAG, "sivaUriPath *" + uriPath);
        if (uriPath.startsWith("content")) {
            DocumentFile srcDoc = DocumentFile.fromSingleUri(context, Uri.parse(uriPath));
            srcDoc.delete();
        } else if (uriPath.startsWith("file")) {
            final String absolutePath = new File(Uri.parse(uriPath).getPath()).getAbsolutePath();
            deleteFileFromMediaStore(context, absolutePath);
        }

    }


    public static boolean deleteFileFromMediaStore(
            Context context, String fileFullPath) {
        File file = new File(fileFullPath);

        String absolutePath, canonicalPath;
        try {
            absolutePath = file.getAbsolutePath();
        } catch (Exception ex) {
            absolutePath = null;
        }
        try {
            canonicalPath = file.getCanonicalPath();
        } catch (Exception ex) {
            canonicalPath = null;
        }

        ArrayList<String> paths = new ArrayList<>();

        if (absolutePath != null) paths.add(absolutePath);
        if (canonicalPath != null && !canonicalPath.equalsIgnoreCase(absolutePath))
            paths.add(canonicalPath);

        if (paths.size() == 0) return false;

        ContentResolver resolver = context.getContentResolver();
        Uri uri = MediaStore.Files.getContentUri("external");

        boolean deleted = false;

        for (String path : paths) {
            int result = resolver.delete(uri,
                    MediaStore.Files.FileColumns.DATA + "=?",
                    new String[]{path});

            if (result != 0) deleted = true;
        }

        return deleted;
    }

}

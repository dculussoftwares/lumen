package com.softwares.bannari.whatstouch.Utils;

import static com.softwares.bannari.whatstouch.Utils.Util.getImageExtension;
import static com.softwares.bannari.whatstouch.Utils.Util.getImageFormat;
import static com.softwares.bannari.whatstouch.models.Constants.OLD_NORMAL_WHATSUP_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.SAVED_STATUS_IMAGES_PATH;

import android.content.ContentResolver;
import android.content.ContentUris;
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
        Log.i(TAG, "deleteUriPath *" + uriPath);
//        context.getContentResolver().delete(Uri.parse(uriPath), null, null);
//        new File(uriPath).delete();
//        x.delete();

//        deleteFileUsingDisplayName(context,uriPath);

//        DocumentFile srcDoc = DocumentFile.fromSingleUri(context, Uri.parse(uriPath));
//        srcDoc.delete();
//        Uri parse = Uri.parse(uriPath);
        final String absolutePath = new File(Uri.parse(uriPath).getPath()).getAbsolutePath();
        deleteFileFromMediaStore(context,absolutePath);

    }


    public static boolean deleteFileFromMediaStore(
            Context context, String fileFullPath)
    {
        File file = new File(fileFullPath);

        String absolutePath, canonicalPath;
        try { absolutePath = file.getAbsolutePath(); }
        catch (Exception ex) { absolutePath = null; }
        try { canonicalPath = file.getCanonicalPath(); }
        catch (Exception ex) { canonicalPath = null; }

        ArrayList<String> paths = new ArrayList<>();

        if (absolutePath != null) paths.add(absolutePath);
        if (canonicalPath != null && !canonicalPath.equalsIgnoreCase(absolutePath))
            paths.add(canonicalPath);

        if (paths.size() == 0) return false;

        ContentResolver resolver = context.getContentResolver();
        Uri uri = MediaStore.Files.getContentUri("external");

        boolean deleted = false;

        for (String path : paths)
        {
            int result = resolver.delete(uri,
                    MediaStore.Files.FileColumns.DATA + "=?",
                    new String[] { path });

            if (result != 0) deleted = true;
        }

        return deleted;
    }
    public static boolean deleteFileUsingDisplayName(Context context, String displayName) {

        Uri uri = Uri.parse(displayName);
        if (uri != null) {
            final ContentResolver resolver = context.getContentResolver();
            String[] selectionArgsPdf = new String[]{displayName};

            try {
                resolver.delete(uri, MediaStore.Files.FileColumns.DISPLAY_NAME + "=?", selectionArgsPdf);
                return true;
            } catch (Exception ex) {
                ex.printStackTrace();
                // show some alert message
            }
        }
        return false;

    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    public static ArrayList<MediaModel> getImageFolderList(Context context) {
        ///document/primary:Movies/WhatsTouch/VideoStatus/
//        Uri uri = Uri.parse("document/primary:Movies/WhatsTouch/VideoStatus/");
//        DocumentFile docFile = DocumentFile.fromTreeUri(context, uri);
//
//            DocumentFile[] listFiles = docFile.listFiles();
//        Log.i("kali",""+listFiles.length);
//        File d=Environment.getStorageDirectory();
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
//            Log.i("kali",""+Environment.ge);
//        }
//        File file1 = new File(Environment.DIRECTORY_PICTURES);
//        MediaScannerConnection.scanFile(context, new String[]{file1.toString()}, null,
//                new MediaScannerConnection.OnScanCompletedListener() {
//                    public void onScanCompleted(String path, Uri uri) {
//                        Log.i("ExternalStorage", "Scanned " + path + ":");
//                        Log.i("ExternalStorage", "-> uri=" + uri);
//                    }
//                });

        HashMap<String, ArrayList<String>> listImageByFolder = new HashMap<>();
        String[] projection = new String[]{
                MediaStore.Images.Media.DATA,
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Images.Media.DATE_TAKEN};
        Uri images = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        final String orderBy = MediaStore.Images.Media.DATE_TAKEN;
        Cursor cur = context.getContentResolver().query(images,
                projection, // Which
                // columns
                // to return
                null, // Which rows to return (all rows)
                null, // Selection arguments (none)
                orderBy + " DESC" // Ordering
        );
        ArrayList<String> imagePath;
        if (cur.moveToFirst()) {
            String bucket, date;
            int bucketColumn = cur.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME);
            int dateColumn = cur.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN);
            do {
                bucket = cur.getString(bucketColumn);
                if (bucket.equals(context.getString(R.string.app_name))) {
                    imagePath = listImageByFolder.get(bucket);
                    if (imagePath == null) {
                        imagePath = new ArrayList<String>();
                    }
//                    imagePath.add(cur.getString(cur.getColumnIndex(MediaStore.Images.Media.DATA)));
                    imagePath.add(cur.getString(cur.getColumnIndex(MediaStore.Images.Media.DATA)));

//                    Uri x = Uri.withAppendedPath(MediaStore.Images.Media.INTERNAL_CONTENT_URI, String.valueOf(cur.getString(cur.getColumnIndex(MediaStore.Images.Media.DATA))));
                    listImageByFolder.put(bucket, imagePath);
                }
                ;
            } while (cur.moveToNext());
        }
        Log.i("omm", "***" + listImageByFolder.size());


        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();
        ArrayList<String> imageList = listImageByFolder.get(context.getString(R.string.app_name));
        int index = 0;
        for (String path : imageList) {
            File f = new File(path);
//            DocumentFile file = DocumentFile.fromFile(f);
            Log.i("Omm", "()()()())" + imageList.size());
//            Log.i("Omm", "()()()())" + file.getUri().getPath());

//            Uri c = Uri.parse(path);
            if (true) {
                MediaModel model = new MediaModel(f.getPath());
                model.mediaType = MediaType.PHOTO;
                model.setUriPath(f.getPath());
                model.index = index++;
                galleryArrayList.add(model);
            }
        }

        return galleryArrayList;
    }

    public static ArrayList<MediaModel> getImageFolderLists(Context context) {
        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();

        if (new File(SAVED_STATUS_IMAGES_PATH).exists()) {
            Log.i("siva", "listFiles " + new File(SAVED_STATUS_IMAGES_PATH).listFiles().length);
            int index = 0;
            for (File file : new File(SAVED_STATUS_IMAGES_PATH).listFiles()) {

                if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                    MediaModel model = new MediaModel();
                    model.mediaType = MediaType.PHOTO;
//                        model.setAbsolutePath(file.getAbsolutePath());
                    DocumentFile documentFile = DocumentFile.fromFile(file);
                    model.setUriPath(documentFile.getUri().toString());
                    model.index = index++;
                    galleryArrayList.add(model);
                }

            }
        }
        return galleryArrayList;
    }

    private void scanaddedFile(String path, Context context) {
        try {
            MediaScannerConnection.scanFile(context, new String[]{new File(Environment.DIRECTORY_PICTURES, context.getString(R.string.app_name)).toString()},
                    null, new MediaScannerConnection.OnScanCompletedListener() {
                        public void onScanCompleted(String path, Uri uri) {
                            context.getContentResolver()
                                    .delete(uri, null, null);
                        }
                    });
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    public static Uri getImageContentUri(Context context, File imageFile) {
        String filePath = imageFile.getAbsolutePath();
        Cursor cursor = context.getContentResolver().query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.Images.Media._ID},
                MediaStore.Images.Media.DATA + "=? ",
                new String[]{filePath}, null);
        if (cursor != null && cursor.moveToFirst()) {
            int id = cursor.getInt(cursor.getColumnIndex(MediaStore.MediaColumns._ID));
            cursor.close();
            return Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "" + id);
        } else {
            if (imageFile.exists()) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DATA, filePath);
                return context.getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            } else {
                return null;
            }
        }


    }
}

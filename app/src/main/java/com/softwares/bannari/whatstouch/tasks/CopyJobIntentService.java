package com.softwares.bannari.whatstouch.tasks;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.JobIntentService;
import androidx.documentfile.provider.DocumentFile;

import com.anggrayudi.storage.media.MediaFile;
import com.softwares.bannari.whatstouch.R;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.FileInputStream;

import com.anggrayudi.storage.*;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;

import static com.softwares.bannari.whatstouch.Utils.Util.getImageExtension;
import static com.softwares.bannari.whatstouch.Utils.Util.getImageFormat;

public class CopyJobIntentService extends JobIntentService {
    static final int JOB_ID = 1000;
    static final String TAG = "amman";

    private Context mContext;

    static void enqueueWork(Context context, Intent work) {
        enqueueWork(context, CopyJobIntentService.class, JOB_ID, work);
    }

    ArrayList<String> uriPathList = new ArrayList<>();
    ArrayList<Uri> uriList = new ArrayList<>();

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        mContext = getApplicationContext();
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    protected void onHandleWork(@NonNull @NotNull Intent intent) {


        uriPathList = (ArrayList<String>) intent.getSerializableExtra("paths");
        uriList = (ArrayList<Uri>) intent.getSerializableExtra("uri");

        Log.i(TAG, "****" + uriPathList.size());
        Log.i(TAG, "**uriList**" + uriList.size());

        Log.i(TAG, "onHandleWork" + uriPathList.size());
        //uriList
        //for(int i=0;i<uriPathList.length();i++)
        //String uriPath=uriPathList
        for (int i = 0; i < uriPathList.size(); i++) {
            String uriPath = uriPathList.get(i);
            Uri uriMaster = uriList.get(i);
            Log.i(TAG, uriPath);
            Uri uri = (Uri.parse(uriPath));
//            File f = new File(uri.getPath());
            String type = getContentResolver().getType(uri);
            if (!type.equals("video/mp4")) {

                Log.i("Durga", "getImageFormat: " + type);
                Bitmap.CompressFormat format = getImageFormat(type);

                try {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), uri);
                    Uri collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);

                    File fx = new File(Environment.DIRECTORY_PICTURES, getApplicationContext().getString(R.string.app_name));

                    long date = System.currentTimeMillis();
                    String extension = getImageExtension(format);

                    Log.i("Omm", "saveImage: " + fx.toString());
                    ContentValues newImage = new ContentValues();


                    newImage.put(MediaStore.Images.Media.DISPLAY_NAME, date + "." + extension);
                    newImage.put(MediaStore.MediaColumns.MIME_TYPE, "image/" + extension);
                    newImage.put(MediaStore.MediaColumns.DATE_ADDED, date);
                    newImage.put(MediaStore.MediaColumns.DATE_MODIFIED, date);
                    newImage.put(MediaStore.MediaColumns.SIZE, bitmap.getByteCount());
                    newImage.put(MediaStore.MediaColumns.WIDTH, bitmap.getWidth());
                    newImage.put(MediaStore.MediaColumns.HEIGHT, bitmap.getHeight());
                    newImage.put(MediaStore.MediaColumns.RELATIVE_PATH, fx.toString());
                    newImage.put(MediaStore.Images.Media.IS_PENDING, 1);

//                FileOperations.saveImage(mContext,uri);

                    Uri newImageUri = getContentResolver().insert(collection, newImage);

                    final OutputStream outputStream = getContentResolver().openOutputStream(newImageUri, "w");
                    bitmap.compress(format, 100, outputStream);
                    newImage.clear();
                    newImage.put(MediaStore.Images.Media.IS_PENDING, 0);
                    getContentResolver().update(newImageUri, newImage, null, null);

                } catch (IOException e) {
                    e.printStackTrace();
                }

            } else {

//                String uriPath = uriPathList.get(i);
                File x = new File(Uri.parse(uriPath).getPath());
                if (x.exists()) {
                    Log.i(TAG, "onHandleWork: yes");
                } else {
                    Log.i(TAG, "onHandleWork: no" + uriMaster.getPath());
                }
                addVideoToGallery(x, uriMaster);

//                Uri uriSavedVideo;
//                File createdvideo = null;
//                ContentResolver resolver = getContentResolver();
//
//
//                String videoFileName = "video_" + System.currentTimeMillis() + ".mp4";
//
//                ContentValues valuesvideos;
//                valuesvideos = new ContentValues();
//
//
//                if (Build.VERSION.SDK_INT >= 29) {
//
//                    valuesvideos.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/" + "Folder");
//
//                    valuesvideos.put(MediaStore.Video.Media.TITLE, videoFileName);
//                    valuesvideos.put(MediaStore.Video.Media.DISPLAY_NAME, videoFileName);
//                    valuesvideos.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
//                    valuesvideos.put(MediaStore.Video.Media.DATE_ADDED, System.currentTimeMillis() / 1000);
//
//                    Uri collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
//                    uriSavedVideo = resolver.insert(collection, valuesvideos);
//
//
//                } else {
//
//                    String directory = Environment.getExternalStorageDirectory().getAbsolutePath() + File.separator + Environment.DIRECTORY_MOVIES + "/" + "YourFolder";
//
//                    createdvideo = new File(directory, videoFileName);
//
//                    valuesvideos.put(MediaStore.Video.Media.TITLE, videoFileName);
//                    valuesvideos.put(MediaStore.Video.Media.DISPLAY_NAME, videoFileName);
//                    valuesvideos.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
//                    valuesvideos.put(MediaStore.Video.Media.DATE_ADDED, System.currentTimeMillis() / 1000);
//
//                    valuesvideos.put(MediaStore.Video.Media.DATA, createdvideo.getAbsolutePath());
//                    uriSavedVideo = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, valuesvideos);
//
//
//                }
//
//
//                if (Build.VERSION.SDK_INT >= 29) {
//                    valuesvideos.put(MediaStore.Video.Media.DATE_TAKEN, System.currentTimeMillis());
//                    valuesvideos.put(MediaStore.Video.Media.IS_PENDING, 1);
//
//
//                }
//
//
//                ParcelFileDescriptor pfd;
//
//                try {
//                    pfd = getContentResolver().openFileDescriptor(uriSavedVideo, "w");
//
//                    FileOutputStream out = new FileOutputStream(pfd.getFileDescriptor());
//
//                    // get the already saved video as fileinputstream
//
//                    // The Directory where your file is saved
//                    File storageDir = new File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Folder");
//
//
//                    //Directory and the name of your video file to copy
//                    File videoFile = new File("/storage/emulated/0/Movies/Folder/video_1627823909647.mp4");
//
//                    FileInputStream in = new FileInputStream(videoFile);
//
//
//                    byte[] buf = new byte[8192];
//                    int len;
//                    while ((len = in.read(buf)) > 0) {
//
//                        out.write(buf, 0, len);
//                    }
//
//
//                    out.close();
//                    in.close();
//                    pfd.close();
//
//
//                } catch (Exception e) {
//
//                    e.printStackTrace();
//                }
//
//
//                if (Build.VERSION.SDK_INT >= 29) {
//                    valuesvideos.clear();
//                    valuesvideos.put(MediaStore.Video.Media.IS_PENDING, 0);
//                    getContentResolver().update(uriSavedVideo, valuesvideos, null, null);
//
//                }


            }
        }

    }


    private void addVideoToGallery(File videoFile, Uri uri) {
        Uri uriSavedVideo;
        File createdvideo = null;
        ContentResolver resolver = getContentResolver();
//        DocumentFileUtils.copyFileTo(DocumentFile.fromFile(videoFile),getApplicationContext(), new MediaFile());

        String path = videoFile.getAbsolutePath();
        String videoFileName = path.substring(path.lastIndexOf("/") + 1);
        ContentValues valuesvideos;
        valuesvideos = new ContentValues();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            File fx = new File(Environment.DIRECTORY_MOVIES, getApplicationContext().getString(R.string.app_name)+File.separator+"VideoStatus");
            Log.i(TAG, "addVideoToGallery: "+fx.toString());
            valuesvideos.put(MediaStore.Video.Media.RELATIVE_PATH, fx.toString());
            valuesvideos.put(MediaStore.Video.Media.TITLE, videoFileName);
            valuesvideos.put(MediaStore.Video.Media.DISPLAY_NAME, videoFileName);
            valuesvideos.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            valuesvideos.put(MediaStore.Video.Media.DATE_ADDED, System.currentTimeMillis() / 1000);
            Uri collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            uriSavedVideo = resolver.insert(collection, valuesvideos);
        }
        else
            {
            String directory = Environment.getExternalStorageDirectory().getAbsolutePath() + File.separator + Environment.DIRECTORY_MOVIES + File.separator + getApplicationContext().getString(R.string.app_name);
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
            InputStream in = getContentResolver().openInputStream(uri);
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

}

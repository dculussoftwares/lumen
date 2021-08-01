package com.softwares.bannari.whatstouch.tasks;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.JobIntentService;

import com.softwares.bannari.whatstouch.R;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;

import static com.softwares.bannari.whatstouch.Utils.Util.getImageExtension;
import static com.softwares.bannari.whatstouch.Utils.Util.getImageFormat;

public class CopyJobIntentService extends JobIntentService {
    static final int JOB_ID = 1000;
    static final String TAG = "amman";
    static final String IMAGE_EXTENSION_JPG = "jpg";
    static final String IMAGE_EXTENSION_PNG = "png";
    private Context mContext;

    static void enqueueWork(Context context, Intent work) {
        enqueueWork(context, CopyJobIntentService.class, JOB_ID, work);
    }

    ArrayList<String> uriPathList = new ArrayList<>();

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        mContext = getApplicationContext();
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    protected void onHandleWork(@NonNull @NotNull Intent intent) {

        Log.i(TAG, "****" + uriPathList.size());
        uriPathList = (ArrayList<String>) intent.getSerializableExtra("paths");

        Log.i(TAG, "onHandleWork" + uriPathList.size());
        for (String uriPath : uriPathList) {
            Log.i(TAG, uriPath);
            Uri uri = (Uri.parse(uriPath));
            File f = new File(uri.getPath());

            String type = getContentResolver().getType(uri);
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


        }

    }





}

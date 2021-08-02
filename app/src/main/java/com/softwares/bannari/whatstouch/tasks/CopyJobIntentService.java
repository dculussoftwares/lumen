package com.softwares.bannari.whatstouch.tasks;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.JobIntentService;

import org.jetbrains.annotations.NotNull;

import java.io.File;

import com.softwares.bannari.whatstouch.Utils.FileUtils;

import java.util.ArrayList;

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
            String type = getContentResolver().getType(uri);
            if (!type.equals("video/mp4")) {
                FileUtils.addImageToGallery(uri, getApplicationContext());
            } else {
                FileUtils.addVideoToGallery(Uri.parse(uriPath), getApplicationContext());

            }
        }

    }


}

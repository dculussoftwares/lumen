package com.softwares.bannari.whatstouch.tasks;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.JobIntentService;

import org.jetbrains.annotations.NotNull;

import com.softwares.bannari.whatstouch.Utils.FileUtils;

import java.util.ArrayList;

public class CopyJobIntentService extends JobIntentService {
    static final int JOB_ID = 1000;
    static final String TAG = "amman";

    static void enqueueWork(Context context, Intent work) {
        enqueueWork(context, CopyJobIntentService.class, JOB_ID, work);
    }

    ArrayList<String> uriPathList = new ArrayList<>();


    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    protected void onHandleWork(@NonNull @NotNull Intent intent) {
        uriPathList = (ArrayList<String>) intent.getSerializableExtra("paths");
        for (String uriPath : uriPathList) {
            Log.i(TAG, uriPath);
            FileUtils.addToGallery(uriPath, getApplicationContext());
        }

    }


}

package com.softwares.bannari.whatstouch.tasks;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.JobIntentService;

import com.softwares.bannari.whatstouch.Utils.FileUtils;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;

public class DeleteCopyJobIntentService extends JobIntentService {

    static final int JOB_ID = 1001;
    static final String TAG = "amman";

    public static void enqueueWork(Context context, Intent work) {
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
        uriPathList = (ArrayList<String>) intent.getSerializableExtra("actions");
        for (String uriPath : uriPathList) {
            Log.i(TAG, "deleteUriPath" + uriPath);
            FileUtils.deleteAssetsInGallery(uriPath, getApplicationContext());
        }

    }
}

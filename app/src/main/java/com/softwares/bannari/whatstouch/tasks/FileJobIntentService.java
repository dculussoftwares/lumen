package com.softwares.bannari.whatstouch.tasks;

import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_ACTION;
import static com.softwares.bannari.whatstouch.models.Constants.DOWNLOAD_JOB_ACTION;
import static com.softwares.bannari.whatstouch.models.Constants.FILE_INTENT_SERVICE;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.JobIntentService;

import com.softwares.bannari.whatstouch.Utils.FileUtils;
import com.softwares.bannari.whatstouch.Utils.Util;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.ArrayList;

public class FileJobIntentService extends JobIntentService {
    static final int JOB_ID = 1000;
    static final String TAG = "amman";

    public static void enqueueWork(Context context, Intent work) {
        enqueueWork(context, FileJobIntentService.class, JOB_ID, work);
    }

    ArrayList<String> uriPathList = new ArrayList<>();


    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    protected void onHandleWork(@NonNull @NotNull Intent intent) {
        uriPathList = (ArrayList<String>) intent.getSerializableExtra("paths");
        String action = intent.getStringExtra(FILE_INTENT_SERVICE);


        switch (action) {
            case DOWNLOAD_JOB_ACTION: {
                for (String uriPath : uriPathList) {
                    Log.i(TAG, uriPath);
                    FileUtils.addToGallery(uriPath, getApplicationContext());
                }
                break;
            }
            case DELETE_JOB_ACTION: {


                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
                    for (String uriPath : uriPathList) {
                        Log.i(TAG, "deleteUriPath" + uriPath);
                        FileUtils.deleteAssetsInGallery(uriPath, getApplicationContext());
                    }
                } else {
                    for (String path : uriPathList) {
                        Util.deleteRecursive(new File(path));
                    }
                }
            }
        }


    }


}

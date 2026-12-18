package com.softwares.bannari.whatstouch.tasks;

import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_ACTION;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_ACTION_STATUS;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_PROGRESS_ACTION;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_PROGRESS_COUNT;
import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_PROGRESS_TOTAL_COUNT;
import static com.softwares.bannari.whatstouch.models.Constants.DOWNLOAD_JOB_ACTION;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.JobIntentService;

import com.softwares.bannari.whatstouch.utils.FileUtils;
import com.softwares.bannari.whatstouch.utils.Util;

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
        String action = intent.getAction();
        if (uriPathList == null || action == null) {
            return;
        }


        switch (action) {
            case DOWNLOAD_JOB_ACTION: {
                for (String uriPath : uriPathList) {
                    Log.i(TAG, uriPath);
                    FileUtils.addToGallery(uriPath, getApplicationContext());
                }
                break;
            }
            case DELETE_JOB_ACTION: {

                Bundle bundle = new Bundle();
                bundle.putBoolean(DELETE_JOB_ACTION_STATUS, true);
                bundle.putInt(DELETE_JOB_PROGRESS_TOTAL_COUNT, uriPathList.size());
                sendBroadcast(new Intent().setPackage(getPackageName()).setAction(DELETE_JOB_PROGRESS_ACTION).putExtras(bundle));

                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
                    for (int i = 0; i < uriPathList.size(); i++) {
                        FileUtils.deleteAssetsInGallery(uriPathList.get(i), getApplicationContext());

                        bundle.putInt(DELETE_JOB_PROGRESS_COUNT, i + 1);
                        sendBroadcast(new Intent().setPackage(getPackageName()).setAction(DELETE_JOB_PROGRESS_ACTION).putExtras(bundle));
                    }
                } else {
                    for (String path : uriPathList) {
                        Util.deleteRecursive(new File(path));
                    }
                }
                bundle.putBoolean(DELETE_JOB_ACTION_STATUS, false);
                sendBroadcast(new Intent().setPackage(getPackageName()).setAction(DELETE_JOB_PROGRESS_ACTION).putExtras(bundle));

            }
        }


    }


}

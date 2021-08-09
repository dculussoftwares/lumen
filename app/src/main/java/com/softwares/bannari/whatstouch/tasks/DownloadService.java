package com.softwares.bannari.whatstouch.tasks;

import static com.softwares.bannari.whatstouch.models.Constants.DOWNLOAD_JOB_ACTION;
import static com.softwares.bannari.whatstouch.models.Constants.FILE_INTENT_SERVICE;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;

import com.softwares.bannari.whatstouch.R;

import java.util.ArrayList;

public class DownloadService {
    ArrayList<String> paths;
    Context context;

    public DownloadService(ArrayList<String> paths, Context context) {
        this.paths = paths;
        this.context = context;

    }

    public void download() {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
            Intent i = new Intent(context, FileJobIntentService.class);
            i.putExtra("paths", paths);
            i.putExtra(FILE_INTENT_SERVICE, DOWNLOAD_JOB_ACTION);
            FileJobIntentService.enqueueWork(context, i);
            Toast.makeText(context, context.getResources().getString(R.string.download_msg), Toast.LENGTH_SHORT).show();
        } else {
            Log.i("Omm","Omm");
            Intent intent = new Intent(context, CopyService.class);
            intent.putExtra("paths", paths);
            for (String x:paths
                 ) {
                Log.i("omm",x);

            }
            context.startService(intent);
            Toast.makeText(context,context.getResources().getString(R.string.download_msg), Toast.LENGTH_SHORT).show();


        }
    }

}

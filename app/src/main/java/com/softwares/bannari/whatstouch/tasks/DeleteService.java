package com.softwares.bannari.whatstouch.tasks;

import static com.softwares.bannari.whatstouch.models.Constants.DELETE_JOB_ACTION;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import com.softwares.bannari.whatstouch.R;

import java.util.ArrayList;

public class DeleteService {

    final ArrayList<String> paths;
    final Context context;

    public DeleteService(ArrayList<String> paths, Context context) {
        this.paths = paths;
        this.context = context;

    }

    public void delete() {

        Intent i = new Intent(context, FileJobIntentService.class);
        i.setAction(DELETE_JOB_ACTION);
        i.putExtra("paths", paths);



        FileJobIntentService.enqueueWork(context, i);
        Toast.makeText(context, context.getResources().getString(R.string.download_msg), Toast.LENGTH_SHORT).show();


    }
}

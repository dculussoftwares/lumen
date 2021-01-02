package com.softwares.bannari.whatstouch.tasks;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import com.softwares.bannari.whatstouch.R;


import java.util.ArrayList;

public class DownloadAsyncTask {
    ArrayList<String> paths;
    Context context;

    public DownloadAsyncTask(ArrayList<String> paths, Context context) {
        this.paths = paths;
        this.context = context;
    }


    public void execute() {
        Log.i("siva", "-----");

        Intent intent=new Intent(context,CopyService.class);
        intent.putExtra("paths",paths);
        context.startService(intent);

    }


    protected void onPostExecute(String s) {
        Toast.makeText(context, context.getResources().getString(R.string.download_msg), Toast.LENGTH_SHORT).show();

    }
}

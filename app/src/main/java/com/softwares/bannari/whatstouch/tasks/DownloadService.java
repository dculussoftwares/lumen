package com.softwares.bannari.whatstouch.tasks;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

import com.softwares.bannari.whatstouch.R;


import java.util.ArrayList;

public class DownloadService {
    ArrayList<String> paths;


    ArrayList<Uri> uri;
    Context context;

    public DownloadService(ArrayList<String> paths,ArrayList<Uri> uri, Context context) {
        this.paths = paths;
        this.context = context;
        this.uri = uri;
    }
    public void download() {
//        Intent intent = new Intent(context, CopyService.class);
//        intent.putExtra("paths", paths);
//        context.startService(intent);
//        Toast.makeText(context,context.getResources().getString(R.string.download_msg), Toast.LENGTH_SHORT).show();

        Intent i = new Intent(context, CopyJobIntentService.class);  //is any of that needed?  idk.
        //note, putExtra remembers type and I need this to be an integer.  so get an integer first.
        i.putExtra("paths", paths);  //should do error checking here!
        i.putExtra("uri", uri);  //should do error checking here!
        CopyJobIntentService.enqueueWork(context, i);




        Toast.makeText(context,context.getResources().getString(R.string.download_msg), Toast.LENGTH_SHORT).show();


    }

}

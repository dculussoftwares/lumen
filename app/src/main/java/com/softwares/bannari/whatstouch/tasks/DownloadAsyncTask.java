package com.softwares.bannari.whatstouch.tasks;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.MediaScannerConnection;
import android.os.AsyncTask;
import android.view.View;
import android.widget.Toast;

import com.softwares.bannari.whatstouch.Activity.ViewPagerActivity;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.models.Constants;
import com.softwares.bannari.whatstouch.models.MediaType;

import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Random;

public class DownloadAsyncTask extends AsyncTask<String, String, String> {
    ArrayList<String> paths;
    Context context;

    public DownloadAsyncTask(ArrayList<String> paths, Context context) {
        this.paths = paths;
        this.context = context;
    }


    @Override
    protected String doInBackground(String... strings) {

        for (String path : paths) {
            try {
                @SuppressLint("WrongThread") String mediaPathToBeSave = path;
                File source = new File(mediaPathToBeSave);
                Random generator = new Random();
                final String localName = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
                String fname, savingPath;
                if (path.endsWith(".jpg")) {
                    fname = "Image-" + localName + ".jpg";

                } else if (path.endsWith(".mp4")) {
                    fname = "Video-" + localName + ".mp4";

                } else {
                    fname = "unknown-" + localName + ".jpg";
                }
                savingPath = Constants.STATUS_SAVING_PATH + fname;
                File desination = new File(savingPath);
                FileUtils.copyFile(source, desination);
                try {
                    MediaScannerConnection.scanFile(context, new String[]{desination.toString()},
                            null,
                            (pathss, uri) -> {
                            });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    @Override
    protected void onPostExecute(String s) {
        Toast.makeText(context, context.getResources().getString(R.string.download_msg), Toast.LENGTH_SHORT).show();
        super.onPostExecute(s);
    }
}

package com.softwares.bannari.whatstouch.tasks;

import android.app.IntentService;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.Nullable;

import com.softwares.bannari.whatstouch.models.Constants;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Random;

public class CopyService extends IntentService {

    ArrayList<String> arrayList = new ArrayList<>();

    public CopyService() {
        super(CopyService.class.getSimpleName());
    }

    @Override
    protected void onHandleIntent(@Nullable Intent intent) {
        arrayList = (ArrayList<String>) intent.getSerializableExtra("paths");
        Log.i("siva", "" + arrayList.size());
        int success_count = 0;
        for (int i = arrayList.size() - 1; i >= 0; i--) {

//            onProgress(success_count, files.length);
            Random random = new Random(1000);

            String path = arrayList.get(i);
            Log.i("siva", "" + path);
            final String localName = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            String fname, savingPath;
            if (path.endsWith(".jpg")) {
                fname = "Image-" + localName + ".jpg";

            } else if (path.endsWith(".mp4")) {
                fname = "Video-" + localName + ".mp4";

            } else {
                fname = "unknown-" + localName + ".jpg";
            }
            savingPath = Constants.STATUS_SAVING_PATH + i + random.nextInt() + fname;
            Log.i("siva", "---Saving>" + savingPath);
            try {
                copyFile(path, savingPath);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }


    private static boolean copyFile(String path, String destination) throws IOException {
        //create output directory if it doesn't exist
        File dir = new File(destination);
        if (new File(path).isDirectory()) {
            return dir.mkdirs();
        } else {
            if (dir.createNewFile()) {
                InputStream inputStream = new FileInputStream(path);
                OutputStream outputStream = new FileOutputStream(dir);
                return writeStream(inputStream, outputStream);
            }
        }
        return false;
    }

    private static boolean writeStream(InputStream inputStream, OutputStream outputStream) throws IOException {
        byte[] buffer = new byte[1024];
        int bytesRead;
        //copy the file content in bytes
        while ((bytesRead = inputStream.read(buffer)) > 0) {
            outputStream.write(buffer, 0, bytesRead);
        }
        // write the output file
        outputStream.flush();
        outputStream.close();

        inputStream.close();

        return true;
    }

}

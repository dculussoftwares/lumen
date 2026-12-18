package com.softwares.bannari.whatstouch.tasks;

import android.annotation.SuppressLint;
import android.app.IntentService;
import android.content.Intent;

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

        if (intent == null) {
            return;
        }
        arrayList = (ArrayList<String>) intent.getSerializableExtra("paths");
        if (arrayList == null) {
            return;
        }
        for (int i = arrayList.size() - 1; i >= 0; i--) {

            Random random = new Random(1000);

            String path = arrayList.get(i);
            @SuppressLint("SimpleDateFormat") final String localName = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            String fname, savingPath;
            if (path.endsWith(".jpg")) {
                fname = "Image-" + localName + ".jpg";

            } else if (path.endsWith(".mp4")) {
                fname = "Video-" + localName + ".mp4";

            } else {
                fname = "unknown-" + localName + ".jpg";
            }
            savingPath = Constants.OLD_STATUS_SAVING_PATH + i + random.nextInt() + fname;


            File file = new File(Constants.OLD_STATUS_SAVING_PATH);
            if (!file.exists()) {
                file.mkdir();
            }

            try {
                copyFile(path, savingPath);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }


    private static void copyFile(String path, String destination) throws IOException {
        //create output directory if it doesn't exist
        File dir = new File(destination);
        if (new File(path).isDirectory()) {
            dir.mkdirs();
        } else {
            if (dir.createNewFile()) {
                InputStream inputStream = new FileInputStream(path);
                OutputStream outputStream = new FileOutputStream(dir);
                writeStream(inputStream, outputStream);
            }
        }
    }

    private static void writeStream(InputStream inputStream, OutputStream outputStream) throws IOException {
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

    }

}

package com.softwares.bannari.whatstouch.Utils;


import static android.content.Context.MODE_PRIVATE;
import static com.softwares.bannari.whatstouch.MainActivity.uriPref;
import static com.softwares.bannari.whatstouch.models.Constants.OLD_NORMAL_WHATSUP_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.SAVED_STATUS_IMAGES_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.SAVED_STATUS_VIDEO_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.WHATSAPP_URIS;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.storage.StorageManager;
import android.provider.MediaStore;
import android.util.Log;
import android.webkit.MimeTypeMap;

import androidx.documentfile.provider.DocumentFile;

import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.WhatsappType;

import org.apache.commons.io.comparator.LastModifiedFileComparator;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

public class GalleryManager {
    public static ArrayList<MediaModel> getStatus(WhatsappType whatsupType, Context context) {

        SharedPreferences preferences = context.getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
        String uriString = preferences.getString(whatsupType.toString(), null);


        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();
        try {
            int index = 0;
            galleryArrayList.clear();
            if (new File(whatsupType.getOldStatusUriPath()).exists()) {
                Log.i("siva", "listFiles " + new File(OLD_NORMAL_WHATSUP_PATH).listFiles().length);
                for (File file : new File(whatsupType.getOldStatusUriPath()).listFiles()) {

                    if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                        MediaModel model = new MediaModel();
                        model.mediaType = MediaType.PHOTO;
//                        model.setAbsolutePath(file.getAbsolutePath());
                        model.setLegacyPath(file.getAbsolutePath());
                        DocumentFile documentFile = DocumentFile.fromFile(file);
                        model.setUriPath(documentFile.getUri().toString());
                        model.index = index++;
                        galleryArrayList.add(model);
                    }
                    if (file.getName().endsWith(".mp4") || file.getName().endsWith(".avi") || file.getName().endsWith(".mkv") || file.getName().endsWith(".gif")) {
                        MediaModel model = new MediaModel();
                        model.mediaType = MediaType.VIDEO;
//                        model.setAbsolutePath(file.getAbsolutePath());
                        model.setLegacyPath(file.getAbsolutePath());
                        DocumentFile documentFile = DocumentFile.fromFile(file);
                        model.setUriPath(documentFile.getUri().toString());
                        model.index = index++;
                        galleryArrayList.add(model);
                    }
                }
            } else {
                Log.i("siva", "No listFiles " + whatsupType.getOldStatusUriPath());
            }

            if (uriString != null) {
                Uri uri = Uri.parse(uriString);
                Log.i("siva", "No listFiles " + uriString);
                DocumentFile docFile = DocumentFile.fromTreeUri(context, uri);
                if (docFile.exists()) {
                    DocumentFile[] listFiles = docFile.listFiles();

                    if (listFiles.length > 0) {
                        for (DocumentFile file : listFiles) {
                            if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                                MediaModel model = new MediaModel(file.getUri().getPath());
                                model.mediaType = MediaType.PHOTO;
                                model.setUriPath(file.getUri().toString());
                                model.index = index++;
                                galleryArrayList.add(model);

                            }
                            if (file.getName().endsWith(".mp4") || file.getName().endsWith(".avi") || file.getName().endsWith(".mkv") || file.getName().endsWith(".gif")) {
                                MediaModel model = new MediaModel(file.getUri().getPath());
                                model.mediaType = MediaType.VIDEO;
                                model.setUriPath(file.getUri().toString());
                                model.index = index++;
                                galleryArrayList.add(model);
                            }
                        }
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return galleryArrayList;
    }

    public static ArrayList<MediaModel> getPhotoStatus(WhatsappType whatsupType, Context context) {

        SharedPreferences preferences = context.getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
        String uriString = preferences.getString(whatsupType.toString(), null);


        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();
        try {
            int index = 0;
            galleryArrayList.clear();
            if (new File(whatsupType.getOldStatusUriPath()).exists()) {
                Log.i("siva", "listFiles " + new File(OLD_NORMAL_WHATSUP_PATH).listFiles().length);
                for (File file : new File(whatsupType.getOldStatusUriPath()).listFiles()) {

                    if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                        MediaModel model = new MediaModel();
                        model.mediaType = MediaType.PHOTO;
                        model.setLegacyPath(file.getAbsolutePath());
//                        model.setAbsolutePath(file.getAbsolutePath());
                        DocumentFile documentFile = DocumentFile.fromFile(file);
                        model.setUriPath(documentFile.getUri().toString());
                        model.index = index++;
                        galleryArrayList.add(model);
                    }

                }
            } else {
                Log.i("siva", "No listFiles " + whatsupType.getOldStatusUriPath());
            }

            if (uriString != null) {
                Uri uri = Uri.parse(uriString);
                DocumentFile docFile = DocumentFile.fromTreeUri(context, uri);
                if (docFile.exists()) {
                    DocumentFile[] listFiles = docFile.listFiles();

                    if (listFiles.length > 0) {
                        for (DocumentFile file : listFiles) {

                            if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                                MediaModel model = new MediaModel(file.getUri().getPath());
                                model.mediaType = MediaType.PHOTO;
                                model.setUriPath(file.getUri().toString());
                                model.index = index++;
                                galleryArrayList.add(model);
                            }

                        }
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return galleryArrayList;
    }

    public static ArrayList<MediaModel> getVedioStatus(WhatsappType whatsupType, Context context) {

        SharedPreferences preferences = context.getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
        String uriString = preferences.getString(whatsupType.toString(), null);


        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();
        try {
            int index = 0;
            galleryArrayList.clear();
            if (new File(whatsupType.getOldStatusUriPath()).exists()) {
                Log.i("siva", "listFiles " + new File(OLD_NORMAL_WHATSUP_PATH).listFiles().length);
                for (File file : new File(whatsupType.getOldStatusUriPath()).listFiles()) {

                    if (file.getName().endsWith(".mp4") || file.getName().endsWith(".avi") || file.getName().endsWith(".mkv") || file.getName().endsWith(".gif")) {
                        MediaModel model = new MediaModel();
                        model.mediaType = MediaType.VIDEO;
//                        model.setAbsolutePath(file.getAbsolutePath());
                        model.setLegacyPath(file.getAbsolutePath());
                        DocumentFile documentFile = DocumentFile.fromFile(file);
                        model.setUriPath(documentFile.getUri().toString());
                        model.index = index++;
                        galleryArrayList.add(model);
                    }
                }
            } else {
                Log.i("siva", "No listFiles " + whatsupType.getOldStatusUriPath());
            }

            if (uriString != null) {
                Uri uri = Uri.parse(uriString);
                DocumentFile docFile = DocumentFile.fromTreeUri(context, uri);
                if (docFile.exists()) {
                    DocumentFile[] listFiles = docFile.listFiles();

                    if (listFiles.length > 0) {
                        for (DocumentFile file : listFiles) {
                            if (file.getName().endsWith(".mp4") || file.getName().endsWith(".avi") || file.getName().endsWith(".mkv") || file.getName().endsWith(".gif")) {
                                MediaModel model = new MediaModel(file.getUri().getPath());
                                model.mediaType = MediaType.VIDEO;
                                model.setUriPath(file.getUri().toString());
                                model.index = index++;
                                galleryArrayList.add(model);
                            }
                        }
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return galleryArrayList;
    }

    public static ArrayList getSavedAllStatus() {

        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();

        Log.i("siva", "listFiles " + new File(SAVED_STATUS_IMAGES_PATH).listFiles().length);
        int index = 0;
        for (File file : new File(SAVED_STATUS_IMAGES_PATH).listFiles()) {

            if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                MediaModel model = new MediaModel();
                model.mediaType = MediaType.PHOTO;
                DocumentFile documentFile = DocumentFile.fromFile(file);
                model.setUriPath(documentFile.getUri().toString());
                model.index = index++;
                galleryArrayList.add(model);
            }
        }

        for (File file : new File(SAVED_STATUS_VIDEO_PATH).listFiles()) {

            if (file.getName().endsWith(".mp4") || file.getName().endsWith(".avi") || file.getName().endsWith(".mkv") || file.getName().endsWith(".gif")) {
                MediaModel model = new MediaModel();
                DocumentFile documentFile = DocumentFile.fromFile(file);
                model.mediaType = MediaType.VIDEO;
                model.setUriPath(documentFile.getUri().toString());
                model.index = index++;
                galleryArrayList.add(model);
            }
        }


        return galleryArrayList;
    }

    public static ArrayList getSavedPhotoStatus() {

        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();

        Log.i("siva", "listFiles " + new File(SAVED_STATUS_IMAGES_PATH).listFiles().length);
        int index = 0;
        for (File file : new File(SAVED_STATUS_IMAGES_PATH).listFiles()) {

            if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                MediaModel model = new MediaModel();
                model.mediaType = MediaType.PHOTO;
                DocumentFile documentFile = DocumentFile.fromFile(file);
                model.setUriPath(documentFile.getUri().toString());
                model.index = index++;
                galleryArrayList.add(model);
            }
        }


        return galleryArrayList;
    }

    public static ArrayList getSavedVideoStatus() {

        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();


        int index = 0;

        for (File file : new File(SAVED_STATUS_VIDEO_PATH).listFiles()) {

            if (file.getName().endsWith(".mp4") || file.getName().endsWith(".avi") || file.getName().endsWith(".mkv") || file.getName().endsWith(".gif")) {
                MediaModel model = new MediaModel();
                DocumentFile documentFile = DocumentFile.fromFile(file);
                model.mediaType = MediaType.VIDEO;
                model.setUriPath(documentFile.getUri().toString());
                model.index = index++;
                galleryArrayList.add(model);
            }
        }


        return galleryArrayList;
    }
}


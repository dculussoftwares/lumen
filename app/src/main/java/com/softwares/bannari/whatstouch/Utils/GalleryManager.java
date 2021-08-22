package com.softwares.bannari.whatstouch.Utils;


import static android.content.Context.MODE_PRIVATE;
import static com.softwares.bannari.whatstouch.models.Constants.OLD_NORMAL_WHATSUP_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.NEW_SAVED_STATUS_IMAGES_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.NEW_SAVED_STATUS_VIDEO_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.OLD_STATUS_SAVING_PATH;
import static com.softwares.bannari.whatstouch.models.Constants.WHATSAPP_URIS;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import androidx.documentfile.provider.DocumentFile;

import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;
import com.softwares.bannari.whatstouch.models.WhatsappType;

import java.io.File;
import java.util.ArrayList;

public class GalleryManager {
    public static ArrayList<MediaModel> getStatus(WhatsappType whatsupType, Context context) {

        SharedPreferences preferences = context.getSharedPreferences(WHATSAPP_URIS, MODE_PRIVATE);
        String uriString = preferences.getString(whatsupType.toString(), null);


        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();
        try {
            int index = 0;
            galleryArrayList.clear();
            if (new File(whatsupType.getOldStatusUriPath()).exists()) {
                final File[] files = new File(whatsupType.getOldStatusUriPath()).listFiles();
                if (files != null) {
                    for (File file : files) {

                        if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                            MediaModel model = new MediaModel();
                            model.mediaType = MediaType.PHOTO;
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
//                Log.i("siva", "No listFiles " + whatsupType.getOldStatusUriPath());
                }
            }

            if (uriString != null) {
                Uri uri = Uri.parse(uriString);
//                Log.i("siva", "No listFiles " + uriString);
                DocumentFile docFile = DocumentFile.fromTreeUri(context, uri);
                if (docFile.exists()) {
                    final DocumentFile[] documentFiles = docFile.listFiles();
                    if (documentFiles != null) {
                        DocumentFile[] listFiles = documentFiles;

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
                final File[] files = new File(whatsupType.getOldStatusUriPath()).listFiles();
                if (files != null) {
//                Log.i("siva", "listFiles " + new File(OLD_NORMAL_WHATSUP_PATH).listFiles().length);
                    for (File file : files) {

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
//                Log.i("siva", "No listFiles " + whatsupType.getOldStatusUriPath());
                }
            }

            if (uriString != null) {
                Uri uri = Uri.parse(uriString);
                DocumentFile docFile = DocumentFile.fromTreeUri(context, uri);
                if (docFile.exists()) {
                    DocumentFile[] listFiles = docFile.listFiles();

                    if (listFiles != null && listFiles.length > 0) {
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
                final File[] files = new File(whatsupType.getOldStatusUriPath()).listFiles();
                if (files != null) {
//                Log.i("siva", "listFiles " + new File(OLD_NORMAL_WHATSUP_PATH).listFiles().length);
                    for (File file : files) {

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
//                Log.i("siva", "No listFiles " + whatsupType.getOldStatusUriPath());
                }
            }

            if (uriString != null) {
                Uri uri = Uri.parse(uriString);
                DocumentFile docFile = DocumentFile.fromTreeUri(context, uri);
                if (docFile.exists()) {
                    DocumentFile[] listFiles = docFile.listFiles();

                    if (listFiles != null && listFiles.length > 0) {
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
        int index = 0;


        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
            if (new File(NEW_SAVED_STATUS_IMAGES_PATH).exists()) {
                final File[] files = new File(NEW_SAVED_STATUS_IMAGES_PATH).listFiles();
                if (files != null) {
                    for (File file : files) {
//                Log.i("siva", "listFiles** " + new File(NEW_SAVED_STATUS_IMAGES_PATH).listFiles().length);
                        if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                            MediaModel model = new MediaModel();
                            model.mediaType = MediaType.PHOTO;
                            DocumentFile documentFile = DocumentFile.fromFile(file);
                            model.setUriPath(documentFile.getUri().toString());
                            model.index = index++;
                            galleryArrayList.add(model);
                        }
                    }
                }
            }

            if (new File(NEW_SAVED_STATUS_VIDEO_PATH).exists()) {
                final File[] files = new File(NEW_SAVED_STATUS_VIDEO_PATH).listFiles();
                if (files != null) {
                    for (File file : files) {

                        if (file.getName().endsWith(".mp4") || file.getName().endsWith(".avi") || file.getName().endsWith(".mkv") || file.getName().endsWith(".gif")) {
                            MediaModel model = new MediaModel();
                            DocumentFile documentFile = DocumentFile.fromFile(file);
                            model.mediaType = MediaType.VIDEO;
                            model.setUriPath(documentFile.getUri().toString());
                            model.index = index++;
                            galleryArrayList.add(model);
                        }
                    }
                }
            }
        } else {

            if (new File(OLD_STATUS_SAVING_PATH).exists()) {
                final File[] files = new File(OLD_STATUS_SAVING_PATH).listFiles();
                if (files != null) {
                    for (File file : files) {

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
                            model.setLegacyPath(file.getAbsolutePath());
                            DocumentFile documentFile = DocumentFile.fromFile(file);
                            model.setUriPath(documentFile.getUri().toString());
                            model.index = index++;
                            galleryArrayList.add(model);
                        }
                    }
                }
            }

        }


        return galleryArrayList;
    }

    public static ArrayList getSavedPhotoStatus() {

        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();


        int index = 0;
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
            if (new File(NEW_SAVED_STATUS_IMAGES_PATH).exists()) {
                final File[] files = new File(NEW_SAVED_STATUS_IMAGES_PATH).listFiles();
                if (files != null) {
                    for (File file : files) {
                        if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                            MediaModel model = new MediaModel();
                            model.mediaType = MediaType.PHOTO;
                            DocumentFile documentFile = DocumentFile.fromFile(file);
                            model.setUriPath(documentFile.getUri().toString());
                            model.index = index++;
                            galleryArrayList.add(model);
                        }
                    }
                }
            }
        } else {
//
//            for (File file : new File(OLD_STATUS_SAVING_PATH).listFiles()) {
//                if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
//                    MediaModel model = new MediaModel();
//                    model.mediaType = MediaType.PHOTO;
//                    DocumentFile documentFile = DocumentFile.fromFile(file);
//                    model.setUriPath(documentFile.getUri().toString());
//                    model.index = index++;
//                    galleryArrayList.add(model);
//                }
//            }
            if (new File(OLD_STATUS_SAVING_PATH).exists()) {
                final File[] files = new File(OLD_STATUS_SAVING_PATH).listFiles();
                if (files != null) {
                    for (File file : files) {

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

                    }
                }
            }

        }


        return galleryArrayList;
    }

    public static ArrayList getSavedVideoStatus() {

        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();


        int index = 0;

        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
            if (new File(NEW_SAVED_STATUS_VIDEO_PATH).exists()) {
                final File[] files = new File(NEW_SAVED_STATUS_VIDEO_PATH).listFiles();
                if (files != null) {
                    for (File file : files) {

                        if (file.getName().endsWith(".mp4") || file.getName().endsWith(".avi") || file.getName().endsWith(".mkv") || file.getName().endsWith(".gif")) {
                            MediaModel model = new MediaModel();
                            DocumentFile documentFile = DocumentFile.fromFile(file);
                            model.mediaType = MediaType.VIDEO;
                            model.setUriPath(documentFile.getUri().toString());
                            model.index = index++;
                            galleryArrayList.add(model);
                        }
                    }
                }
            }

        } else {
            if (new File(OLD_STATUS_SAVING_PATH).exists()) {
                final File[] files = new File(OLD_STATUS_SAVING_PATH).listFiles();
                if (files != null) {
                    for (File file : files) {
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
                }
            }
        }


        return galleryArrayList;
    }
}


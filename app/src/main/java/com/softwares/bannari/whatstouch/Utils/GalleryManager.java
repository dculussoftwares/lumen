package com.softwares.bannari.whatstouch.Utils;


import com.softwares.bannari.whatstouch.models.MediaModel;
import com.softwares.bannari.whatstouch.models.MediaType;

import org.apache.commons.io.comparator.LastModifiedFileComparator;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;

public class GalleryManager {
    public static ArrayList<MediaModel> getStatus(String STATUS_PATH) {
        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();
        try {
            galleryArrayList.clear();
            if (new File(STATUS_PATH).exists()) {
                File[] listFiles = new File(STATUS_PATH).listFiles();
                if (listFiles != null && listFiles.length >= 1) {
                    Arrays.sort(listFiles, LastModifiedFileComparator.LASTMODIFIED_REVERSE);
                }
                if (listFiles != null) {
                    int index=0;
                    for (File file : listFiles) {
                        if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                            MediaModel model = new MediaModel(file.getAbsolutePath());
                            model.mediaType = MediaType.PHOTO;
                            model.index=index++;
                            galleryArrayList.add(model);
                        }
                        if (file.getName().endsWith(".mp4") || file.getName().endsWith(".avi") || file.getName().endsWith(".mkv") || file.getName().endsWith(".gif")) {
                            MediaModel model = new MediaModel(file.getAbsolutePath());
                            model.mediaType = MediaType.VIDEO;
                            model.index=index++;
                            galleryArrayList.add(model);
                        }
                    }

                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return galleryArrayList;
    }

    public static ArrayList<MediaModel> getPhotoStatus(String STATUS_PATH) {
        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();
        try {
            galleryArrayList.clear();
            if (new File(STATUS_PATH).exists()) {
                File[] listFiles = new File(STATUS_PATH).listFiles();
                if (listFiles != null && listFiles.length >= 1) {
                    Arrays.sort(listFiles, LastModifiedFileComparator.LASTMODIFIED_REVERSE);
                }
                if (listFiles != null) {
                    int index=0;
                    for (File file : listFiles) {
                        if (file.getName().endsWith(".jpg") || file.getName().endsWith(".jpeg") || file.getName().endsWith(".png")) {
                            MediaModel model = new MediaModel(file.getAbsolutePath());
                            model.mediaType = MediaType.PHOTO;
                            model.index=index++;
                            galleryArrayList.add(model);
                        }
                    }

                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return galleryArrayList;
    }

    public static ArrayList<MediaModel> getVedioStatus(String STATUS_PATH) {
        ArrayList<MediaModel> galleryArrayList = new ArrayList<>();
        try {
            galleryArrayList.clear();
            if (new File(STATUS_PATH).exists()) {
                File[] listFiles = new File(STATUS_PATH).listFiles();
                if (listFiles != null && listFiles.length >= 1) {
                    Arrays.sort(listFiles, LastModifiedFileComparator.LASTMODIFIED_REVERSE);
                }

                if (listFiles != null) {
                    int index=0;
                    for (File file : listFiles) {
                        if (file.getName().endsWith(".mp4") || file.getName().endsWith(".avi") || file.getName().endsWith(".mkv") || file.getName().endsWith(".gif")) {
                            MediaModel model = new MediaModel(file.getAbsolutePath());
                            model.mediaType = MediaType.VIDEO;
                            model.index=index++;
                            galleryArrayList.add(model);
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return galleryArrayList;
    }

}

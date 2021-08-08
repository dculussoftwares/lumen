package com.softwares.bannari.whatstouch.models;


import android.net.Uri;

import java.io.Serializable;
import java.util.Objects;

public class MediaModel implements Serializable {
    public MediaType mediaType;
    public  String path;
    public String folderPath;
    public String uriPath;

    public String getLegacyPath() {
        return legacyPath;
    }

    public void setLegacyPath(String legacyPath) {
        this.legacyPath = legacyPath;
    }

    public String legacyPath;


    public String getAbsolutePath() {
        return absolutePath;
    }

    public void setAbsolutePath(String absolutePath) {
        this.absolutePath = absolutePath;
    }

    public String absolutePath;
    public boolean isSelected = false;
    public int index;
//    public Uri uri;

//    public Uri getUri() {
//        return uri;
//    }

//    public void setUri(Uri uri) {
//        this.uri = uri;
//    }

//    public void setUriPath(String uriPath){
//        this.uriPath=uriPath;
//    }

    public MediaModel(String path) {
        this.path = path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public MediaModel() {

    }

    public String getPath() {
        return path;
    }

    public String getUriPath() {
        return uriPath;
    }

    public void setUriPath(String uriPath) {
        this.uriPath = uriPath;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MediaModel that = (MediaModel) o;
        return mediaType == that.mediaType &&
                Objects.equals(path, that.path) &&
                Objects.equals(folderPath, that.folderPath);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mediaType, path, folderPath);
    }
}

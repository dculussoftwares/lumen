package com.softwares.bannari.whatstouch.models;


import java.io.Serializable;
import java.util.Objects;

public class MediaModel implements Serializable {
    public MediaType mediaType;
    public  String path;
    public String setLegacyFolderPath;
    public String uriPath;

    public String getFolderUriPath() {
        return folderUriPath;
    }

    public void setFolderUriPath(String folderUriPath) {
        this.folderUriPath = folderUriPath;
    }

    public String folderUriPath;

    public String getLegacyPath() {
        return legacyPath;
    }

    public void setLegacyPath(String legacyPath) {
        this.legacyPath = legacyPath;
    }

    public String legacyPath;

    public boolean isSelected = false;
    public int index;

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
                Objects.equals(setLegacyFolderPath, that.setLegacyFolderPath);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mediaType, path, setLegacyFolderPath);
    }
}

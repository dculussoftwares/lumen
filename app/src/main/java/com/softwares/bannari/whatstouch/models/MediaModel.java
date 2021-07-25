package com.softwares.bannari.whatstouch.models;


import android.net.Uri;

import java.io.Serializable;
import java.util.Objects;

public class MediaModel implements Serializable {
    public MediaType mediaType;
    public final String path;
    public String folderPath;
    public boolean isSelected=false;
    public int index;
    public Uri uri;

    public Uri getUri() {
        return uri;
    }

    public void setUri(Uri uri) {
        this.uri = uri;
    }

    public MediaModel(String path) {
        this.path = path;
    }

    public String getPath() {
        return path;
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

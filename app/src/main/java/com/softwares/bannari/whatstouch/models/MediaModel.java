package com.softwares.bannari.whatstouch.models;


import java.io.Serializable;

public class MediaModel implements Serializable {
    public MediaType mediaType;
    public final String path;
    public String folderPath;
    public boolean isSelected=false;
    public int index;

    public MediaModel(String path) {
        this.path = path;
    }

    public String getPath() {
        return path;
    }

}

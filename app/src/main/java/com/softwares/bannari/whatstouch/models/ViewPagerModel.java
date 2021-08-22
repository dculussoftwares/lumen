package com.softwares.bannari.whatstouch.models;

import org.jetbrains.annotations.NotNull;

import java.io.Serializable;

public class ViewPagerModel implements Serializable {
    final boolean profileBtn;
    final boolean repostBtn;
    final boolean downloadBtn;
    final boolean deleteBtn;

    public ViewPagerModel(boolean profileBtn, boolean repostBtn, boolean downloadBtn, boolean deleteBtn) {
        this.profileBtn = profileBtn;
        this.repostBtn = repostBtn;
        this.downloadBtn = downloadBtn;
        this.deleteBtn = deleteBtn;
    }

    public boolean isProfileBtn() {
        return profileBtn;
    }

    public boolean isRepostBtn() {
        return repostBtn;
    }

    public boolean isDownloadBtn() {
        return downloadBtn;
    }

    public boolean isDeleteBtn() {
        return deleteBtn;
    }

    @Override
    public @NotNull String toString() {
        return "ViewPagerModel{" +
                "profileBtn=" + profileBtn +
                ", repostBtn=" + repostBtn +
                ", downloadBtn=" + downloadBtn +
                ", deleteBtn=" + deleteBtn +
                '}';
    }
}

package com.softwares.bannari.whatstouch.onboarding;

public class ScreenItem {
    String Title;
    final String Description;
    final int ScreenImg;

    public ScreenItem(String title, String description, int screenImg) {
        Title = title;
        Description = description;
        ScreenImg = screenImg;
    }

    public String getTitle() {
        return Title;
    }

    public void setTitle(String title) {
        Title = title;
    }

    public String getDescription() {
        return Description;
    }


    public int getScreenImg() {
        return ScreenImg;
    }

}

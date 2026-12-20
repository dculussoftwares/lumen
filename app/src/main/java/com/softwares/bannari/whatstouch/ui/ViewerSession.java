package com.softwares.bannari.whatstouch.ui;

import com.softwares.bannari.whatstouch.data.StatusItem;

import java.util.ArrayList;
import java.util.List;

/** The list the viewer pages through. Kept in memory because a library can be too big for an Intent. */
final class ViewerSession {
    static List<StatusItem> items = new ArrayList<>();

    private ViewerSession() {
    }
}

package com.softwares.bannari.whatstouch.helpers;

import android.net.Uri;

public interface MultiSelectionListners {
    void selectedItem(String path);
    void removedItem(String path);
    void selectActionBar(boolean visiblity);
}

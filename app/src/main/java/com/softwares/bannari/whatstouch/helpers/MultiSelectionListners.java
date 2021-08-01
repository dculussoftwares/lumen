package com.softwares.bannari.whatstouch.helpers;

import android.net.Uri;

public interface MultiSelectionListners {
    void selectedItem(String path, Uri uri);
    void removedItem(String path,Uri uri);
    void selectActionBar(boolean visiblity);
}

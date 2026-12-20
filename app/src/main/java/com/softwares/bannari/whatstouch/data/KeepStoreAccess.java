package com.softwares.bannari.whatstouch.data;

import android.content.Context;

import java.io.IOException;
import java.io.InputStream;

/** Public doorway to open a status or kept file as a stream (the implementation stays inside the data package). */
public final class KeepStoreAccess {
    private KeepStoreAccess() {
    }

    public static InputStream open(Context context, String uri) throws IOException {
        return KeepManager.open(context, uri);
    }
}

package com.softwares.bannari.whatstouch.ui;

import android.content.Context;
import android.view.View;

/** Small layout helpers shared by dialogs. */
final class FrameLayoutHelper {
    private FrameLayoutHelper() {
    }

    static void pad(View v, Context c) {
        int h = (int) (24 * c.getResources().getDisplayMetrics().density);
        v.setPadding(h, v.getPaddingTop(), h, v.getPaddingBottom());
    }
}

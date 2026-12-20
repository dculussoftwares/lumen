package com.softwares.bannari.whatstouch.view;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.FrameLayout;

/** A frame that is as tall as it is wide. */
public class SquareFrameLayout extends FrameLayout {
    public SquareFrameLayout(Context c) {
        super(c);
    }

    public SquareFrameLayout(Context c, AttributeSet a) {
        super(c, a);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, widthSpec);
        int w = getMeasuredWidth();
        setMeasuredDimension(w, w);
    }
}

package com.softwares.bannari.whatstouch.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.softwares.bannari.whatstouch.R;

/** The hero card's ring: a track, a white sweep for the share that is about to vanish, a dot. */
public class RingView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sweep = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private float progress = 0.3f;

    public RingView(Context c) {
        this(c, null);
    }

    public RingView(Context c, @Nullable AttributeSet a) {
        super(c, a);
        float d = getResources().getDisplayMetrics().density;
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(7 * d);
        track.setColor(ContextCompat.getColor(c, R.color.lumen_hero_track));
        sweep.setStyle(Paint.Style.STROKE);
        sweep.setStrokeWidth(7 * d);
        sweep.setColor(0xFFFFFFFF);
        dot.setColor(0xFFFFFFFF);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setProgress(float p) {
        progress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float d = getResources().getDisplayMetrics().density;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(getWidth(), getHeight()) / 2f - 3.5f * d - 2 * d;
        oval.set(cx - r, cy - r, cx + r, cy + r);
        canvas.drawCircle(cx, cy, r, track);
        if (progress > 0f) canvas.drawArc(oval, -90f, 360f * progress, false, sweep);
        canvas.drawCircle(cx, cy, 6 * d, dot);
    }
}

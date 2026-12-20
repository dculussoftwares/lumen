package com.softwares.bannari.whatstouch.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.softwares.bannari.whatstouch.R;

import java.util.ArrayList;
import java.util.List;

/** A strip of video frames with a draggable green window: the part that "Keep clip" saves. */
public class ClipRangeView extends View {
    public interface Listener {
        void onRangeChanged(float start, float end, boolean fromUser);
    }

    private static final float MIN_FRACTION_FALLBACK = 0.05f;

    private final List<Bitmap> frames = new ArrayList<>();
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tone = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playhead = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private final RectF bounds = new RectF();
    private final float d;
    private float start = 0f, end = 1f, head = -1f;
    private float minFraction = MIN_FRACTION_FALLBACK;
    private int dragging = 0; // 1 = start edge, 2 = end edge, 3 = whole window
    private float dragOffset;
    private Listener listener;

    public ClipRangeView(Context c) {
        this(c, null);
    }

    public ClipRangeView(Context c, @Nullable AttributeSet a) {
        super(c, a);
        d = getResources().getDisplayMetrics().density;
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(3 * d);
        border.setColor(ContextCompat.getColor(c, R.color.lumen_hero));
        dim.setColor(0x990E2415);
        tone.setColor(0xFF2A4A33);
        playhead.setColor(0xFFFFFFFF);
        playhead.setStrokeWidth(2 * d);
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setFrames(List<Bitmap> bitmaps) {
        frames.clear();
        frames.addAll(bitmaps);
        invalidate();
    }

    /** The shortest window allowed, as a share of the whole video (one second is a sensible floor). */
    public void setMinFraction(float f) {
        minFraction = Math.max(0.01f, Math.min(0.5f, f));
    }

    public void setRange(float s, float e) {
        start = clamp(s);
        end = clamp(e);
        invalidate();
    }

    public void setPlayhead(float f) {
        head = f;
        invalidate();
    }

    public float start() {
        return start;
    }

    public float end() {
        return end;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        bounds.set(0, 0, w, h);
        clip.reset();
        clip.addRoundRect(bounds, 14 * d, 14 * d, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        canvas.drawRect(bounds, tone);
        if (!frames.isEmpty()) {
            float fw = w / frames.size();
            for (int i = 0; i < frames.size(); i++) {
                Bitmap b = frames.get(i);
                RectF dst = new RectF(i * fw, 0, (i + 1) * fw + 1, h);
                float scale = Math.max(dst.width() / b.getWidth(), dst.height() / b.getHeight());
                float sw = dst.width() / scale, sh = dst.height() / scale;
                float sx = (b.getWidth() - sw) / 2f, sy = (b.getHeight() - sh) / 2f;
                canvas.drawBitmap(b, new android.graphics.Rect((int) sx, (int) sy, (int) (sx + sw), (int) (sy + sh)), dst, null);
            }
        }
        canvas.drawRect(0, 0, start * w, h, dim);
        canvas.drawRect(end * w, 0, w, h, dim);
        if (head >= start && head <= end) canvas.drawLine(head * w, 4 * d, head * w, h - 4 * d, playhead);
        canvas.restore();
        float inset = border.getStrokeWidth() / 2f;
        canvas.drawRoundRect(start * w + inset, inset, end * w - inset, h - inset, 14 * d, 14 * d, border);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float w = getWidth();
        float x = e.getX() / w;
        float grab = Math.max(24 * d, 12 * d) / w;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (Math.abs(x - start) <= grab) dragging = 1;
                else if (Math.abs(x - end) <= grab) dragging = 2;
                else if (x > start && x < end) {
                    dragging = 3;
                    dragOffset = x - start;
                } else dragging = 0;
                if (dragging != 0) getParent().requestDisallowInterceptTouchEvent(true);
                return dragging != 0;
            case MotionEvent.ACTION_MOVE:
                if (dragging == 1) start = Math.min(clamp(x), end - minFraction);
                else if (dragging == 2) end = Math.max(clamp(x), start + minFraction);
                else if (dragging == 3) {
                    float len = end - start;
                    float s = Math.max(0f, Math.min(1f - len, x - dragOffset));
                    start = s;
                    end = s + len;
                } else return false;
                invalidate();
                if (listener != null) listener.onRangeChanged(start, end, true);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = 0;
                return true;
            default:
                return true;
        }
    }
}

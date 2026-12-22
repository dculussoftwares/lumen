package com.softwares.bannari.whatstouch.ui;

import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.text.format.DateFormat;
import android.text.format.Formatter;
import android.view.View;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.softwares.bannari.whatstouch.R;
import com.softwares.bannari.whatstouch.data.StatusItem;
import com.softwares.bannari.whatstouch.data.TimeLeft;

import java.util.Date;

/** Small shared helpers for how a status is drawn and described. */
public final class UiBits {
    /** Flat tones for tiles while the real picture loads (and behind transparent ones). */
    private static final int[] TONES = {0xFF7C9A8A, 0xFFB88278, 0xFF8E82A8, 0xFFB59A7A, 0xFFC2B07C, 0xFF6F8CA3, 0xFF8FA66E, 0xFF5E8E94};

    private UiBits() {
    }

    public static int toneFor(StatusItem item) {
        return TONES[Math.floorMod(item.name.hashCode(), TONES.length)];
    }

    public static void thumb(ImageView view, StatusItem item) {
        view.setBackgroundColor(toneFor(item));
        Glide.with(view.getContext())
                .load(android.net.Uri.parse(item.playableUri()))
                .placeholder(new ColorDrawable(toneFor(item)))
                .centerCrop()
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .into(view);
    }

    /** "Photo" or "Video · 0:30". */
    public static String title(Context c, StatusItem item) {
        if (!item.isVideo()) return c.getString(R.string.photo);
        return item.durationMs > 0 ? c.getString(R.string.video_with_length, TimeLeft.clock(item.durationMs)) : c.getString(R.string.video_one);
    }

    /** "6:42 pm · 1.4 MB", or "Auto-saved 9:18 pm" for ones kept for the person. */
    public static String sub(Context c, StatusItem item) {
        if (item.kept && item.keptAuto) {
            return c.getString(R.string.auto_saved_at, DateFormat.getTimeFormat(c).format(new Date(item.keptAtMs)));
        }
        return DateFormat.getTimeFormat(c).format(new Date(item.modifiedMs)) + " · " + Formatter.formatShortFileSize(c, item.sizeBytes);
    }

    public static String size(Context c, long bytes) {
        return Formatter.formatShortFileSize(c, bytes);
    }

    /** Widest a column of text and buttons may get on tablets and unfolded foldables. */
    private static final int MAX_CONTENT_DP = 600;

    /** Padding for each side that keeps a full-width column readable; 0 on phones. */
    public static int sideSpace(Context c) {
        int extraDp = c.getResources().getConfiguration().screenWidthDp - MAX_CONTENT_DP;
        return extraDp <= 0 ? 0 : (int) (extraDp / 2f * c.getResources().getDisplayMetrics().density);
    }

    /** Centres a full-width column on wide screens, on top of the padding it has. Call once per view. */
    public static void limitWidth(View content) {
        int side = sideSpace(content.getContext());
        if (side == 0) return;
        content.setPaddingRelative(content.getPaddingStart() + side, content.getPaddingTop(),
                content.getPaddingEnd() + side, content.getPaddingBottom());
    }
}

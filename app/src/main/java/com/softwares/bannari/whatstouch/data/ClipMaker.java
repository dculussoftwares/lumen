package com.softwares.bannari.whatstouch.data;

import android.content.Context;
import android.graphics.Color;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.common.Effect;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.effect.OverlayEffect;
import androidx.media3.effect.StaticOverlaySettings;
import androidx.media3.effect.TextOverlay;
import androidx.media3.effect.TextureOverlay;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.ProgressHolder;
import androidx.media3.transformer.Transformer;

import com.google.common.collect.ImmutableList;
import com.softwares.bannari.whatstouch.utils.Bg;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Cuts one long video into equal clips, in order.
 * <ul>
 * <li>Without numbers: a lossless cut with the platform muxer. Nothing is re-encoded.</li>
 * <li>With numbers: Media3 Transformer re-encodes each clip with "1/4" drawn in the top-left corner.</li>
 * </ul>
 * Call {@link #start} from the main thread; every callback comes back on it.
 */
@OptIn(markerClass = UnstableApi.class)
public final class ClipMaker {
    private static final String TAG = "ClipMaker";

    public interface Listener {
        void onProgress(int clipIndex, int clipCount, float fraction);

        void onDone(List<File> clips);

        void onError(Exception error);
    }

    public static final class Handle {
        private final AtomicBoolean cancelled = new AtomicBoolean(false);
        private volatile Runnable onCancel;

        public void cancel() {
            cancelled.set(true);
            Runnable r = onCancel;
            if (r != null) r.run();
        }
    }

    private ClipMaker() {
    }

    public static int clipCount(long durationMs, long clipMs) {
        if (durationMs <= 0 || clipMs <= 0) return 0;
        return (int) Math.max(1, Math.ceil(durationMs / (double) clipMs));
    }

    public static Handle start(final Context context, final Uri source, final long durationMs, final long clipMs,
                               final boolean numbered, final Listener listener) {
        final Context app = context.getApplicationContext();
        final Handle handle = new Handle();
        final Handler main = new Handler(Looper.getMainLooper());
        final int total = clipCount(durationMs, clipMs);
        final File dir = new File(app.getCacheDir(), "share/studio_" + System.currentTimeMillis());
        if (!dir.mkdirs() && !dir.exists()) {
            listener.onError(new java.io.IOException("Cannot create " + dir));
            return handle;
        }
        final List<File> done = new ArrayList<>();
        final int[] frameSize = numbered ? sizeOf(app, source) : new int[]{0, 0};

        new Object() {
            void next(final int index) {
                if (handle.cancelled.get()) {
                    deleteAll(done, dir);
                    return;
                }
                if (index >= total) {
                    listener.onDone(done);
                    return;
                }
                final long start = index * clipMs;
                final long end = Math.min(durationMs, start + clipMs);
                final File out = new File(dir, String.format(java.util.Locale.US, "Lumen_%02d_of_%02d.mp4", index + 1, total));
                if (!numbered) {
                    Bg.run(() -> {
                        boolean ok = false;
                        Exception failure = null;
                        try {
                            ok = VideoClipper.trim(app, source, start, end, out, handle.cancelled,
                                    f -> main.post(() -> listener.onProgress(index, total, f)));
                        } catch (Exception e) {
                            failure = e;
                        }
                        final boolean fine = ok;
                        final Exception err = failure;
                        main.post(() -> {
                            if (handle.cancelled.get()) {
                                deleteAll(done, dir);
                            } else if (!fine) {
                                listener.onError(err != null ? err : new java.io.IOException("Empty clip"));
                            } else {
                                done.add(out);
                                next(index + 1);
                            }
                        });
                    });
                } else {
                    transform(app, source, start, end, index, total, frameSize, out, handle, main, listener, ok -> {
                        if (ok == null) {
                            done.add(out);
                            next(index + 1);
                        } else if (!handle.cancelled.get()) {
                            listener.onError(ok);
                        } else {
                            deleteAll(done, dir);
                        }
                    });
                }
            }
        }.next(0);
        return handle;
    }

    private interface Finished {
        void done(Exception errorOrNull);
    }

    private static void transform(final Context app, Uri source, long startMs, long endMs, final int index, final int total,
                                  int[] frameSize, File out, final Handle handle, final Handler main,
                                  final Listener listener, final Finished finishedCallback) {
        final boolean[] over = {false};
        final Finished finished = err -> {
            over[0] = true;
            finishedCallback.done(err);
        };
        String label = (index + 1) + "/" + total;
        SpannableString text = new SpannableString(" " + label + " ");
        int px = Math.max(24, (int) (Math.min(frameSize[0], frameSize[1]) * 0.07f));
        text.setSpan(new ForegroundColorSpan(Color.WHITE), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new BackgroundColorSpan(0x990E2415), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new AbsoluteSizeSpan(px, false), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new StyleSpan(Typeface.BOLD), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        StaticOverlaySettings settings = new StaticOverlaySettings.Builder()
                .setBackgroundFrameAnchor(-0.94f, 0.94f)
                .setOverlayFrameAnchor(-1f, 1f)
                .build();
        TextureOverlay overlay = TextOverlay.createStaticTextOverlay(text, settings);
        ImmutableList<Effect> videoEffects = ImmutableList.of(new OverlayEffect(ImmutableList.of(overlay)));

        MediaItem item = new MediaItem.Builder()
                .setUri(source)
                .setClippingConfiguration(new MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(startMs)
                        .setEndPositionMs(endMs)
                        .build())
                .build();
        EditedMediaItem edited = new EditedMediaItem.Builder(item)
                .setEffects(new Effects(ImmutableList.of(), videoEffects))
                .build();

        final Transformer transformer = new Transformer.Builder(app)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(new Transformer.Listener() {
                    @Override
                    public void onCompleted(@NonNull Composition composition, @NonNull ExportResult exportResult) {
                        finished.done(null);
                    }

                    @Override
                    public void onError(@NonNull Composition composition, @NonNull ExportResult exportResult, @NonNull ExportException exportException) {
                        Log.w(TAG, "export failed", exportException);
                        finished.done(exportException);
                    }
                })
                .build();
        handle.onCancel = () -> main.post(transformer::cancel);
        transformer.start(edited, out.getAbsolutePath());

        final ProgressHolder holder = new ProgressHolder();
        main.post(new Runnable() {
            @Override
            public void run() {
                if (handle.cancelled.get() || over[0]) return;
                int state = transformer.getProgress(holder);
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) listener.onProgress(index, total, holder.progress / 100f);
                main.postDelayed(this, 250);
            }
        });
    }

    private static int[] sizeOf(Context app, Uri source) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(app, source);
            int w = Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
            int h = Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
            return new int[]{w, h};
        } catch (Exception e) {
            return new int[]{720, 1280};
        } finally {
            try {
                r.release();
            } catch (Exception ignored) {
            }
        }
    }

    private static void deleteAll(List<File> files, File dir) {
        for (File f : files) //noinspection ResultOfMethodCallIgnored
            f.delete();
        //noinspection ResultOfMethodCallIgnored
        dir.delete();
    }
}

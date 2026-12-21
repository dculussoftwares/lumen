package com.softwares.bannari.whatstouch.data;

import android.content.Context;
import android.graphics.Color;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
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
import androidx.media3.effect.Presentation;
import androidx.media3.effect.StaticOverlaySettings;
import androidx.media3.effect.TextOverlay;
import androidx.media3.effect.TextureOverlay;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.EditedMediaItemSequence;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.ProgressHolder;
import androidx.media3.transformer.Transformer;

import com.google.common.collect.ImmutableList;
import com.softwares.bannari.whatstouch.utils.Bg;
import com.softwares.bannari.whatstouch.utils.Util;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Cuts one long video into equal clips, in order.
 * <ul>
 * <li>Without numbers: a lossless cut with the platform muxer. Nothing is re-encoded.</li>
 * <li>With numbers: Media3 Transformer re-encodes each clip with "1/4" drawn in the top-left corner,
 * at most 1080p, with HDR tone mapped to SDR on Android 10+.</li>
 * <li>If the lossless cut fails (a format the platform muxer cannot write), Transformer is used.</li>
 * </ul>
 * Call {@link #start} from the main thread; every callback comes back on it.
 */
@OptIn(markerClass = UnstableApi.class)
public final class ClipMaker {
    private static final String TAG = "ClipMaker";
    private static final long MIN_TAIL_MS = 1000L;
    private static final int MAX_SHORT_SIDE = 1080;
    private static final long LOW_SPACE_BYTES = 50L << 20;
    private static final long STALE_CLIP_MS = 60 * 60 * 1000L;

    /** Passed to {@link Listener#onError} when the cut failed because the phone is full. */
    public static final class NoSpaceException extends IOException {
        NoSpaceException(Throwable cause) {
            super("Not enough space", cause);
        }
    }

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

    /** A last part under a second is dropped rather than made into its own clip. */
    public static int clipCount(long durationMs, long clipMs) {
        if (durationMs <= 0 || clipMs <= 0) return 0;
        return (int) Math.max(1, Math.ceil((durationMs - MIN_TAIL_MS + 1) / (double) clipMs));
    }

    /** Deletes clips left over from earlier runs. */
    public static void cleanTemp(Context context) {
        File cache = context.getCacheDir();
        File[] runs = new File(cache, "share").listFiles();
        if (runs != null) for (File f : runs) if (f.getName().startsWith("studio_")) Util.deleteRecursive(f);
        File[] loose = cache.listFiles();
        if (loose == null) return;
        for (File f : loose) {
            // "Keep clip" may be writing a recent one right now.
            if (f.getName().startsWith("clip_") && f.getName().endsWith(".mp4") && System.currentTimeMillis() - f.lastModified() > STALE_CLIP_MS) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }
    }

    public static Handle start(final Context context, final Uri source, final long durationMs, final long clipMs,
                               final boolean numbered, final Listener listener) {
        final Context app = context.getApplicationContext();
        final Handle handle = new Handle();
        final Handler main = new Handler(Looper.getMainLooper());
        final int total = clipCount(durationMs, clipMs);
        cleanTemp(app);
        final File dir = new File(app.getCacheDir(), "share/studio_" + System.currentTimeMillis());
        if (!dir.mkdirs() && !dir.exists()) {
            listener.onError(new IOException("Cannot create " + dir));
            return handle;
        }
        final Runnable discard = () -> Util.deleteRecursive(dir);
        handle.onCancel = discard;
        final List<File> done = new ArrayList<>();
        final SourceInfo[] info = {new SourceInfo()};

        new Object() {
            void next(final int index) {
                if (handle.cancelled.get()) {
                    discard.run();
                    return;
                }
                if (index >= total) {
                    listener.onDone(done);
                    return;
                }
                handle.onCancel = discard;
                final long start = index * clipMs;
                final long end = Math.min(durationMs, start + clipMs);
                final File out = new File(dir, String.format(java.util.Locale.US, "Lumen_%02d_of_%02d.mp4", index + 1, total));
                final Finished finished = error -> {
                    if (handle.cancelled.get()) {
                        discard.run();
                    } else if (error == null) {
                        done.add(out);
                        next(index + 1);
                    } else {
                        Exception reason = dir.getUsableSpace() < LOW_SPACE_BYTES ? new NoSpaceException(error) : error;
                        discard.run();
                        listener.onError(reason);
                    }
                };
                final Runnable reencode = () -> {
                    try {
                        transform(app, source, start, end, index, total, numbered, info[0], out, dir, handle, main, listener, finished);
                    } catch (RuntimeException e) {
                        Log.w(TAG, "export could not start", e);
                        finished.done(e);
                    }
                };
                if (numbered) {
                    reencode.run();
                    return;
                }
                final int[] percent = {-1};
                Bg.run(() -> {
                    boolean ok = false;
                    try {
                        ok = VideoClipper.trim(app, source, start, end, out, handle.cancelled, f -> {
                            int p = (int) (f * 100);
                            if (p == percent[0]) return;
                            percent[0] = p;
                            main.post(() -> {
                                if (!handle.cancelled.get()) listener.onProgress(index, total, f);
                            });
                        });
                    } catch (Exception e) {
                        Log.w(TAG, "lossless cut failed", e);
                    }
                    final boolean fine = ok;
                    main.post(() -> {
                        if (fine || handle.cancelled.get()) {
                            finished.done(null);
                        } else {
                            //noinspection ResultOfMethodCallIgnored
                            out.delete();
                            reencode.run();
                        }
                    });
                });
            }

            void begin() {
                if (numbered) {
                    Bg.load(() -> infoOf(app, source), found -> {
                        if (found != null) info[0] = found;
                        next(0);
                    });
                } else {
                    next(0);
                }
            }
        }.begin();
        return handle;
    }

    private interface Finished {
        void done(Exception errorOrNull);
    }

    private static void transform(final Context app, Uri source, long startMs, long endMs, final int index, final int total,
                                  boolean numbered, SourceInfo info, File out, File dir, final Handle handle, final Handler main,
                                  final Listener listener, final Finished finishedCallback) {
        final boolean[] over = {false};
        final Finished finished = err -> {
            over[0] = true;
            finishedCallback.done(err);
        };
        ImmutableList.Builder<Effect> videoEffects = ImmutableList.builder();
        if (numbered) {
            int shortSide = Math.min(info.width, info.height);
            if (shortSide > MAX_SHORT_SIDE) videoEffects.add(Presentation.createForShortSide(MAX_SHORT_SIDE));
            String label = (index + 1) + "/" + total;
            SpannableString text = new SpannableString(" " + label + " ");
            int px = Math.max(24, (int) (Math.min(shortSide, MAX_SHORT_SIDE) * 0.07f));
            text.setSpan(new ForegroundColorSpan(Color.WHITE), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.setSpan(new BackgroundColorSpan(0x990E2415), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.setSpan(new AbsoluteSizeSpan(px, false), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.setSpan(new StyleSpan(Typeface.BOLD), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

            StaticOverlaySettings settings = new StaticOverlaySettings.Builder()
                    .setBackgroundFrameAnchor(-0.94f, 0.94f)
                    .setOverlayFrameAnchor(-1f, 1f)
                    .build();
            TextureOverlay overlay = TextOverlay.createStaticTextOverlay(text, settings);
            videoEffects.add(new OverlayEffect(ImmutableList.of(overlay)));
        }

        MediaItem item = new MediaItem.Builder()
                .setUri(source)
                .setClippingConfiguration(new MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(startMs)
                        .setEndPositionMs(endMs)
                        .build())
                .build();
        EditedMediaItem edited = new EditedMediaItem.Builder(item)
                .setEffects(new Effects(ImmutableList.of(), videoEffects.build()))
                .build();

        final Transformer transformer = new Transformer.Builder(app)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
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
        handle.onCancel = () -> main.post(() -> {
            transformer.cancel();
            Util.deleteRecursive(dir);
        });
        if (numbered && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            EditedMediaItemSequence sequence = info.hasAudio
                    ? EditedMediaItemSequence.withAudioAndVideoFrom(ImmutableList.of(edited))
                    : EditedMediaItemSequence.withVideoFrom(ImmutableList.of(edited));
            transformer.start(new Composition.Builder(sequence)
                    .setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
                    .build(), out.getAbsolutePath());
        } else {
            transformer.start(edited, out.getAbsolutePath());
        }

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

    private static final class SourceInfo {
        int width = 720;
        int height = 1280;
        boolean hasAudio = true;
    }

    /** Call on a background thread: a cloud video can be slow to open. */
    private static SourceInfo infoOf(Context app, Uri source) {
        SourceInfo info = new SourceInfo();
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(app, source);
            info.hasAudio = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) != null;
            int w = Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
            int h = Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
            info.width = w;
            info.height = h;
        } catch (Exception e) {
            Log.w(TAG, "video info unavailable", e);
        } finally {
            try {
                r.release();
            } catch (Exception ignored) {
            }
        }
        return info;
    }
}

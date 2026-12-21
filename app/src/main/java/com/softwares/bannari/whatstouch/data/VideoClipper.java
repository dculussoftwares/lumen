package com.softwares.bannari.whatstouch.data;

import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Cuts a time range out of a video without re-encoding (fast, no quality loss). The cut starts at
 * the keyframe at or before the start time, so it can begin up to a couple of seconds early.
 */
public final class VideoClipper {
    private static final String TAG = "VideoClipper";

    public interface Progress {
        void onProgress(float fraction);
    }

    private VideoClipper() {
    }

    /** A small frame at {@code timeUs}, on any API level. May be null. */
    public static android.graphics.Bitmap frameAt(MediaMetadataRetriever r, long timeUs, int size) {
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            return r.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, size, size);
        }
        android.graphics.Bitmap full = r.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
        if (full == null) return null;
        float scale = Math.min(1f, size / (float) Math.max(full.getWidth(), full.getHeight()));
        if (scale >= 1f) return full;
        return android.graphics.Bitmap.createScaledBitmap(full, Math.max(1, (int) (full.getWidth() * scale)), Math.max(1, (int) (full.getHeight() * scale)), true);
    }

    /** Length of a video in ms, or 0 when it cannot be read. */
    public static long durationOf(Context context, Uri uri) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(context, uri);
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            return d == null ? 0L : Long.parseLong(d);
        } catch (Exception e) {
            return 0L;
        } finally {
            try {
                r.release();
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * @param endMs exclusive end; pass Long.MAX_VALUE for "to the end"
     * @return true when a playable file was written
     */
    public static boolean trim(Context context, Uri src, long startMs, long endMs, File dest,
                               AtomicBoolean cancel, Progress progress) throws IOException {
        MediaExtractor extractor = new MediaExtractor();
        MediaMuxer muxer = null;
        boolean started = false;
        try {
            extractor.setDataSource(context, src, null);
            File parent = dest.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) throw new IOException("Cannot create " + parent);
            muxer = new MediaMuxer(dest.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);

            Map<Integer, Integer> trackMap = new HashMap<>();
            int bufferSize = 1 << 20;
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                MediaFormat f = extractor.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime == null || !(mime.startsWith("video/") || mime.startsWith("audio/"))) continue;
                extractor.selectTrack(i);
                trackMap.put(i, muxer.addTrack(f));
                if (f.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    bufferSize = Math.max(bufferSize, f.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE));
                }
            }
            if (trackMap.isEmpty()) throw new IOException("No tracks");

            MediaMetadataRetriever r = new MediaMetadataRetriever();
            try {
                r.setDataSource(context, src);
                String rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
                if (rot != null) muxer.setOrientationHint(Integer.parseInt(rot));
            } catch (Exception e) {
                Log.w(TAG, "rotation unavailable", e);
            } finally {
                r.release();
            }

            if (startMs > 0) extractor.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            long total = endMs == Long.MAX_VALUE ? 0 : Math.max(1, endMs - startMs);
            long endUs = endMs == Long.MAX_VALUE ? Long.MAX_VALUE : endMs * 1000L;

            muxer.start();
            started = true;
            ByteBuffer buffer = ByteBuffer.allocate(bufferSize);
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            long baseUs = -1;
            boolean wrote = false;
            while (cancel == null || !cancel.get()) {
                buffer.clear();
                int size = extractor.readSampleData(buffer, 0);
                if (size < 0) break;
                long t = extractor.getSampleTime();
                if (t > endUs) break;
                if (baseUs < 0) baseUs = Math.max(0, t);
                Integer track = trackMap.get(extractor.getSampleTrackIndex());
                if (track != null) {
                    info.offset = 0;
                    info.size = size;
                    info.presentationTimeUs = Math.max(0, t - baseUs);
                    info.flags = (extractor.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0
                            ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0;
                    muxer.writeSampleData(track, buffer, info);
                    wrote = true;
                }
                if (progress != null && total > 0) {
                    progress.onProgress(Math.min(1f, (t / 1000f - startMs) / total));
                }
                extractor.advance();
            }
            if (!wrote || (cancel != null && cancel.get())) {
                return false;
            }
            // Stop here, not in finally: a file that cannot be closed (often low storage) is broken.
            started = false;
            try {
                muxer.stop();
            } catch (RuntimeException e) {
                Log.w(TAG, "muxer stop failed", e);
                //noinspection ResultOfMethodCallIgnored
                dest.delete();
                return false;
            }
            return true;
        } finally {
            extractor.release();
            if (muxer != null) {
                try {
                    if (started) muxer.stop();
                } catch (Exception e) {
                    Log.w(TAG, "muxer stop failed", e);
                }
                try {
                    muxer.release();
                } catch (Exception ignored) {
                }
            }
        }
    }
}

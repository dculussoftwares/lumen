package com.softwares.bannari.whatstouch.utils;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Objects;

public class Splitter {

    private final SplitterDelegate delegate;
    private volatile boolean stop = false;

    public Splitter(SplitterDelegate splitterDelegate) {
        this.delegate = splitterDelegate;
    }

    public void cancel() {
        stop = true;
    }

    public void split(String desLocation, double videoTotalLength, Uri uri, Context context) throws IOException {

        int iteration = 0;
        int splitDuration = DataStorage.getInstance().getSplitDuration();

        MediaExtractor mediaExtractor = new MediaExtractor();
        mediaExtractor.setDataSource(context, uri, null);
        int trackCount = mediaExtractor.getTrackCount();
        if (this.delegate != null) {
            this.delegate.started();
        }
        int cutSequence = 1;
        try {
            while ((((double) iteration) < videoTotalLength) && (!stop)) {
                int singleSplitDuration = iteration + (splitDuration * 1000);
                String cuttedVideoName = desLocation + File.separator + "Part_" + cutSequence + ".mp4";
                if (delegate != null) {
                    delegate.parts(cutSequence);
                }

                trim(iteration, singleSplitDuration, cuttedVideoName, trackCount, mediaExtractor, uri, context);
                cutSequence++;
                iteration = singleSplitDuration;

            }
        } finally {
            mediaExtractor.release();
        }
        if (this.delegate != null && !stop) {
            this.delegate.completed();
        }

    }

    @SuppressLint("WrongConstant")
    public void trim(int startTime, int endTime, String descFileName, int trackCount, MediaExtractor mediaExtractor, Uri uri, Context context) throws IOException {
        int parseInt;
        int integer;
        Objects.requireNonNull(new File(descFileName).getParentFile()).mkdirs();
        @SuppressLint("WrongConstant") MediaMuxer mediaMuxer = new MediaMuxer(descFileName, 0);
        HashMap<Integer, Integer> hashMap = new HashMap<>(trackCount);
        int iterations = -1;
        for (int initial = 0; initial < trackCount; initial++) {
            MediaFormat trackFormat = mediaExtractor.getTrackFormat(initial);
            trackFormat.getString("mime");
            mediaExtractor.selectTrack(initial);
            hashMap.put(initial, mediaMuxer.addTrack(trackFormat));
            if (trackFormat.containsKey("max-input-size") && (integer = trackFormat.getInteger("max-input-size")) > iterations) {
                iterations = integer;
            }
        }
        if (iterations < 0) {
            iterations = 4096;
        }
        MediaMetadataRetriever mediaMetadataRetriever = new MediaMetadataRetriever();
        try {
            mediaMetadataRetriever.setDataSource(context, uri);
            String extractMetadata = mediaMetadataRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
            if (extractMetadata != null && (parseInt = Integer.parseInt(extractMetadata)) >= 0) {
                mediaMuxer.setOrientationHint(parseInt);
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
        } finally {
            mediaMetadataRetriever.release();
        }
        if (startTime > 0) {
            mediaExtractor.seekTo(startTime * 1000, 2);
        }
        ByteBuffer allocate = ByteBuffer.allocate(iterations);
        MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
        try {
            mediaMuxer.start();
            while (!stop) {
                bufferInfo.offset = 0;
                bufferInfo.size = mediaExtractor.readSampleData(allocate, 0);
                if (bufferInfo.size >= 0) {
                    bufferInfo.presentationTimeUs = mediaExtractor.getSampleTime();
                    if (endTime > 0 && bufferInfo.presentationTimeUs > ((long) (endTime * 1000))) {
                        break;
                    }
                    bufferInfo.flags = 1;
                    Integer muxerTrack = hashMap.get(mediaExtractor.getSampleTrackIndex());
                    if (muxerTrack != null) {
                        mediaMuxer.writeSampleData(muxerTrack, allocate, bufferInfo);
                    }
                    mediaExtractor.advance();
                } else {
                    bufferInfo.size = 0;
                    break;
                }

                double endTimeInSec = endTime * 1000;
                double points = bufferInfo.presentationTimeUs / endTimeInSec;
                double percentage = points * 100;
                if (this.delegate != null) {
                    this.delegate.progress(Math.min(percentage, 100d));
                }

            }
            mediaMuxer.stop();
        } catch (IllegalStateException e) {
            e.printStackTrace();
        } catch (Throwable th) {
            mediaMuxer.release();
            throw th;
        }
        mediaMuxer.release();
    }


}


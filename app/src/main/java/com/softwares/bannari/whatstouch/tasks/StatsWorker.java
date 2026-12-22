package com.softwares.bannari.whatstouch.tasks;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.softwares.bannari.whatstouch.stats.Stats;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Sends one usage event to OpenPanel, through the first-party route on lumen.dculus.com (in dculus-infra). */
public class StatsWorker extends Worker {
    public static final String BODY = "body";
    private static final String ORIGIN = "https://lumen.dculus.com";
    /** The `lumen` project's client, shared with the website. Public: it can only write events. */
    private static final String CLIENT_ID = "7a449c71-8e5d-4c65-9553-6d718ddcfb0c";
    private static final int TIMEOUT_MS = 15_000;
    private static final int MAX_ATTEMPTS = 5;

    public StatsWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        String body = getInputData().getString(BODY);
        if (body == null) return Result.failure();
        boolean retry;
        try {
            retry = shouldRetry(post(body));
        } catch (IOException e) {
            retry = true;
        }
        // Statistics are optional: give up quietly rather than keep waking the phone.
        return retry && getRunAttemptCount() + 1 < MAX_ATTEMPTS ? Result.retry() : Result.success();
    }

    /** A redirect was not followed and "slow down" or a server error may pass; any other refusal will not. */
    static boolean shouldRetry(int code) {
        return (code >= 300 && code < 400) || code == 408 || code == 429 || code >= 500;
    }

    private static int post(String body) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(ORIGIN + "/_e/track").openConnection();
        try {
            c.setRequestMethod("POST");
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(TIMEOUT_MS);
            c.setReadTimeout(TIMEOUT_MS);
            c.setDoOutput(true);
            c.setRequestProperty("content-type", "application/json");
            c.setRequestProperty("openpanel-client-id", CLIENT_ID);
            c.setRequestProperty("origin", ORIGIN);
            c.setRequestProperty("user-agent", Stats.userAgent());
            try (OutputStream out = c.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
            return c.getResponseCode();
        } finally {
            c.disconnect();
        }
    }
}

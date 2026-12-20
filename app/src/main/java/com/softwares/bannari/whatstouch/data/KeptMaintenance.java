package com.softwares.bannari.whatstouch.data;

import android.content.Context;
import android.util.Log;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.security.MessageDigest;

/** Housekeeping for Kept: drop entries whose file is gone and find what can be freed. */
public final class KeptMaintenance {
    private static final String TAG = "KeptMaintenance";
    /** Auto-saves older than this (and not favourite or in an album) can be removed. */
    public static final long OLD_AUTO_MS = 30L * 24 * 60 * 60 * 1000;

    private KeptMaintenance() {
    }

    public static final class Plan {
        public final List<StatusItem> items = new ArrayList<>();
        public long bytes;
        public int duplicates;
        public int oldAutoSaves;
    }

    /** Library entries whose file still exists. Missing ones are forgotten. */
    public static List<StatusItem> verified(Context context, List<StatusItem> items) {
        ArrayList<StatusItem> out = new ArrayList<>();
        KeptStore store = KeptStore.get(context);
        for (StatusItem item : items) {
            if (KeepManager.isMissing(context, item.keptUri)) store.delete(item.keptId);
            else out.add(item);
        }
        return out;
    }

    public static Plan plan(Context context) {
        Plan plan = new Plan();
        KeptStore store = KeptStore.get(context);
        Set<Long> chosen = new HashSet<>();

        for (StatusItem item : store.oldAutoSaves(System.currentTimeMillis() - OLD_AUTO_MS)) {
            if (chosen.add(item.keptId)) {
                plan.items.add(item);
                plan.bytes += item.sizeBytes;
                plan.oldAutoSaves++;
            }
        }

        // Same bytes kept twice: group by size, then compare a SHA-256 of each file.
        Set<Long> filed = store.albumMemberIds();
        Map<Long, List<StatusItem>> bySize = new HashMap<>();
        for (StatusItem item : store.everything()) {
            if (item.sizeBytes > 0) {
                List<StatusItem> list = bySize.get(item.sizeBytes);
                if (list == null) {
                    list = new ArrayList<>();
                    bySize.put(item.sizeBytes, list);
                }
                list.add(item);
            }
        }
        for (List<StatusItem> group : bySize.values()) {
            if (group.size() < 2) continue;
            Map<String, StatusItem> seen = new HashMap<>();
            // Favourites and filed items win, then the oldest, so the original stays and the later copy goes.
            group.sort((a, b) -> {
                boolean pa = a.favourite || filed.contains(a.keptId);
                boolean pb = b.favourite || filed.contains(b.keptId);
                return pa != pb ? (pa ? -1 : 1) : Long.compare(a.keptAtMs, b.keptAtMs);
            });
            for (StatusItem item : group) {
                String sum = checksum(context, item.keptUri);
                if (sum == null) continue;
                if (seen.containsKey(sum)) {
                    if (!item.favourite && !filed.contains(item.keptId) && chosen.add(item.keptId)) {
                        plan.items.add(item);
                        plan.bytes += item.sizeBytes;
                        plan.duplicates++;
                    }
                } else {
                    seen.put(sum, item);
                }
            }
        }
        return plan;
    }

    public static void apply(Context context, Plan plan) {
        for (StatusItem item : plan.items) KeepManager.remove(context, item);
    }

    private static String checksum(Context context, String uri) {
        try (InputStream in = KeepManager.open(context, uri)) {
            if (in == null) return null;
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) sha.update(buf, 0, n);
            StringBuilder hex = new StringBuilder();
            for (byte b : sha.digest()) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            Log.w(TAG, "checksum failed", e);
            return null;
        }
    }
}

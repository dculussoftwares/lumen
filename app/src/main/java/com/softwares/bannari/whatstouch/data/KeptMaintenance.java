package com.softwares.bannari.whatstouch.data;

import android.content.Context;
import android.util.Log;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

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

    /** Hashes already computed; a kept file never changes. Presence is checked afresh every time. */
    private static final Map<String, String> SUMS = new ConcurrentHashMap<>();

    interface Checksums {
        /** @return the content hash, or null when the file cannot be read (it is then left alone) */
        String of(StatusItem item);
    }

    /**
     * Library entries that can be shown. Entries whose file is positively gone are forgotten;
     * files in the gallery's trash are hidden but remembered, in case they are restored.
     */
    public static List<StatusItem> verified(Context context, List<StatusItem> items) {
        ArrayList<StatusItem> out = new ArrayList<>();
        KeptStore store = KeptStore.get(context);
        for (StatusItem item : items) {
            KeepManager.Presence presence = KeepManager.presence(context, item.keptUri);
            if (presence == KeepManager.Presence.TRASHED) continue;
            if (presence != KeepManager.Presence.MISSING) {
                out.add(item);
                continue;
            }
            synchronized (KeepManager.class) {
                // The copy may have been moved since this list was read.
                StatusItem row = store.byId(item.keptId);
                if (row != null && Objects.equals(row.keptUri, item.keptUri)) {
                    // The person deleted it: auto-save must not bring it back.
                    store.dismiss(store.keyForId(item.keptId));
                    store.delete(item.keptId);
                }
            }
        }
        return out;
    }

    public static Plan plan(Context context) {
        KeptStore store = KeptStore.get(context);
        List<StatusItem> old = new ArrayList<>();
        for (StatusItem item : store.oldAutoSaves(System.currentTimeMillis() - OLD_AUTO_MS)) {
            // Something the person put in the gallery trash is not ours to delete for good.
            if (KeepManager.presence(context, item.keptUri) != KeepManager.Presence.TRASHED) old.add(item);
        }
        return select(old, store.everything(), store.albumMemberIds(), item -> {
            // Only a file that is really there may count as the copy that stays.
            if (KeepManager.presence(context, item.keptUri) != KeepManager.Presence.PRESENT) return null;
            String cacheKey = item.keptUri + "|" + item.sizeBytes;
            String sum = SUMS.get(cacheKey);
            if (sum == null) {
                sum = checksum(context, item.keptUri);
                if (sum != null) SUMS.put(cacheKey, sum);
            }
            return sum;
        });
    }

    /**
     * Picks what "Free up" removes: every old auto-save, plus extra copies of the same bytes.
     * A duplicate is only picked while another copy of it stays.
     */
    static Plan select(List<StatusItem> oldAutoSaves, List<StatusItem> everything, Set<Long> filed, Checksums checksums) {
        Plan plan = new Plan();
        Set<Long> chosen = new HashSet<>();

        for (StatusItem item : oldAutoSaves) {
            if (chosen.add(item.keptId)) {
                plan.items.add(item);
                plan.bytes += item.sizeBytes;
                plan.oldAutoSaves++;
            }
        }

        // Same bytes kept twice: group by size, then compare a SHA-256 of each file.
        Map<Long, List<StatusItem>> bySize = new HashMap<>();
        for (StatusItem item : everything) {
            // Items already going cannot be the copy that stays.
            if (item.sizeBytes > 0 && !chosen.contains(item.keptId)) {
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
            Collections.sort(group, (a, b) -> {
                boolean pa = a.favourite || filed.contains(a.keptId);
                boolean pb = b.favourite || filed.contains(b.keptId);
                return pa != pb ? (pa ? -1 : 1) : Long.compare(a.keptAtMs, b.keptAtMs);
            });
            for (StatusItem item : group) {
                String sum = checksums.of(item);
                if (sum == null) continue;
                StatusItem original = seen.get(sum);
                if (original == null) {
                    seen.put(sum, item);
                } else if (!item.favourite && !filed.contains(item.keptId)
                        // Two entries for one file: deleting it would take the original too.
                        && !Objects.equals(item.keptUri, original.keptUri)
                        && chosen.add(item.keptId)) {
                    plan.items.add(item);
                    plan.bytes += item.sizeBytes;
                    plan.duplicates++;
                }
            }
        }
        return plan;
    }

    /**
     * Removes what the person confirmed. The library is looked at again first, so anything that has
     * since become a favourite, joined an album or lost its other copy stays.
     *
     * @return bytes actually freed
     */
    public static synchronized long apply(Context context, Plan shown) {
        Set<Long> confirmed = new HashSet<>();
        for (StatusItem item : shown.items) confirmed.add(item.keptId);
        long freed = 0;
        for (StatusItem item : plan(context).items) {
            if (confirmed.contains(item.keptId) && KeepManager.remove(context, item)) freed += item.sizeBytes;
        }
        return freed;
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

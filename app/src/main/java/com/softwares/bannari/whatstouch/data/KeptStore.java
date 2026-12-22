package com.softwares.bannari.whatstouch.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.softwares.bannari.whatstouch.models.MediaType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the person has kept, plus favourites and albums. Lumen never needs an account or a server,
 * so this lives in one small SQLite file on the phone.
 */
public final class KeptStore extends SQLiteOpenHelper {
    public static final int ORIGIN_MANUAL = 0;
    public static final int ORIGIN_AUTO = 1;
    public static final int ORIGIN_LEGACY = 2;
    public static final int ORIGIN_CLIP = 3;

    private static final String DB = "lumen.db";
    private static final int VERSION = 2;
    private static final String T = "kept";

    private static KeptStore instance;

    public static synchronized KeptStore get(Context context) {
        if (instance == null) instance = new KeptStore(context.getApplicationContext());
        return instance;
    }

    private KeptStore(Context context) {
        super(context, DB, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T + " ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "source_key TEXT NOT NULL UNIQUE,"
                + "name TEXT NOT NULL,"
                + "type INTEGER NOT NULL,"
                + "uri TEXT NOT NULL,"
                + "size INTEGER NOT NULL DEFAULT 0,"
                + "duration INTEGER NOT NULL DEFAULT 0,"
                + "source_time INTEGER NOT NULL DEFAULT 0,"
                + "kept_at INTEGER NOT NULL,"
                + "origin INTEGER NOT NULL DEFAULT 0,"
                + "favourite INTEGER NOT NULL DEFAULT 0,"
                + "album_id INTEGER,"
                + "in_gallery INTEGER NOT NULL DEFAULT 1)");
        db.execSQL("CREATE INDEX kept_at_idx ON " + T + "(kept_at)");
        db.execSQL("CREATE TABLE albums (_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, created_at INTEGER NOT NULL)");
        createDismissed(db);
    }

    private static void createDismissed(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS dismissed (source_key TEXT PRIMARY KEY, at INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) createDismissed(db);
    }

    /** Statuses stay in WhatsApp for about a day, so a deleted copy must not be auto-saved again. */
    private static final long DISMISS_KEEP_MS = 3L * 24 * 60 * 60 * 1000;

    public synchronized void dismiss(String key) {
        if (key == null) return;
        ContentValues v = new ContentValues();
        v.put("source_key", key);
        v.put("at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("dismissed", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public synchronized boolean isDismissed(String key) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("dismissed", "at<?", new String[]{String.valueOf(System.currentTimeMillis() - DISMISS_KEEP_MS)});
        Cursor c = db.query("dismissed", new String[]{"at"}, "source_key=?", new String[]{key}, null, null, null, "1");
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    /** The source key a library row was kept under, or null. */
    public synchronized String keyForId(long id) {
        Cursor c = getReadableDatabase().query(T, new String[]{"source_key"}, "_id=?", new String[]{String.valueOf(id)}, null, null, null, "1");
        try {
            return c.moveToFirst() ? c.getString(0) : null;
        } finally {
            c.close();
        }
    }

    /** Ids of kept items that were filed in an album. */
    public synchronized Set<Long> albumMemberIds() {
        Set<Long> out = new HashSet<>();
        Cursor c = getReadableDatabase().query(T, new String[]{"_id"}, "album_id IS NOT NULL", null, null, null, null);
        try {
            while (c.moveToNext()) out.add(c.getLong(0));
        } finally {
            c.close();
        }
        return out;
    }

    /** Kept row id to the name of the album it is filed in. */
    public synchronized Map<Long, String> albumNamesByItem() {
        Map<Long, String> out = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT k._id, a.name FROM " + T + " k JOIN albums a ON k.album_id=a._id", null);
        try {
            while (c.moveToNext()) out.put(c.getLong(0), c.getString(1));
        } finally {
            c.close();
        }
        return out;
    }

    // ------------------------------------------------------------------ writes

    /** Returns the new row id, or -1 when that status was already kept. */
    public synchronized long insert(StatusItem item, String keptUri, int origin, boolean inGallery, String keyOverride) {
        ContentValues v = new ContentValues();
        v.put("source_key", keyOverride != null ? keyOverride : item.key());
        v.put("name", item.name);
        v.put("type", item.type == MediaType.VIDEO ? 1 : 0);
        v.put("uri", keptUri);
        v.put("size", item.sizeBytes);
        v.put("duration", item.durationMs);
        v.put("source_time", item.modifiedMs);
        // Imported saves keep their own date, so they do not all look new.
        v.put("kept_at", origin == ORIGIN_LEGACY && item.modifiedMs > 0 ? item.modifiedMs : System.currentTimeMillis());
        v.put("origin", origin);
        v.put("in_gallery", inGallery ? 1 : 0);
        return getWritableDatabase().insertWithOnConflict(T, null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public synchronized void delete(long id) {
        getWritableDatabase().delete(T, "_id=?", new String[]{String.valueOf(id)});
    }

    /** Records that a kept copy now lives somewhere else. */
    public synchronized void setLocation(long id, String keptUri, boolean inGallery) {
        ContentValues v = new ContentValues();
        v.put("uri", keptUri);
        v.put("in_gallery", inGallery ? 1 : 0);
        getWritableDatabase().update(T, v, "_id=?", new String[]{String.valueOf(id)});
    }

    /** Ids of copies that exist only inside the app, so uninstalling Lumen deletes them. */
    public synchronized Set<Long> appOnlyIds() {
        Set<Long> out = new HashSet<>();
        Cursor c = getReadableDatabase().query(T, new String[]{"_id"}, "in_gallery=0", null, null, null, null);
        try {
            while (c.moveToNext()) out.add(c.getLong(0));
        } finally {
            c.close();
        }
        return out;
    }

    public synchronized void setFavourite(long id, boolean on) {
        ContentValues v = new ContentValues();
        v.put("favourite", on ? 1 : 0);
        getWritableDatabase().update(T, v, "_id=?", new String[]{String.valueOf(id)});
    }

    public synchronized void setAlbum(long id, Long albumId) {
        ContentValues v = new ContentValues();
        if (albumId == null) v.putNull("album_id"); else v.put("album_id", albumId);
        getWritableDatabase().update(T, v, "_id=?", new String[]{String.valueOf(id)});
    }

    public synchronized long createAlbum(String name) {
        ContentValues v = new ContentValues();
        v.put("name", name.trim());
        v.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("albums", null, v);
    }

    public synchronized void deleteAlbum(long id) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.putNull("album_id");
        db.update(T, v, "album_id=?", new String[]{String.valueOf(id)});
        db.delete("albums", "_id=?", new String[]{String.valueOf(id)});
    }

    // ------------------------------------------------------------------ reads

    /** Marks statuses that were already kept so tiles show the tick and bulk keep skips them. */
    public synchronized void annotate(List<StatusItem> items) {
        if (items.isEmpty()) return;
        Map<String, long[]> byKey = new HashMap<>();
        Map<String, String> uris = new HashMap<>();
        Cursor c = getReadableDatabase().query(T, new String[]{"source_key", "_id", "origin", "kept_at", "favourite", "uri"},
                null, null, null, null, null);
        try {
            while (c.moveToNext()) {
                byKey.put(c.getString(0), new long[]{c.getLong(1), c.getLong(2), c.getLong(3), c.getLong(4)});
                uris.put(c.getString(0), c.getString(5));
            }
        } finally {
            c.close();
        }
        for (StatusItem item : items) {
            long[] row = byKey.get(item.key());
            if (row != null) {
                item.kept = true;
                item.keptId = row[0];
                item.keptAuto = row[1] == ORIGIN_AUTO;
                item.keptAtMs = row[2];
                item.favourite = row[3] == 1;
                item.keptUri = uris.get(item.key());
            }
        }
    }

    public synchronized boolean isKept(String key) {
        Cursor c = getReadableDatabase().query(T, new String[]{"_id"}, "source_key=?", new String[]{key}, null, null, null, "1");
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    /** The row id for a status already kept, or -1. */
    public synchronized long idForKey(String key) {
        Cursor c = getReadableDatabase().query(T, new String[]{"_id"}, "source_key=?", new String[]{key}, null, null, null, "1");
        try {
            return c.moveToFirst() ? c.getLong(0) : -1L;
        } finally {
            c.close();
        }
    }

    public static final int FILTER_ALL = 0, FILTER_PHOTOS = 1, FILTER_VIDEOS = 2, FILTER_FAVOURITES = 3, FILTER_AUTO = 4, FILTER_ALBUM = 5;

    /** Newest kept first. */
    public synchronized List<StatusItem> library(int filter, long albumId) {
        String where = null;
        String[] args = null;
        switch (filter) {
            case FILTER_PHOTOS: where = "type=0"; break;
            case FILTER_VIDEOS: where = "type=1"; break;
            case FILTER_FAVOURITES: where = "favourite=1"; break;
            case FILTER_AUTO: where = "origin=" + ORIGIN_AUTO; break;
            case FILTER_ALBUM: where = "album_id=?"; args = new String[]{String.valueOf(albumId)}; break;
            default: break;
        }
        ArrayList<StatusItem> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T, null, where, args, null, null, "kept_at DESC");
        try {
            while (c.moveToNext()) out.add(fromRow(c));
        } finally {
            c.close();
        }
        return out;
    }

    public synchronized StatusItem byId(long id) {
        Cursor c = getReadableDatabase().query(T, null, "_id=?", new String[]{String.valueOf(id)}, null, null, null);
        try {
            return c.moveToFirst() ? fromRow(c) : null;
        } finally {
            c.close();
        }
    }

    private static StatusItem fromRow(Cursor c) {
        String uri = c.getString(c.getColumnIndexOrThrow("uri"));
        StatusItem item = new StatusItem(uri, c.getString(c.getColumnIndexOrThrow("name")),
                c.getInt(c.getColumnIndexOrThrow("type")) == 1 ? MediaType.VIDEO : MediaType.PHOTO,
                c.getLong(c.getColumnIndexOrThrow("kept_at")), c.getLong(c.getColumnIndexOrThrow("size")), null);
        item.keptId = c.getLong(c.getColumnIndexOrThrow("_id"));
        item.kept = true;
        item.keptUri = uri;
        item.keptAtMs = item.modifiedMs;
        item.durationMs = c.getLong(c.getColumnIndexOrThrow("duration"));
        item.keptAuto = c.getInt(c.getColumnIndexOrThrow("origin")) == ORIGIN_AUTO;
        item.favourite = c.getInt(c.getColumnIndexOrThrow("favourite")) == 1;
        return item;
    }

    /** {count, bytes} of everything kept. */
    public synchronized long[] stats() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*), COALESCE(SUM(size),0) FROM " + T, null);
        try {
            return c.moveToFirst() ? new long[]{c.getLong(0), c.getLong(1)} : new long[]{0, 0};
        } finally {
            c.close();
        }
    }

    public synchronized int count(int filter) {
        String where = filter == FILTER_FAVOURITES ? "favourite=1" : filter == FILTER_AUTO ? "origin=" + ORIGIN_AUTO : null;
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + T + (where == null ? "" : " WHERE " + where), null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    /** One library row with everything a backup needs. */
    static final class Entry {
        final StatusItem item;
        final String key;
        final int origin;
        final long sourceTimeMs;
        /** Album name, or null. */
        final String album;

        Entry(StatusItem item, String key, int origin, long sourceTimeMs, String album) {
            this.item = item;
            this.key = key;
            this.origin = origin;
            this.sourceTimeMs = sourceTimeMs;
            this.album = album;
        }
    }

    synchronized List<Entry> entries() {
        Map<Long, String> albumNames = albumNamesByItem();
        ArrayList<Entry> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T, null, null, null, null, null, "kept_at DESC");
        try {
            while (c.moveToNext()) {
                StatusItem item = fromRow(c);
                out.add(new Entry(item, c.getString(c.getColumnIndexOrThrow("source_key")), c.getInt(c.getColumnIndexOrThrow("origin")),
                        c.getLong(c.getColumnIndexOrThrow("source_time")), albumNames.get(item.keptId)));
            }
        } finally {
            c.close();
        }
        return out;
    }

    /** Adds a row from a backup with its own date and origin. @return the row id, or -1 when the key exists */
    synchronized long insertRestored(Entry e, String keptUri, long size, boolean inGallery) {
        ContentValues v = new ContentValues();
        v.put("source_key", e.key);
        v.put("name", e.item.name);
        v.put("type", e.item.isVideo() ? 1 : 0);
        v.put("uri", keptUri);
        v.put("size", size);
        v.put("duration", e.item.durationMs);
        v.put("source_time", e.sourceTimeMs);
        v.put("kept_at", e.item.keptAtMs);
        v.put("origin", e.origin);
        v.put("in_gallery", inGallery ? 1 : 0);
        return getWritableDatabase().insertWithOnConflict(T, null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }

    /** Favourite and album from a backup. Never takes away what was set since. */
    synchronized void bringBack(long id, boolean favourite, String album) {
        if (favourite) setFavourite(id, true);
        if (album == null || albumMemberIds().contains(id)) return;
        Cursor c = getReadableDatabase().query("albums", new String[]{"_id"}, "name=?", new String[]{album}, null, null, null, "1");
        long albumId;
        try {
            albumId = c.moveToFirst() ? c.getLong(0) : createAlbum(album);
        } finally {
            c.close();
        }
        if (albumId >= 0) setAlbum(id, albumId);
    }

    public static final class Album {
        public final long id;
        public final String name;
        public final int count;

        Album(long id, String name, int count) {
            this.id = id;
            this.name = name;
            this.count = count;
        }
    }

    public synchronized List<Album> albums() {
        ArrayList<Album> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT a._id, a.name, (SELECT COUNT(*) FROM " + T
                + " k WHERE k.album_id=a._id) FROM albums a ORDER BY a.created_at DESC", null);
        try {
            while (c.moveToNext()) out.add(new Album(c.getLong(0), c.getString(1), c.getInt(2)));
        } finally {
            c.close();
        }
        return out;
    }

    /** Kept statuses that were auto-saved, not favourite, not in an album, and older than the cutoff. */
    public synchronized List<StatusItem> oldAutoSaves(long olderThanMs) {
        ArrayList<StatusItem> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T, null,
                "origin=? AND favourite=0 AND album_id IS NULL AND kept_at<?",
                new String[]{String.valueOf(ORIGIN_AUTO), String.valueOf(olderThanMs)}, null, null, "kept_at ASC");
        try {
            while (c.moveToNext()) out.add(fromRow(c));
        } finally {
            c.close();
        }
        return out;
    }

    public synchronized List<StatusItem> everything() {
        return library(FILTER_ALL, 0);
    }
}

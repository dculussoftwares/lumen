# Saving and Kept: improvements

## Status now

Updated 22 Dec 2026 (backup, tablets, old saves; not merged yet). Everything below the next line is the ORIGINAL review, kept as a record.

| Item | Status |
|---|---|
| Fix first 1-2 (Free up) | Done, with unit tests |
| Fix first 3 (kept inside app only) | Done |
| Fix first 4-6 (entries forgotten, returns, false "Deleted") | Done. See the Android 11+ note below |
| Fix first 7 (full phone) | Done. The viewer and "Keep all" from the notification now also say when space ran out |
| Fix first 8-9 | Done |
| Phone 1-4 (old saves, ghost thumbnails) | Done |
| Phone 5 (old file:// entries after upgrade) | Done, tried on Android 17. Such a file can be seen but not opened or deleted. Deleting it now takes it out of Kept and says the file is still in the gallery (before, it could never leave Kept). A phone really upgraded from Android 9 was not tried |
| Best practice: tests | Done: Free up, keep, delete, import |
| Best practice: backup of favourites and albums | Done: You > Back up Kept / Restore a backup. One zip with the files, favourites, albums and dates, saved where the person chooses. It holds the files because after a reinstall Android no longer lets Lumen read its old ones |
| Best practice: the rest | Done |
| Found later | Two files kept in the same second could get the same name, and the second replaced the first (Android 7-9, or gallery switch off). Fixed, with a test |

---

**Verdict:** Normal saving works and the structure is good, but "Free up" and the library cleanup can lose things the user wanted to keep. Fix those first.

Checked by reading the code only. Nothing was run. "Needs testing" means: confirm on a real phone.

Short paths start at `app/src/main/java/com/softwares/bannari/whatstouch/`.

## Fix first (bugs/crashes/data loss)

### 1. "Free up" can delete both copies of a file
- **What:** An old auto-save is picked for removal. It is also remembered as "the original". A newer copy with the same bytes is then picked as "duplicate". Both go.
- **Why it matters:** The file is gone for good, including a copy the user saved by hand.
- **Fix:** In the duplicate check, skip items already in `chosen` before `seen.put`. Always keep at least one of each checksum.
- **Where:** `data/KeptMaintenance.java:47-88`

### 2. "Free up" uses an old list
- **What:** The plan is not cleared on reload. A new one takes time (it reads every same-size file). The old button stays active. `apply` does not check again.
- **Why it matters:** Favourite an item, go back, tap "Free up" quickly: the favourite can be deleted.
- **Fix:** Set `plan = null` when reload starts. In `apply`, re-read each row and skip favourites and album items.
- **Where:** `ui/KeptFragment.java:172-223, 490-508`, `data/KeptMaintenance.java:94`

### 3. "Kept" may really be inside the app only, and nobody is told
- **What:** If the gallery write fails (or storage permission is denied on Android 7-9), the file goes to private app storage. The message still says "Kept". `in_gallery` is saved but never read.
- **Why it matters:** The user thinks it is in the gallery. Uninstall or "Clear data" deletes it.
- **Fix:** Tell the user when the fallback happens. Mark these items in Kept. Offer "Move to gallery". Warn in Settings that with the gallery switch off, uninstall deletes the copies.
- **Where:** `data/KeepManager.java:239-255`

### 4. Kept entries are forgotten too easily
- **What:** Opening Kept deletes any row whose file it cannot see. Favourite and album info go with it. This can happen when:
  - the user moves a file to gallery trash on Android 11+ (restoring it does not bring the entry back). Needs testing.
  - storage permission is turned off on Android 7-9 (`File.exists()` can say "no" for every file). Needs testing.
- **Why it matters:** The library can empty itself.
- **Fix:** Do nothing if storage permission or storage is not available. For MediaStore, include trashed items in the check. Or mark rows "missing" and remove them only after some days.
- **Where:** `data/KeptMaintenance.java:36`, `data/KeepManager.java:220-234`

### 5. A file deleted in the gallery can come back
- **What:** The cleanup above removes the row but does not call `dismiss`. Auto-save then saves it again if the status is still there.
- **Why it matters:** The user deleted it and it returns.
- **Fix:** Call `dismiss(key)` when the file is really gone.
- **Where:** `data/KeptMaintenance.java:36`

### 6. "Deleted" is shown even when the file is not deleted
- **What:** `discard` ignores errors and results. The row is removed anyway.
- **Why it matters:** The dialog says it leaves the gallery. It may still be there, and the app can no longer manage it.
- **Fix:** Return true or false. Keep the row if it failed. On Android 11+, for a `RecoverableSecurityException` or "not owner" case, ask with `MediaStore.createDeleteRequest`.
- **Where:** `data/KeepManager.java:160-196`, `ui/KeptFragment.java:398-406`

### 7. Full phone: leftover files and unclear errors
- **What:**
  - `store.insert` is outside the `try`. If the database write fails, the copied file stays with no entry. The background scan retries and can copy it again each time.
  - The user only sees a general "could not keep" message.
- **Why it matters:** A full phone gets fuller. The user does not know why saving fails.
- **Fix:** Catch the insert error and delete the copy. Check free space first and say "Storage full".
- **Where:** `data/KeepManager.java:104, 127, 148`, `tasks/ScanWorker.java:59-68`

### 8. A half-copied share file is reused
- **What:** If copying to the share cache fails midway, the partial file stays. Next time it is used because its size is above 0.
- **Why it matters:** The user shares a broken photo or video.
- **Fix:** Copy to a temp file, rename on success, delete on failure.
- **Where:** `ui/ShareHelper.java:54-66`

### 9. Some save errors skip the backup path
- **What:** Only `IOException` and `SecurityException` fall back to private storage. MediaStore can also throw `IllegalStateException` or `IllegalArgumentException`. Private save also leaves a partial file on those.
- **Why it matters:** Saving fails on some phones when it could have worked.
- **Fix:** Catch `RuntimeException` too, and clean up.
- **Where:** `data/KeepManager.java:245, 303-311`

## Phone compatibility

### 1. Old saves not imported: Android 10
- **What:** Versions up to 1.1.48 saved to `/sdcard/WhatsTouch/` on Android 10 and lower. The importer on Android 10 only looks in `Pictures/` and `Movies/`. Those versions also had `requestLegacyExternalStorage`; it is now gone.
- **Why it matters:** These users see an empty or partial Kept. The files are still on the phone. Needs testing.
- **Fix:** For API 29, add `requestLegacyExternalStorage="true"`, allow the read permission up to 29, and also scan the old folder.
- **Where:** `data/LegacyImporter.java:31-38`, `AndroidManifest.xml:13-18`

### 2. Old saves not imported: Tamil app name
- **What:** Version 1.1.48 on Android 11+ used the translated app name as the folder (`Pictures/வாட்ஸ் டச்`). The importer only looks for `WhatsTouch`.
- **Why it matters:** Tamil users may not see their old saves.
- **Fix:** Search both folder names.
- **Where:** `data/LegacyImporter.java:33-35`

### 3. Importer may mark itself done too early (Android 7-9)
- **What:** Without permission, `dir.exists()` may return false. That counts as success, so it never tries again.
- **Fix:** Check the permission first. Needs testing.
- **Where:** `data/LegacyImporter.java:41, 64`

### 4. Android 7-9: deleted files leave a ghost in the gallery
- **What:** The file is deleted but MediaStore is not told.
- **Why it matters:** The gallery shows a broken thumbnail.
- **Fix:** Call `MediaScannerConnection.scanFile` after delete.
- **Where:** `data/KeepManager.java:179-181`

### 5. Phone upgraded from Android 9 to 10+
- **What:** Old entries use `file://` paths. The new system may block them. Cleanup would then delete the entries. Needs testing.
- **Fix:** Turn old paths into MediaStore links, and never remove a row just because access is blocked.
- **Where:** `data/KeepManager.java:224`

## Best practice / nice to have

- **Slow with a big library.** Every return to Kept checks every file, then hashes same-size files. It shares 3 threads with saving and deleting. Run cleanup on its own thread, less often, and cache the hashes. `ui/KeptFragment.java:172-223`, `utils/Bg.java:11`
- **Back button in select mode or search** leaves the screen or app. It should close the mode first. `ui/KeptFragment.java:347`
- **Search after rotate or theme change:** the text may be restored while the search bar is hidden, so the list looks filtered for no reason. Needs testing. `ui/KeptFragment.java:136-151`
- **Filter chip while searching** clears the query but the text stays in the box. `ui/KeptFragment.java:308-313`
- **Selection count** includes items hidden by search. Delete only acts on visible ones. `ui/KeptFragment.java:367-380`
- **Search** only matches file name, month and photo/video. File names mean nothing to users. Add album names and dates.
- **Grid redraws fully** on every tap. Use `DiffUtil` or update single items. `ui/KeptFragment.java:661-670`
- **Long video "Save" twice** says "failed" when the clips are already kept. Count "already kept" separately. `ui/StudioFragment.java:402-411`
- **Partial copies:** no size check after copy. A status that is still downloading could be saved broken. Needs testing. `data/KeepManager.java:333`
- **Old-style writes** (Android 7-9 and private folder) write straight to the final name. If the app is killed, a half file stays. Write to `.tmp`, then rename. `data/KeepManager.java:286-311`
- **`.gif` files** are renamed to `.mp4` without converting. `data/KeepManager.java:352`
- **Delete order:** call `dismiss` before deleting the file, so a reload in between cannot skip it. `data/KeepManager.java:169-171`
- **Old sliced videos** (`Movies/WhatsTouch/SlicedVideos/`) are not shown in Kept. `data/LegacyImporter.java:35`
- **FileProvider** exposes all of shared storage (`external-path "."`). Keep only the folders you share. `res/xml/provider_paths.xml:3`
- **No backup:** reinstalling loses favourites, albums and the list, even though gallery files remain. Consider backing up the database, or rebuilding it from `Pictures/Lumen`. `AndroidManifest.xml:27`
- **Add tests** for "Free up", delete and import. These are the risky parts.

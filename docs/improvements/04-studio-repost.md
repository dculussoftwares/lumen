# Studio, Repost and Share: improvements

## Status now

Updated 22 Dec 2026 (backup, tablets, old saves; not merged yet). Everything below the next line is the ORIGINAL review, kept as a record.

| Item | Status |
|---|---|
| Fix first 1-9 | Done |
| Phone 1-3, 5-7, 9 | Done |
| Phone 4 (cut in background) | Done: foreground service. Needs a Play Console declaration before release |
| Phone 8 (posting to Status) | OPEN. Needs real phones with WhatsApp |
| Best practice 4 (clips longer than chosen) | Left on purpose. The screen warns about it |
| Best practice: the rest | Done |
| Found later | Numbered clips failed on long still footage (fixed). Numbered clips on Android 7 not confirmed: emulator encoder failed |

---

**Verdict:** The basic flow is sound, but it is not yet stable: rotation, low storage, cancel and repeat taps can lose work, fill the phone, or share a broken file.

Paths are under `app/src/main/java/com/softwares/bannari/whatstouch/`, unless they start with `res/`. Nothing was run on a device or built. This is from reading the code.

## Fix first (bugs/crashes)

1. **Rotating the screen stops the cut and forgets the video.**
   Why: the user loses the chosen video and all progress, with no message. A theme or language change does the same.
   Fix: keep the video, the clips and the running job in a ViewModel. At least save the video address in `onSaveInstanceState`. Do not cancel on a simple screen rebuild.
   `ui/StudioFragment.java:56-63, 130-133`

2. **Temp clips are never deleted.**
   Why: each run makes a new `cache/share/studio_...` folder, about as big as the video. The only cleanup runs `delete()` on the folder, which does nothing when it has files. The phone fills up.
   Fix: delete old folders with all their files (`Util.deleteRecursive`). Do this when Studio opens and before each new run. Also remove old `clip_*.mp4` files.
   `data/ClipMaker.java:89`, `ui/ShareHelper.java:41-42`, `data/KeepManager.java:120`

3. **Cancel and errors leave half-made files.**
   Why: with numbers on, Cancel gives no callback, so nothing is deleted. With numbers off, the half-written clip is missed, so the folder stays. Errors delete nothing.
   Fix: on cancel or error, delete the whole run folder. For Transformer, do it right after `transformer.cancel()`.
   `data/ClipMaker.java:99-102, 123-126, 139-141, 203`

4. **A half-copied file can be shared later.**
   Why: if a copy fails (for example, storage is full), the part file stays. Next time it is used because its size is above 0. A second tap during a slow copy can do the same.
   Fix: copy to a `.tmp` file, rename when done, delete on failure. Block taps while preparing.
   `ui/ShareHelper.java:53-66`, `ui/RepostSheet.java:60-69`

5. **Share failures are silent.**
   Why: if copying fails, the sheet closes and nothing happens. If only some clips fail, the rest are posted and a part is missing.
   Fix: if the count of files is lower than the count of items, show an error and do not send. Show a small "Preparing..." state.
   `ui/ShareHelper.java:43-47, 71`, `ui/RepostSheet.java:63-67`

6. **Tapping "Save clips" a second time says "Could not copy that one".**
   Why: the clips are already saved, but the user thinks it failed.
   Fix: treat the "already kept" result (`-2`) as success, or show "Already saved".
   `ui/StudioFragment.java:402-411`, `data/KeepManager.java:142`

7. **Save can be tapped again while it is still saving.**
   Why: `actions.setEnabled(false)` on a layout does not disable its buttons. The same clips are copied twice at once. There is also no progress shown.
   Fix: disable both buttons, and show a spinner.
   `ui/StudioFragment.java:396-408`

8. **Changing clip length or numbering during a cut gives wrong saved data.**
   Why: the buttons stay active. After the cut, Save reads the new setting, so clip lengths can be wrong or even negative.
   Fix: lock these controls while cutting. Pass the length used for the cut into `finish()`.
   `ui/StudioFragment.java:300-306, 394-401`

9. **A broken clip can be reported as good.**
   Why: if closing the video file fails (often low storage), the error is only logged and the cut still returns success.
   Fix: if `muxer.stop()` fails, delete the file and report failure.
   `data/VideoClipper.java:137, 141-145`

## Phone compatibility

1. **Some videos cannot be cut with numbers off.**
   Why: the MP4 writer does not accept every format (for example some WebM, Vorbis or Opus audio, or AV1 on older phones). The user only sees "Could not cut this video".
   Fix: if the lossless cut fails, use Transformer for that video.
   `data/VideoClipper.java:75-88`. Which formats fail: needs testing on a phone.

2. **Numbered clips keep the full size of the video.**
   Why: 4K or 60 fps video is slow to re-encode and may fail on cheaper phones.
   Fix: limit output to 1080p or 720p with a `Presentation` effect. Retry at a lower size on error.
   `data/ClipMaker.java:175-204`. Needs testing on a phone.

3. **HDR videos may fail or look wrong with numbers on.**
   Why: no HDR mode is set, so the result depends on the phone.
   Fix: build a `Composition` and set tone mapping to SDR (OpenGL mode, Android 10+).
   `data/ClipMaker.java:184-204`. Needs testing on a phone.

4. **The cut stops being safe when the app goes to the background.**
   Why: there is no service and the screen can turn off. Some phones pause or kill the app during a long cut.
   Fix: keep the screen on while cutting. For long videos, consider a foreground service.
   `ui/StudioFragment.java:322-361`. Needs testing on a phone.

5. **"Send in a chat" uses a private WhatsApp screen name.**
   Why: `com.whatsapp.ContactPicker` can change. Only "not found" is caught. A "not allowed" error would crash.
   Fix: just use `setPackage`, or also catch `SecurityException`.
   `ui/ShareHelper.java:93-101`

6. **Business-only users get no "Send in a chat" row.**
   Why: the row is tied to normal WhatsApp.
   Fix: show it for WhatsApp Business too, and send to that package.
   `ui/RepostSheet.java:44-45`

7. **Several clips are sent as "any file type".**
   Why: the type is `*/*` even when all are videos. WhatsApp may behave differently, and the chooser shows apps that do not fit.
   Fix: use `video/*` for all videos and `image/*` for all photos.
   `ui/ShareHelper.java:118-120`

8. **Posting to Status needs checks on real phones.**
   Test: WhatsApp and Business on Android 11+. Does the user still need to pick "My status"? Do many clips stay in order? Is there a limit on how many? Is a 60 s clip trimmed? Does WhatsApp still open if the user leaves the app while files are copying?
   `ui/ShareHelper.java:84-92`, `ui/StudioFragment.java:49`. Needs testing on a phone.

9. **Rotating while files are copying may crash.**
   Why: the code checks `isFinishing()` but not `isDestroyed()`, then closes the old sheet.
   Fix: also check `isDestroyed()`.
   `ui/RepostSheet.java:63-65`. Needs testing on a phone.

## Best practice / nice to have

1. **Check free space before cutting.** Say "Not enough space" instead of the general error. Remember that Post copies every clip a second time. Better: share the Studio clips directly, without that copy.
   `data/ClipMaker.java:88-93`, `ui/StudioFragment.java:385-392`

2. **Read the video size off the main thread.** Numbered cuts read it on the screen thread. A cloud video can freeze the app.
   `data/ClipMaker.java:95, 218-233`

3. **Send fewer progress updates.** The lossless cut posts one for every frame and audio sample. This can make the screen stutter. Post only when the percent changes.
   `data/ClipMaker.java:116`, `data/VideoClipper.java:129-131`

4. **Clips can be longer than chosen and overlap.** The lossless cut starts at an earlier keyframe, so a "30 s" clip may be more than 30 s. This also affects "Keep clip". Fix: warn more clearly, or re-encode when the gap is large.
   `data/VideoClipper.java:102`

5. **Avoid a tiny last clip.** A 30.2 s video becomes two clips. Merge or drop a last part under about 1 second.
   `data/ClipMaker.java:78-81`

6. **Share only the folders you need.** `provider_paths.xml` opens all of shared storage, all cache and all private files. Limit it to `share/`, `Kept/`, `Pictures/Lumen`, `Movies/Lumen`, and any status folder shared on Android 9 and older. Keep the current `name` values, because saved links use them.
   `res/xml/provider_paths.xml:3-6`

7. **Trim handles are hard to use on short ranges.** When the handles are close, the start handle always wins. Pick the nearest handle.
   `view/ClipRangeView.java:129-137`

8. **The trim bar does not work with TalkBack or a keyboard.** Add accessibility actions to move start and end.
   `view/ClipRangeView.java:126-159`

9. **The share sheet text is wrong for Studio clips.** It says "Ask them before you post it as your own", but it is the user's own video. Use different text for Studio.
   `ui/RepostSheet.java:32-36`, `ui/StudioFragment.java:392`

# Status browsing and viewer

## Status now

Updated 22 Dec 2026 (backup, tablets, old saves; not merged yet). Everything below the next line is the ORIGINAL review, kept as a record.

| Item | Status |
|---|---|
| Fix first 1-9 | Done |
| Phone compatibility 1-8 | Done. Landscape, Tamil and clip handles still worth a look on a phone |
| Best practice 1-9 | Done (player is stopped in the background, not released) |

---

**Verdict:** No sure crash found by reading the code, but several real bugs users will notice, and it is not yet good on all screens. Nothing here was run on a phone.

File paths are under `app/src/main/java/com/softwares/bannari/whatstouch/` unless they start with `res/`.

## Fix first (bugs/crashes)

**1. "See all" opens selection mode, so tapping a photo does not open it**
- Why: Users cannot view a status from this screen. A tap only ticks it.
- Fix: Read `EXTRA_SELECTING`. If false, do not select, and open the viewer in `onOpen` (now empty).
- `ui/SelectActivity.java:73,161`, `ui/TodayFragment.java:147`

**2. Photos and videos are cut off in the viewer**
- Why: Users cannot see the whole status. Text near the edges is lost.
- Fix: In the viewer use `fitCenter` for images and `resize_mode="fit"` for video. `UiBits.thumb` also forces `centerCrop`, so load the viewer image separately.
- `res/layout/page_viewer.xml:21,28`, `ui/UiBits.java:34`

**3. Folder connect can be silently lost**
- Why: While the folder picker is open, Android may rebuild the screen (rotation, low memory). The user picks the folder and nothing happens.
- Fix: Save `pending` in saved instance state and restore it.
- `ui/FolderConnector.java:36-44`

**4. Swiping while "Keep" is working marks the wrong item as kept**
- Why: The new item shows "Kept" but was never saved. It may vanish.
- Also: During a long clip save, "Keep" on other items looks active but does nothing.
- Fix: In the callback, change `kept` only if `item() == item`. Show the button as busy while `cutting` is true. Do the same for favourite.
- `ui/ViewerActivity.java:412,430,458`

**5. Rotating or leaving the viewer cancels a clip save without telling**
- Why: The user thinks the clip is saved. It is not.
- Fix: Run the save outside the activity (ViewModel or WorkManager). Cancel only when the user asks.
- `ui/ViewerActivity.java:214`

**6. Rotation resets the viewer and selection**
- Why: The viewer jumps back to the first opened item. Video position and clip handles are lost. Selected tiles are cleared. This also happens when a foldable is opened.
- Fix: Save current item, video position, clip range and selected items in `onSaveInstanceState`.
- `ui/ViewerActivity.java:165`, `ui/SelectActivity.java:50`, `ui/TileAdapter.java:38`

**7. Video plays over music and calls**
- Why: Music does not pause. Sound may also jump to the speaker when headphones are unplugged.
- Fix: `setAudioAttributes(attrs, true)` and `setHandleAudioBecomingNoisy(true)` on the player.
- `ui/ViewerActivity.java:129`

**8. "Turn on" alert ignores a "Don't allow" answer**
- Why: The card disappears and the user thinks alerts are on. They are not.
- Also: Alerts default to on, so this card stays hidden on a new Android 13+ phone even without notification permission.
- Fix: Check `granted`. Show the card when permission is missing.
- `ui/TodayFragment.java:61,249`

**9. Old statuses say "Viewed today"**
- Why: A status from last night is labelled as today.
- Fix: Check the date and say "yesterday".
- `ui/ViewerActivity.java:237`

## Phone compatibility

**1. Landscape and split screen: little or no room for the video**
- Why: The fixed controls take about 300dp. A phone in landscape has about 360-410dp, including system bars.
- Fix: Add a `layout-land` viewer with controls beside or over the video.
- `res/layout/activity_viewer.xml`. Exact look needs testing on a phone.

**2. Android 9 and older: statuses can show twice**
- Why: If both storage permission and a picked folder exist, both are listed.
- Fix: Use one source, or remove duplicates by `item.key()`.
- `data/StatusRepository.java:116-121`

**3. Android 9 and older: folder location**
- Only the old `/WhatsApp/Media/.Statuses` path is read directly. Newer WhatsApp may use `Android/media`. Needs testing on a phone.
- `models/Constants.java:18`

**4. Tablets and unfolded foldables look stretched**
- Why: The grid is always 3 columns, so tiles get huge. Today stretches full width.
- Fix: Pick columns from screen width. Limit content width.
- `ui/SelectActivity.java:75`, `res/layout/fragment_today.xml`

**5. Large font size may clip text**
- Fixed heights such as 22dp badges and a 60dp title bar. Use `minHeight` instead. Needs testing on a phone, also in Tamil.
- `res/layout/activity_viewer.xml:12,116`, `res/layout/row_status.xml`

**6. Android 7-11: rounded corners on images are likely missing**
- `clipToOutline` in XML only works from Android 12. Set it in code. Needs testing on a phone.
- `res/layout/page_viewer.xml:14`, `res/layout/row_status.xml:23`

**7. `.gif` files are treated as video**
- Why: The video player cannot play a real GIF. Keeping one renames it to `.mp4`, which breaks it.
- Fix: Treat `.gif` as an image.
- `data/StatusRepository.java:208`, `data/KeepManager.java` (`newName`)

**8. Clip handles sit near the screen edge**
- Dragging may trigger the Android back gesture. Needs testing on a phone.
- `view/ClipRangeView.java:126`

## Best practice / nice to have

**1. Slow first load with many videos**
- Nothing shows until every video length is read, and until auto-save (if on) has copied everything.
- Fix: Show the list first, then fill in lengths and copy in the background.
- `ui/TodayFragment.java:178-194`, `ui/SelectActivity.java:104-106`

**2. Fast swiping can make other actions wait**
- Each video starts a frame-reading job. Old jobs are not cancelled and share 3 threads with keep, share and loading.
- Fix: Separate thread for frames; stop early when the token changes.
- `ui/ViewerActivity.java:374`, `utils/Bg.java:11`

**3. Today can reload many times at once**
- An older result can replace a newer one. Add a load counter and ignore old results.
- `ui/TodayFragment.java:171`

**4. Player is kept while the app is in the background**
- Release it in `onStop` and create it again in `onStart` (Media3 advice).
- `ui/ViewerActivity.java:206-217`

**5. Every tick redraws the whole grid**
- Can flicker and lose TalkBack focus. Use `notifyItemChanged` or `DiffUtil`.
- `ui/TileAdapter.java:115`

**6. Accessibility**
- TalkBack and keyboard users cannot choose a clip range. Add accessibility actions. `view/ClipRangeView.java:22`
- The viewer photo has no spoken description. `res/layout/page_viewer.xml`
- Source tabs (36dp) and icon buttons (44dp) are below the 48dp touch size. `ui/TodayFragment.java:277`, `res/values/lumen_dimens.xml`

**7. Time left does not update while the screen stays open**
- Refresh the labels about once a minute. `ui/TodayFragment.java:220`

**8. Back button on Kept, Long video or You closes the app**
- Users expect to return to Today first. `MainActivity.java:129`

**9. Share gives no message if copying the file fails**
- Show a short error. `ui/ShareHelper.java` (`send`)

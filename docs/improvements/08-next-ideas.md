# What to do next

Written 22 Dec 2026 from reading the code. None of this is built. Size: S = hours, M = a day or two, L = longer.

## Do these first

1. **Zoom photos in the viewer** (S-M). Many statuses are text or screenshots, and there is no pinch or double-tap zoom. `ui/ViewerActivity.java` (`PagerAdapter`)
2. **Report hidden errors to Crashlytics** (S). `utils/Bg.java` catches every background error and only writes it to the phone's log, so failed saves in the field are invisible.
3. **Undo after delete** (M). Deleting is final. On Android 11+ move the file to the gallery trash, and offer Undo.
4. **Faster Kept** (M). Each visit asks Android about every file, one by one. Read all the ids in one query. `data/KeptMaintenance.java` (`verified`)

## UX

| Idea | Why | Size |
|---|---|---|
| Show progress for Keep all | The button gives no sign of work until the copy ends | S |
| Rename an album; a visible menu for delete | There is no rename, and delete is a hidden long press | S |
| Play videos when opened (muted or a setting) | Every video needs an extra tap | S |
| Delete old imports from the viewer | Kept asks Android for permission to delete; the viewer only says it failed | S |
| Remind to back up | For example after 50 new items, at most once a month | S |

## Stability

| Idea | Why | Size |
|---|---|---|
| Move folder checks off the main thread | You, Folders and app start look up folders on the UI thread; slow phones can stutter. `StatusRepository.isConnected` | S |
| StrictMode in debug builds | Finds the rest of these | S |
| Test an in-place upgrade from the last Play version in CI | Tests only start from a fresh install | M |
| Device test with a fake status folder | Connect, scan and auto-save have no device test | M |
| Check the time estimate with clock changes | Time left uses the phone clock; a wrong clock hides or invents alerts | S |

## New features

| Idea | Why | Size |
|---|---|---|
| "Bring back old saves": pick Pictures/Lumen | Helps people who reinstalled without a backup, and opens the locked files from report 03 | M |
| Home screen widget: how many vanish soon, Keep all | The main job without opening the app | M |
| Auto-save rules: videos or photos only, size limit, WhatsApp or Business | Auto-save is all or nothing, so it fills the phone | M |
| Slideshow or one joined video from an album | Good for birthdays and trips; the video tools are already in the app | L |
| Share a video from the gallery into Long video | Skips the picker; Lumen is not in the share sheet today | S |
| Automatic monthly backup to a chosen folder | Builds on the new backup | M |
| Hindi and other languages | Only English and Tamil today | M |

## Better not

- Reading deleted messages, saving "view once", or seeing statuses without being seen. These break WhatsApp's rules and risk removal from Play.

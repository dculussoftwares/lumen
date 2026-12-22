# Onboarding and folder access: improvements

## Status now

Updated 22 Dec 2026 (backup, tablets, old saves; not merged yet). Everything below the next line is the ORIGINAL review, kept as a record.

| Item | Status |
|---|---|
| Fix first 1 (Android 7-9 cannot connect) | Done. Tried on an Android 7 emulator |
| Fix first 2 (old folder location) | Done. Android 10 start folder needs a phone |
| Fix first 3-8 | Done. How often ads appear needs a phone |
| Phone: half-done setup, "Connected" after folder removed, error off screen, large font, old saves import | Done |
| Phone: help for hidden folders | OPEN. Menu names differ by phone |
| Phone: Dual / clone WhatsApp | OPEN. Needs a phone |
| Best practice (all) | Done |

---

**Verdict:** Not ready for all phones yet. First-time setup breaks on Android 7 to 9, and can fail on some other phones.

Paths are under `app/src/main/java/com/softwares/bannari/whatstouch/`. Found by reading the code. Nothing was run on a phone.

## Fix first (bugs/crashes)

**1. New users on Android 7 to 9 cannot connect.**
- Wrong: Welcome goes straight to the Folders screen. Storage permission is only asked on the main screen. So the app cannot see WhatsApp and shows "Connect". The picker then rejects the correct folder, because the old path has no `/com.whatsapp/` in it.
- User sees: "That folder has no statuses." They are stuck. Back closes the app. Only opening the app again asks for permission.
- Fix: On Android 9 and older, ask for storage permission from "Connect WhatsApp". Do not open the picker there.
- `onboarding/IntroActivity.java:55`, `MainActivity.java:178`, `models/WhatsappType.java:37`, `data/StatusRepository.java:68`

**2. The old WhatsApp folder location is rejected.**
- Wrong: Only paths containing `/com.whatsapp/` or `/com.whatsapp.w4b/` are accepted. `WhatsApp/Media/.Statuses` is refused. It is accepted as "Dual WhatsApp" instead.
- User sees: "Wrong folder" on the right folder. This affects Android 7 to 9, and Android 10 phones that still use the old location.
- Fix: Also accept `primary:WhatsApp/Media/.Statuses` and `primary:WhatsApp Business/Media/.Statuses`. Open the picker at whichever exists. Test on an Android 10 phone.
- `models/WhatsappType.java:37-46`, `ui/FolderConnector.java:64-65`

**3. The chosen folder can be silently lost.**
- Wrong: Which app you are connecting is kept only in memory (`pending`). If Android rebuilds the screen while the picker is open (rotation, low memory, theme or font change), the choice is thrown away.
- User sees: They tap "Use this folder" and nothing happens.
- Fix: Save `pending` in saved instance state. Test with "Don't keep activities" turned on.
- `ui/FolderConnector.java:36-47`

**4. No error message after a wrong folder on the Today screen.**
- Wrong: Today opens the Folders screen, but that screen does not show the warning or the toast.
- User sees: A new screen with no reason why it failed.
- Fix: Show the message on Today, or pass the error to the Folders screen.
- `ui/TodayFragment.java:474-481`

**5. The "expiring soon" alert never asks for permission (Android 13+).**
- Wrong: The alert is on by default. The "turn on" card shows only when it is off. So permission is never asked unless the user finds the switch in You.
- User sees: No alerts. Statuses vanish.
- Fix: Also show the card when notifications are not allowed. Ask after the first folder is connected.
- `ui/TodayFragment.java:249`, `ui/TodayFragment.java:449-453`

**6. "See all" cannot open a status.**
- Wrong: "See all" asks for view mode, but the screen ignores it and always starts in select mode. Tapping a tile only selects it.
- User sees: They cannot view the rest of their statuses from here.
- Fix: Read the `selecting` value. Open the viewer on tap when it is false.
- `ui/SelectActivity.java:39`, `:73`, `:161`, `ui/TodayFragment.java:147`

**7. "Disconnect" says nothing is connected (Android 7 to 9).**
- Wrong: Rows show "On" through storage permission. Disconnect only counts picked folders.
- User sees: "No folder is connected." next to "On".
- Fix: Hide Disconnect when there are no picked folders.
- `ui/FoldersActivity.java:146`

**8. A full screen ad can appear right after picking the folder.**
- Wrong: The app-open ad shows each time the app comes back to the front. The folder picker is a separate app. Only the Welcome screen is excluded.
- User sees: An ad in the middle of setup. This can also break AdMob rules.
- Fix: Skip the ad when returning from the picker, and during onboarding. How often it appears needs testing on a phone.
- `ads/AppOpenManager.java:46-61`

## Phone compatibility

- **Setup can be left half done.** "Intro done" is saved before any folder is connected. Back on the Folders screen closes the app. Fix: on Back during onboarding, open the main screen. `onboarding/IntroActivity.java:56-58`, `ui/FoldersActivity.java:61`
- **Deleted folder still shows "Connected".** If WhatsApp is reinstalled or the folder moves, the permission can remain and the list is just empty. Fix: if reading the folder fails, show "Reconnect". `data/StatusRepository.java:50-61`, `:196`
- **Some phones may ignore the start folder.** The user may not see `.Statuses`, as it is hidden. Fix: add short help on how to show hidden files. Needs testing on a phone (Xiaomi, Oppo, Vivo, Samsung).
- **Dual / clone WhatsApp may not be reachable.** Many phones keep it in a separate user space the picker cannot open. Needs testing on a phone. Hide the option where it cannot work.
- **Error box may be off screen.** It sits at the bottom of the scroll area. On small phones the user may miss it. Fix: scroll to it, or use a dialog. Needs testing on a phone. `res/layout/activity_folders.xml:172`
- **Large font or landscape.** Some rows have fixed heights (36dp, 44dp), so text may be cut. Use `wrap_content` with `minHeight`. Needs testing on a phone. `res/layout/activity_folders.xml:86`, `:131`, `:223`
- **Old saved statuses on Android 7 to 9.** The import can run before permission is answered. If the folder then looks missing, it is marked done for good. Fix: check permission first. Needs testing on a phone. `data/LegacyImporter.java:63-64`

## Best practice / nice to have

- Ask for read access only when picking a folder. The write flag is not needed to show statuses. Check delete features first. `ui/FolderConnector.java:68-69`, `:86-87`
- If saving the permission fails, do not say "wrong folder". Show a real error. `ui/FolderConnector.java:88-91`
- On Android 7 to 9, do not ask for storage on every screen start. Explain why first. If refused, offer a button to app Settings. `MainActivity.java:84`, `:178-181`
- The path hint always shows `com.whatsapp`. Change it for Business-only users. `ui/FoldersActivity.java:64`
- "USE THIS FOLDER" in the sample looks like a real button. Make it clearly a picture. `res/layout/activity_folders.xml:131-142`
- If WhatsApp is not installed, say so on the Folders screen before opening the picker. `ui/FoldersActivity.java:71-77`
- Keep the selected items on rotation in the select screen. They are lost now. `ui/SelectActivity.java:50`
- Imported old statuses all get today's date as "kept". Use the file date. `data/KeptStore.java:129`, `data/LegacyImporter.java:56`

# Notifications and background work

## Status now

Updated 22 Dec 2026 (backup, tablets, old saves; not merged yet). Everything below the next line is the ORIGINAL review, kept as a record.

| Item | Status |
|---|---|
| 1-4 | Done |
| 5 (phones stop background work) | Done in code. Xiaomi / Samsung need phones |
| 6-12 | Done |

---

**Verdict:** The base is sound (WorkManager, safe PendingIntents, private receivers), but most new users on Android 13+ will never get the expiring alert.

Paths are under `app/src/main/java/com/softwares/bannari/whatstouch/`.

## Fix first

### 1. The alert is "on", but permission is never asked
- **Wrong:** The alert setting is on by default. The app asks for notification permission only when you turn a switch on. On Android 13+ the You tab shows the switch off. The Today card "alert is off" stays hidden, because it checks only the setting.
- **Why it matters:** New users get no alerts and do not know it. The 15-minute scan still runs and uses battery.
- **Fix:** Show the Today card when `!prefs.expiringAlert() || !Notifications.canPost(context)`. Tapping it asks for permission. Ask after a folder is connected, not at first launch. If the user says no, show a way to system settings.
- **Where:** `data/LumenPrefs.java:40`, `ui/TodayFragment.java:249`, `ui/TodayFragment.java:449-462`, `ui/YouFragment.java:108`

### 2. "Keep all" can fail without telling anyone
- **Wrong:** The notification is removed even if some or all copies failed. There is no success message. If nothing is left to keep, the notification stays. Tapping an action does not close it by itself.
- **Why it matters:** The user thinks the status is saved. It may be gone for good.
- **Fix:** Check `r.kept` and `r.failed`. Replace the alert with "Kept 3" or "Could not keep 1, tap to retry". Also clear it when there is nothing to do.
- **Where:** `tasks/ScanWorker.java:58-61`

### 3. Old files count as "about to vanish"
- **Wrong:** A status older than 24 hours has negative time left. It still counts as urgent.
- **Why it matters:** The count can be wrong. An old file that stays in the folder remains the "soonest" one, so the app can stay silent about new urgent statuses.
- **Fix:** In the alert logic, skip items where `timeLeftMs(now) <= 0`. "Keep all" may still save them.
- **Where:** `data/StatusItem.java:69-71`, `tasks/ScanWorker.java:76-86`

### 4. The same batch can alert again and again
- **Wrong:** The app remembers only the soonest expiry time. When that status expires, the next one looks new. If the user swiped the alert away, it comes back.
- **Why it matters:** It feels like spam. Users then turn notifications off.
- **Fix:** Remember which statuses were already alerted (their `key()`). Alert only when a new one becomes urgent, and at most once every few hours.
- **Where:** `tasks/ScanWorker.java:85-106`

## Phone compatibility

### 5. Some phones stop background work (needs testing on a phone)
- **Wrong:** Xiaomi, Redmi, Oppo, Vivo, Realme and some Samsung phones often stop background apps. Android also delays jobs in Doze and for rarely used apps. In the strictest case, once a day. The app does not explain this.
- **Why it matters:** Auto-save and alerts can be hours late or never come. Statuses last only a day.
- **Fix:** Also scan each time the app opens. Show the last scan time. Add a short help text: "Allow background activity / Autostart", with a button to app settings. Do not promise exact timing.
- **Where:** `tasks/BackgroundWork.java:27-31`
- **Test:** Turn auto-save on, close the app, wait a few hours, on at least one Xiaomi and one Samsung.

### 6. Low storage stops the alerts too
- **Wrong:** The whole scan needs "storage not low".
- **Why it matters:** On a full, cheap phone the user gets no warning at all. An alert needs no storage.
- **Fix:** Remove the constraint. Check free space only before copying. Change `KEEP` to `UPDATE`, or existing installs keep the old rule.
- **Where:** `tasks/BackgroundWork.java:28-30`

### 7. Notifications can be in the wrong language
- **Wrong:** The chosen language is applied to screens only. The background scan and channel names use the phone language.
- **Why it matters:** A user who picked Tamil gets English alerts, or the other way round.
- **Fix:** Use per-app languages (see 06-ads-settings.md, item 6). On Android 12 and older, also wrap the worker context with the saved language.
- **Where:** `tasks/ScanWorker.java:94-105`, `notify/Notifications.java:26-32`

## Best practice / nice to have

### 8. Auto-save asks for a permission it does not use
- **Wrong:** Turning on auto-save asks for notifications. Auto-save never sends one. The "Auto-save" channel is created but never used. If denied, the message talks about alerts.
- **Why it matters:** It confuses the user and wastes the one good moment to ask.
- **Fix:** Turn auto-save on without asking. Remove the channel (`deleteNotificationChannel`), or send one quiet summary.
- **Where:** `ui/YouFragment.java:75-79`, `notify/Notifications.java:30-33`

### 9. A blocked channel is not noticed
- **Wrong:** `canPost` checks the app, not the "Expiring soon" channel. The app marks the alert as sent even if the channel is off.
- **Why it matters:** The switch looks on but nothing appears.
- **Fix:** Check the channel importance too. Link to the channel settings.
- **Where:** `notify/Notifications.java:37-43`, `ui/YouFragment.java:135-137`

### 10. "Keep all" and "scan now" are not protected
- **Wrong:** Each tap adds another job. They can run at the same time as the periodic scan.
- **Why it matters:** Extra copying and battery use. A big "Keep all" can be delayed in battery saver.
- **Fix:** Use `enqueueUniqueWork`. Consider `setExpedited` for "Keep all". Below Android 12 it also needs `getForegroundInfo()`, or it can crash.
- **Where:** `tasks/KeepAllReceiver.java:14`, `tasks/BackgroundWork.java:38-40`

### 11. Tapping the alert rebuilds the main screen
- **Wrong:** The intent uses `CLEAR_TOP` without `SINGLE_TOP`.
- **Why it matters:** The screen reloads, and start-up checks run again.
- **Fix:** Add `FLAG_ACTIVITY_SINGLE_TOP`.
- **Where:** `tasks/ScanWorker.java:89-91`

### 12. Background errors are invisible
- **Wrong:** Errors are only written to the local log, then retried.
- **Why it matters:** You will not know that scans fail on some phones.
- **Fix:** Send them to Crashlytics with `recordException`.
- **Where:** `tasks/ScanWorker.java:66-69`

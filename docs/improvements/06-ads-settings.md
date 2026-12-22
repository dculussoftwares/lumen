# Ads and settings

## Status now

Updated 22 Dec 2026 (backup, tablets, old saves; not merged yet). Everything below the next line is the ORIGINAL review, kept as a record.

| Item | Status |
|---|---|
| 1-2 (consent button, app open ad) | Done. Ad timing needs a phone |
| 3 (privacy policy) | Done. Play Data safety form OPEN (Play Console) |
| 4 (analytics before consent) | OPEN. Check consent mode in AdMob console |
| 5 (rating box) | Done: Google review card after saves |
| 6-10 | Done. Consent form on a slow network and Android 7 bars still worth a phone check |
| 11 (ad in selection grid) | OPEN. Needs a phone |
| 12-15 | Done |

---

**Verdict:** Ads are wired carefully in some ways (consent check, test ids in debug, none inside the viewer layout), but app open ads, the missing consent setting and a wrong privacy policy are real risks.

Paths are under `app/src/main/java/com/softwares/bannari/whatstouch/` unless they start with `app/` or `site/`.

## Fix first

### 1. No way to change ad consent
- **Wrong:** The privacy policy says "change that choice later from the app's Settings". There is no such button. The site FAQ says the same.
- **Why it matters:** European users cannot withdraw consent. Google's UMP docs require a visible entry point when the status is `REQUIRED`. AdMob can limit ads, and the policy is false.
- **Fix:** Add a "Privacy choices" row in You. Show it when `getPrivacyOptionsRequirementStatus()` is `REQUIRED`. On tap call `UserMessagingPlatform.showPrivacyOptionsForm`.
- **Where:** `ui/YouFragment.java:56-94`, `ads/MyApplication.java:98-111`, `site/public/privacy.html` ("Ads and your choices")
- Docs: https://developers.google.com/admob/android/privacy

### 2. App open ad shows at bad moments
- **Wrong:** It shows every time the app comes back, on any screen. That includes after the folder picker, after sharing to WhatsApp, after opening system settings, after tapping an ad, and after tapping the expiring alert. It can cover the viewer. There is no time limit between ads.
- **Why it matters:** Users are in the middle of a task. The You tab says "Never in the viewer". Google says not to surprise users with ads, and this can cause bad reviews or an AdMob warning.
- **Fix:** Skip the viewer, Select, Folders and Long video work. Skip once after the app itself opens another screen or after a notification tap. Allow at most one every few hours. Do not show in the first few sessions.
- **Where:** `ads/AppOpenManager.java:47-90`; text at `app/src/main/res/values/strings_lumen.xml:194`
- Docs: https://support.google.com/admob/answer/9341964

### 3. The privacy policy does not match the app
| Policy or site says | The app really does | Fix |
|---|---|---|
| "optional daily reminder" (also "A daily nudge" on the home page) | No daily reminder. Only the "expiring soon" alert. | Rewrite both. |
| Change consent in Settings | Not possible | See item 1. |
| "Lumen can only use the folder you select" | On Android 9 and older it asks for storage read and write and reads WhatsApp folders directly. | Add the storage permission. |
| Saved files stay after uninstall | With "Show in phone gallery" off, copies are inside the app and are deleted on uninstall. | Say so. Also warn in the app. |
| We do not ask for email | Low ratings open an email to `bannarisoftwares@gmail.com`. The policy lists `support@dculus.com`. | Mention feedback email. Use one address. |
| Analytics: app interactions | Also sends chosen language and star rating. | Mention settings and rating. |

- **Why it matters:** A wrong policy can get the app rejected, and users are misled. Also check the Play Data safety form (not checked here).
- **Where:** `site/public/privacy.html`, `site/public/index.html:23`, `data/KeepManager.java:268-283`, `MainActivity.java:101-107`

### 4. Analytics may run before consent (check this)
- **Wrong:** Firebase Analytics starts with the app. The code sets no consent defaults and does not wait for UMP.
- **Why it matters:** For European users this may break Google's EU consent rules.
- **Fix:** Check that your UMP message is set up to send consent mode to Analytics. If not, set the defaults to denied in the manifest for EEA needs and update after consent. **Not verified:** I could not confirm the Android default behaviour from the docs.
- **Where:** `app/src/main/AndroidManifest.xml:25-37`, `ads/MyApplication.java:98-111`

### 5. Rating box filters unhappy users
- **Wrong:** A custom dialog asks for stars first. 4 or more goes to the Play Store. Less goes to email.
- **Why it matters:** This is "rating gating". Google's in-app review guide says not to ask opinion questions before the review card. It is a policy risk. The dialog also has no Tamil text.
- **Fix:** Remove the library. Use Google's In-App Review API after a success, for example after a few saves. Put "Send feedback" in the You tab for everyone.
- **Where:** `MainActivity.java:95-108`, `app/build.gradle` (`awesome-app-rating`)
- Docs: https://developer.android.com/guide/playcore/in-app-review

## Phone compatibility

### 6. Language handling is old and partial
- **Wrong:** An old library changes only the screens. The default is English, even on a Tamil phone. The app is not in Android 13's "App languages" list.
- **Why it matters:** Mixed languages, and Tamil users must find the setting.
- **Fix:** Use `AppCompatDelegate.setApplicationLocales` with a `locales_config`. Default to the phone language. Move the saved choice over once, then remove the library.
- **Where:** `data/LumenPrefs.java:46`, `MainActivity.java:236-241`, `ui/YouFragment.java:183-191`
- Docs: https://developer.android.com/guide/topics/resources/app-languages

### 7. System bars on Android 7 (needs testing on a phone)
- **Wrong:** The theme makes the navigation bar transparent on all versions. Android 7 cannot draw dark navigation icons.
- **Why it matters:** The buttons may be hard to see in light theme.
- **Fix:** Test on API 24-25. If so, use a solid dark bar there (`values-v26` for the transparent one).
- **Where:** `app/src/main/res/values/themes.xml` (`navigationBarColor`), `ads/MyApplication.java:87-96`

### 8. First-run consent form can be lost (needs testing on a phone)
- **Wrong:** Consent is requested from the welcome screen. If the user taps "Connect" before the answer arrives, that screen is closed. The app asks only once per start.
- **Why it matters:** No form and no ads until the next start.
- **Fix:** Request consent from `MainActivity` or `FoldersActivity`, or retry if the screen was closed. Test with UMP's EEA debug setting on a slow network.
- **Where:** `ads/MyApplication.java:45-51`, `ads/MyApplication.java:98-111`

## Best practice / nice to have

### 9. Old test ad id for app open
- **Wrong:** Debug uses `.../3419835294`. Google now lists `ca-app-pub-3940256099942544/9257395921`.
- **Why it matters:** Test ads may stop loading in debug.
- **Fix:** Update it. The native test id in use is the native video one; `.../2247696110` is the plain native one. Add your own phones as test devices for release builds.
- **Where:** `app/src/main/res/values/strings.xml:33-36`
- Docs: https://developers.google.com/admob/android/test-ads

### 10. Ads load twice or for nothing
- **Wrong:** App open has no "loading" flag. Select asks for 3 native ads even when there are fewer than 12 items, so none can show.
- **Why it matters:** Wasted data and a lower AdMob show rate.
- **Fix:** Add an `isLoading` flag. Load native ads only after the list has 12 or more items.
- **Where:** `ads/AppOpenManager.java:101-127`, `ui/SelectActivity.java:105-114`

### 11. Ad in the selection grid (needs testing on a phone)
- **Wrong:** A large ad sits between tiles that users tap quickly.
- **Why it matters:** Accidental clicks. AdMob may count them as invalid.
- **Fix:** Add more space around it, or hide it while items are selected.
- **Where:** `ui/SelectActivity.java:71-90`, `app/src/main/res/layout/tile_ad.xml`

### 12. Update prompt comes back every time
- **Wrong:** If the user says no, the flexible update is offered again on each new main screen, including after a theme change.
- **Why it matters:** Annoying.
- **Fix:** Wait a few days using `clientVersionStalenessDays()`, or save the last prompt time.
- **Where:** `MainActivity.java:199-210`

### 13. Launch count is inflated
- **Wrong:** The rating check runs on each `onCreate`, so rotation and theme changes count as launches.
- **Why it matters:** The rating box shows too early. (Goes away with item 5.)
- **Fix:** Count only when `savedInstanceState == null`.
- **Where:** `MainActivity.java:95-108`

### 14. Settings change lost on rotation
- **Wrong:** The action waiting for the permission answer is kept only in memory.
- **Why it matters:** After rotation, the switch may not turn on.
- **Fix:** Save which switch was pressed in `onSaveInstanceState`.
- **Where:** `ui/YouFragment.java:42-50`

### 15. Dead and old code
- **Wrong:** `nativetemplates/` is not part of the build and uses a very old ad SDK. Extra permissions `ACCESS_WIFI_STATE` and `WAKE_LOCK` are declared by hand.
- **Why it matters:** Confusion, and a longer permission list.
- **Fix:** Delete the folder. Remove `ACCESS_WIFI_STATE`. `WAKE_LOCK` comes from libraries anyway. Later, plan the move to Google's newer ads SDK (the current docs call this one "Legacy").
- **Where:** `settings.gradle`, `nativetemplates/`, `app/src/main/AndroidManifest.xml:16-23`

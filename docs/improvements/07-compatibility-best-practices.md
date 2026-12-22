# Compatibility and best practice

## Status now

Updated 22 Dec 2026 (backup, tablets, old saves; not merged yet). Everything below the next line is the ORIGINAL review, kept as a record.

| Item | Status |
|---|---|
| 1-5 | Done. Signing keys are now in the release environment |
| 6 (tablets, foldables) | Done: text and buttons stay in a centred column (600dp), tab bar too. Tried at 800dp wide on an emulator, not on a real tablet |
| 7-13 | Done |
| 14 (tests) | Done: device tests on Android 7 and 14, and a release start-up check in CI |
| 15 (pin actions) | Done |
| 16 (API key limits) | Done: limited in `infra/gcp/main.tf`. The last infra run on master found no differences |
| 17 (leftovers) | Done |

---

Checked on 21 Dec 2026 by reading the code and the debug APK. Nothing was run on a phone.

## Which phones are supported

- Android 7.0 (API 24) and newer. Target is Android 17 (API 37).
- All common CPU types (arm64, arm 32-bit, x86, x86_64).
- 16 KB memory pages: OK. The only native library in the debug APK is aligned. Check the release build again after library updates.
- Tablets and foldables can install it. The screens are still phone layouts.
- Edge-to-edge (Android 15+): handled in code. No screen is locked to portrait.
- Phones with no Wi-Fi hardware are hidden on Play (see item 4). This is very few devices.
- Real behaviour on each Android version and brand: needs testing.

## Fix first

### 1. Play release notes are broken
- **Wrong:** `whatsnew-en-US` holds `<en-US>` and `<ta-IN>` tags and both languages. The upload step uses the whole file as the English text.
- **Why:** English users may see tags and Tamil text. Play allows 500 characters per language, so the upload may also fail.
- **Fix:** Keep only English in `whatsnew/whatsnew-en-US`. Put Tamil in `whatsnew/whatsnew-ta-IN`. No tags.
- **Where:** `whatsnew/whatsnew-en-US:1-14`, `.github/workflows/deploy.yml:175`

### 2. Signing keys are less protected than the docs say
- **Wrong:** The docs say the keys live in the `release` environment (version tags only). In GitHub they are repository secrets. The `release` environment has none. The repo is public.
- **Why:** Any workflow on any branch in this repo can read the signing key. (Fork pull requests cannot.)
- **Fix:** Move the 4 secrets into the `release` environment. Add `environment: release` to the `build` job. Delete the repository secrets.
- **Where:** `.github/workflows/deploy.yml:93-103`, `docs/RELEASING.md:14`

### 3. The language library is dead
- **Wrong:** `com.akexorcist:localization:1.2.11` is from 2021. Its GitHub repo is archived.
- **Why:** No more fixes for new Android versions. It only changes activity screens. Notifications use the app context, so a user who picks Tamil in the app on an English phone should still get English notifications (needs testing). The app is also not listed in the Android 13+ "App language" setting.
- **Fix:** Use `AppCompatDelegate.setApplicationLocales`. Add `generateLocaleConfig`. Turn on `autoStoreLocales` for Android 12 and older. Move the saved choice over once. For notifications on Android 12 and older, build a localized context.
- **Where:** `app/build.gradle:97`, `MainActivity.java:52` (and the other 4 activities), `tasks/ScanWorker.java:96-103`
- Also: the saved language defaults to `"en"` (`data/LumenPrefs.java:46`). Check what a Tamil phone shows on first start (needs testing).

### 4. Remove permissions you do not use
- **Wrong:** `ACCESS_WIFI_STATE` is declared but no code uses Wi-Fi. `WAKE_LOCK` does not need to be declared by you (libraries add it).
- **Why:** `ACCESS_WIFI_STATE` tells Play the phone must have Wi-Fi.
- **Fix:** Delete both lines. Then check the merged manifest.
- **Where:** `app/src/main/AndroidManifest.xml:19,23`

## Phone compatibility

### 5. Back button does not close select mode
- **Wrong:** There is no back handler anywhere. In the Kept tab, Back during selection or search does not close it first. It leaves the app.
- **Why:** Users expect Back to cancel. They lose their selection.
- **Fix:** Add an `OnBackPressedCallback`. Enable it only while selecting or searching. This also works with predictive back.
- **Where:** `ui/KeptFragment.java:131-134,347`

### 6. Tablets and foldables
- **Wrong:** Grids always have 3 columns. There are no large-screen layouts.
- **Why:** Tiles and buttons get very big. On Android 16+ large screens rotate and resize freely, and on target 37 you cannot opt out.
- **Fix:** Pick the column count from screen width. Limit content width. Test on a tablet, a foldable and split screen.
- **Where:** `ui/KeptFragment.java:108`, `ui/SelectActivity.java:75`

### 7. Keyboard may cover search results (needs testing)
- **Wrong:** The main screen handles system bars but not the keyboard. Other screens get this from `MyApplication`; the main screen opts out.
- **Why:** On Android 15+ the last rows of Kept search can sit under the keyboard.
- **Fix:** Add `Type.ime()` to the bottom inset.
- **Where:** `MainActivity.java:164-173`

### 8. White text on green is a bit faint
- **Wrong:** White on the hero green `#2F9A3C` has 3.6:1 contrast. Normal text needs 4.5:1.
- **Why:** Small text (12-15sp) is hard to read in sunlight or with weak eyes.
- **Fix:** Use a darker green, such as the existing `#1F7A33`.
- **Where:** `res/values/lumen_colors.xml` (`lumen_hero`), `res/layout/fragment_today.xml:146,175,391`

Also test with large font size and Tamil. Some rows have fixed heights (needs testing).

## Best practice / nice to have

### 9. About 7 MB of unused files ship in the app
- **Wrong:** Old images, fonts and animation files are not used anywhere. Examples: `nav_*.webp`, `in_ads_today.webp`, `montserrat_*.ttf`, `raw/strategy.json`, `raw/emptybox.json`, `translate`, `usageaccesshelper`, `counts`.
- **Why:** About 7 of the 8.3 MB of resources. Bigger download, fewer installs on cheap phones.
- **Fix:** Delete them. Then set `shrinkResources = true`.
- **Where:** `app/src/main/res/`, `app/build.gradle:40`

### 10. Unused or old libraries
- `commons-io:2.6` is old (latest 2.22.0). Its only use is in `Util.shareMultipleFiles`, which nothing calls. Delete the method and the library. `utils/Util.java:40`, `app/build.gradle:92`
- `documentfile` and `org.jetbrains:annotations` are not imported anywhere. Remove them. `app/build.gradle:82,95`
- Updates available: Firebase BoM 34.19.0 to 35.3.0 (35 needs minSdk 24, which you have), Ads 25.5.0 to 25.6.0, Glide 5.0.9 to 5.0.10. `app/build.gradle:85,89,93`
- Try removing `android.enableJetifier`, then build (needs testing). `gradle.properties:19`

### 11. Old ProGuard rules
- **Wrong:** Rules for Retrofit, Gson, OkHttp and an `api` package that do not exist. `models.**` and `tasks.**` are kept whole for no reason (no reflection found).
- **Why:** Confusing, and less shrinking.
- **Fix:** Delete them. Keep the line-number rules for Crashlytics. Test the release build.
- **Where:** `app/proguard-rules.pro:29-72`

### 12. `largeHeap`
- **Wrong:** `android:largeHeap="true"`.
- **Why:** It hides memory problems and can make the app slower to clean memory.
- **Fix:** Remove it. Test long video export and big grids on a 2-3 GB phone.
- **Where:** `app/src/main/AndroidManifest.xml:31`

### 13. FileProvider shares too much
- **Wrong:** Paths are `"."`, so the whole shared storage and all app folders can be shared by link.
- **Why:** One bad URI in the code could expose private files.
- **Fix:** List only the folders you share. Test sharing on Android 7-9 and 10+.
- **Where:** `app/src/main/res/xml/provider_paths.xml:3-6`

### 14. Almost no tests
- **Wrong:** Real tests only cover the time-left text. The other two files are templates. CI runs no device test.
- **Why:** Saving, folder access and clip cutting can break unseen.
- **Fix:** Add unit tests for save, keep and clip logic. Add one start-up test on an emulator (API 24 and 37) using the release build.
- **Where:** `app/src/test`, `app/src/androidTest`, `.github/workflows/ci.yml`

### 15. Pin release actions
- **Wrong:** The release workflow uses third-party actions by tag. `web.yml` already pins by commit.
- **Why:** A changed tag could steal the Play login or the build.
- **Fix:** Pin by commit SHA.
- **Where:** `.github/workflows/deploy.yml:140,175`

### 16. Check the Google API key limits
- **Wrong:** `google-services.json` is in a public repo. This is normal for Firebase, but only if the key is limited. I could not check the limits.
- **Fix:** In Google Cloud, limit the key to this package and signing certificate, and to the APIs you need.
- **Where:** `app/google-services.json`

### 17. Leftover files
- `nativetemplates/` is not in the build. It is very old (compileSdk 28). Delete it.
- Eclipse files (`app/.classpath`, `app/.project`, `app/.settings`) can go.
- `README.md` still says WhatsTouch and only explains bundletool.

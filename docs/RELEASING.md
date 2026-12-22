# Releasing Lumen: Status Saver

```bash
git tag v1.1.50 && git push origin v1.1.50   # tag must be on master
```

The `release` workflow (`.github/workflows/deploy.yml`) then: runs tests + lint, builds a **signed** AAB, attaches it and the
R8 mapping to a GitHub Release, and uploads the AAB to the Play **internal** track as a **draft**. Promote it to
production in Play Console. Re-run for an existing tag, or pick another track, via Actions > release > Run workflow
(under *Use workflow from*, select a `v*` tag, not a branch: the `release` environment rejects branches).

Version: `versionName` = tag without `v`; `versionCode = MAJOR*1_000_000 + MINOR*10_000 + PATCH*100 + build`
(build = N of `-rcN`, 99 for a final tag). Local builds default to 1.2.0 / 120099.

Signing secrets are secrets of the `release` environment (`v*` tags only), which the `build` job runs in:
`SIGNING_KEY` (base64 keystore), `ALIAS`, `KEY_STORE_PASSWORD`, `KEY_PASSWORD`. To replace one:
`gh secret set NAME --env release`. They cannot be read back, so keep your own copy of the keystore and passwords.
PRs run `ci.yml` (tests, lint, R8 build).

Play release notes are `whatsnew/whatsnew-<language>` (`en-US`, `ta-IN`): plain text, at most 500 characters each.
Update them before tagging.

Play upload is keyless: the `play-upload` job logs in through GCP Workload Identity Federation as
`play-publisher@lumen-status-saver.iam.gserviceaccount.com`, which only the `release` environment of this repo can
use. The pool and service account are in `infra/seed`, the `release`/`prod` environments are set in the repository settings. That
account must be invited to the Lumen app in Play Console with *Release to testing tracks*.

## Play Console: foreground service declaration

The app has a foreground service (`CutService`) that keeps long jobs running when the person switches apps. Before Play
accepts a release with it, declare both types under **Policy > App content > Foreground service permissions**, each with
a short screen recording:

- `mediaProcessing`: "cuts the person's chosen video into status-length clips".
- `dataSync`: "backs up the person's saved photos and videos to a file they choose, and restores it" (You > Back up
  Kept). Also used for cutting on Android 10 to 14.

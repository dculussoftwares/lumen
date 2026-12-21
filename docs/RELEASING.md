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

The `build` job runs in the `release` environment, so the signing secrets belong there: `SIGNING_KEY` (base64 keystore),
`ALIAS`, `KEY_STORE_PASSWORD`, `KEY_PASSWORD`. While they are still **repository** secrets the release works, but any
workflow on any branch can read them. To move them, set each one with `gh secret set NAME --env release`, run one
release, then delete the repository copy with `gh secret delete NAME`.
PRs run `ci.yml` (tests, lint, R8 build).

Play release notes are `whatsnew/whatsnew-<language>` (`en-US`, `ta-IN`): plain text, at most 500 characters each.
Update them before tagging.

Play upload is keyless: the `play-upload` job logs in through GCP Workload Identity Federation as
`play-publisher-lumen@vesper-prod-31275.iam.gserviceaccount.com`, which only the `release` environment of this repo can
use. The pool, service account and the `release`/`prod` environments are managed in the Vesper repo (`infra/seed`,
`infra/github`). That account must be invited to the Lumen app in Play Console with *Release to testing tracks*.

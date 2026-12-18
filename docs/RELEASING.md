# Releasing Lumen: Status Saver

```bash
git tag v1.1.50 && git push origin v1.1.50   # tag must be on master
```

The `release` workflow (`.github/workflows/deploy.yml`) then: runs tests + lint, builds a **signed** AAB, attaches it and the
R8 mapping to a GitHub Release, and uploads the AAB to the Play **internal** track as a **draft**. Promote it to
production in Play Console. Re-run for an existing tag, or pick another track, via Actions > release > Run workflow.

Version: `versionName` = tag without `v`; `versionCode = MAJOR*1_000_000 + MINOR*10_000 + PATCH*100 + build`
(build = N of `-rcN`, 99 for a final tag). Local builds default to 1.1.49 / 49.

Repo secrets: `SIGNING_KEY` (base64 keystore), `ALIAS`, `KEY_STORE_PASSWORD`, `KEY_PASSWORD`, `SERVICE_ACCOUNT_JSON`
(Play API service account; must have *Release to testing tracks* in Play Console). PRs run `ci.yml` (tests, lint, R8 build).

TODO (like Vesper): replace `SERVICE_ACCOUNT_JSON` with keyless Workload Identity Federation via dculus-infra.

# Lumen: Status Saver

Android app (Java, Android 7.0+) to view and keep WhatsApp and WhatsApp Business statuses, and to cut long videos into
status-length clips. Website: <https://lumen.dculus.com> (source in `site/`).

## Build

Needs JDK 17 or newer (CI uses 21) and Android SDK platform 37.

```bash
./gradlew assembleDebug                  # debug APK
./gradlew testDebugUnitTest lintDebug    # unit tests and lint
./gradlew assembleRelease                # release APK with R8, unsigned on local machines
```

Release process: [docs/RELEASING.md](docs/RELEASING.md). Security reports: [SECURITY.md](SECURITY.md).

## Website

Astro site in `site/`, deployed to Cloudflare by `.github/workflows/web.yml` on merge to `master`. Needs Node 24
(`site/.nvmrc`).

```bash
cd site && npm ci
npm run dev      # http://localhost:4321
npm run check && npm run build
```

## License

[MIT](LICENSE)

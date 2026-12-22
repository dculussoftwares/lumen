#!/usr/bin/env bash
# Installs the release (R8) build on a running emulator and checks that it starts and stays up.
# Unit and device tests use the debug build, so only this catches what shrinking breaks.
set -euo pipefail
APK=app/build/outputs/apk/release/app-release-unsigned.apk
PKG=com.softwares.bannari.whatstouch
BT=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
OUT=$(mktemp -d)
KS="$OUT/smoke.jks"
keytool -genkeypair -keystore "$KS" -storepass android -keypass android -alias smoke -keyalg RSA -validity 1 -dname CN=smoke >/dev/null 2>&1
"$BT"/apksigner sign --ks "$KS" --ks-pass pass:android --key-pass pass:android --out "$OUT/smoke.apk" "$APK"
adb uninstall "$PKG" >/dev/null 2>&1 || true
adb install "$OUT/smoke.apk"
# Play services updates itself on a fresh emulator. When it restarts, Android also kills every app using its fonts, which
# says nothing about this build, so only that case starts the app again. A crash or any other exit fails at once.
for attempt in 1 2 3; do
  adb logcat -c
  adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null
  sleep 20
  # Read into files first: with pipefail, a "grep -q" that stops early makes its pipeline look failed.
  adb logcat -d >"$OUT/log.txt"
  if grep -A12 -E "FATAL EXCEPTION|ANR in $PKG" "$OUT/log.txt" >"$OUT/crash.txt" && grep -q "$PKG" "$OUT/crash.txt"; then
    cat "$OUT/crash.txt"
    exit 1
  fi
  PID=$(adb shell pidof "$PKG" | tr -d '\r') || true
  if [ -n "$PID" ]; then
    echo "release build started"
    exit 0
  fi
  grep -qE "Killing [0-9]+:$PKG/.* in dying proc com\.google\.android\.gms" "$OUT/log.txt" || break
  echo "attempt $attempt: Play services restarted and took the app with it"
done
echo "app is not running"
grep "$PKG" "$OUT/log.txt" | tail -40
exit 1

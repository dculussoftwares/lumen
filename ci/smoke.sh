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
adb logcat -c
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null
sleep 20
if adb logcat -d | grep -E "FATAL EXCEPTION|ANR in $PKG" -A12 | grep -q "$PKG"; then
  adb logcat -d | grep -B2 -A40 "FATAL EXCEPTION"
  exit 1
fi
adb shell ps -A | grep -q "$PKG" || adb shell ps | grep -q "$PKG" || { echo "app is not running"; exit 1; }
echo "release build started"

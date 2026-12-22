#!/usr/bin/env bash
# Runs the device tests on a running emulator. On some fast runners the Android 7 emulator freezes before the first test
# starts and Gradle waits forever. Only that case (no result within the limit) restarts the emulator and tries once more;
# a test that fails is never retried.
set -uo pipefail
LIMIT=${LIMIT:-300} # seconds; a normal run takes about 60

wait_for_boot() {
  timeout 180 bash -c 'adb wait-for-device
    until [ "$(adb shell getprop sys.boot_completed | tr -d "\r")" = 1 ] && adb shell pm path android >/dev/null; do sleep 2; done'
}

run_tests() {
  adb logcat -s TestRunner:I &
  local logcat=$! status=0
  timeout "$LIMIT" ./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.timeout_msec=120000 || status=$?
  kill "$logcat" 2>/dev/null
  return "$status"
}

run_tests
status=$?
[ "$status" -eq 124 ] || exit "$status"

echo "::warning::No result from the emulator after ${LIMIT}s. Restarting it and trying once more."
./gradlew --stop >/dev/null
echo "::group::Emulator state"
timeout 20 adb shell ps | grep -E "whatstouch|gms|dex2oat|system_server|installd| am$|app_process" 
timeout 20 adb logcat -d -t 250
echo "::endgroup::"
timeout 30 adb reboot
sleep 10
wait_for_boot || { echo "::error::The emulator did not come back after a restart."; exit 1; }
run_tests

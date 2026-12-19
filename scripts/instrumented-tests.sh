#!/usr/bin/env bash
#
# Runs the instrumented (Compose UI) tests on a connected device or emulator
# and captures diagnostics when the run hangs or fails.
#
# The hang it guards against: a stuck test run holds the CI job until its
# timeout with no clue where it stopped. On failure the app's thread dump,
# top activity and logcat are written to app/build/instrumented-diagnostics/,
# next to the JUnit reports CI uploads.
#
# Usage:
#   scripts/instrumented-tests.sh [timeout]     # timeout defaults to 10m
#
# Env:
#   ANDROID_HOME / ANDROID_SDK_ROOT   SDK location (Gradle needs one)
#   APP_ID                           application id to dump (default below)

set -uo pipefail

APP_ID="${APP_ID:-com.yungsamd17.singlenote}"
RUN_TIMEOUT="${1:-10m}"
OUT_DIR="${OUT_DIR:-app/build/instrumented-diagnostics}"
mkdir -p "$OUT_DIR"

adb logcat -c || true

status=0
timeout "$RUN_TIMEOUT" ./gradlew --no-daemon :app:connectedDebugAndroidTest || status=$?

if [ "$status" -ne 0 ]; then
  # adb root: the shell user cannot dump another app's stacks. The CI emulator
  # is a google_apis (userdebug) image, so this succeeds there.
  adb root || true
  adb wait-for-device || true
  pid=$(adb shell pidof "$APP_ID" 2>/dev/null | tr -d '\r')
  echo "app pid: ${pid:-none}"
  if [ -n "$pid" ]; then
    adb shell debuggerd -b "$pid" > "$OUT_DIR/thread-dump.txt" 2>&1 || true
  fi
  adb shell dumpsys activity top > "$OUT_DIR/activity.txt" 2>&1 || true
  adb logcat -d > "$OUT_DIR/logcat.txt" || true
fi

exit "$status"

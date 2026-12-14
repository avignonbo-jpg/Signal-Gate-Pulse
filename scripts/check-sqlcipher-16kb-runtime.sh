#!/usr/bin/env bash
# check-sqlcipher-16kb-runtime.sh — 16 KB page emulator runtime evidence.
#
# Runs inside the booted emulator step of the SQLCipher 4.6.1 16 KB workflow.
# It verifies that the emulator really uses 16 KB pages, runs the existing
# instrumented suite with the declared sqlcipher-android 4.6.1 dependency,
# and smokes the debug APK through install, launch, force-stop and relaunch.
# Evidence is written to $RUNNER_TEMP/sqlcipher-461-16kb/ for artifact upload.
#
# Exit code: 0 all checks pass; non-zero on the first failing check.
# Nothing in the repository is modified.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT/android"

OUT="${RUNNER_TEMP:-/tmp}/sqlcipher-461-16kb"
mkdir -p "$OUT"

PKG="com.signalgate.multipoint.pulse"
COMPONENT="$PKG/com.signalgate.pulse.MainActivity"
APK="app/build/outputs/apk/pulse/debug/app-pulse-debug.apk"

PAGE_SIZE="$(adb shell getconf PAGE_SIZE | tr -d '\r\n')"
SDK_LEVEL="$(adb shell getprop ro.build.version.sdk | tr -d '\r\n')"
ABI="$(adb shell getprop ro.product.cpu.abi | tr -d '\r\n')"
{
  echo "PAGE_SIZE=$PAGE_SIZE"
  echo "SDK_LEVEL=$SDK_LEVEL"
  echo "ABI=$ABI"
  echo "SYSTEM_IMAGE=system-images;android-35;google_apis_ps16k;x86_64"
} | tee "$OUT/16kb-environment.txt"
test "$PAGE_SIZE" = "16384"
test "$SDK_LEVEL" = "35"

./gradlew :app:connectedPulseDebugAndroidTest --no-daemon --stacktrace

./gradlew :app:assemblePulseDebug --no-daemon --stacktrace
test -f "$APK"
adb install -r "$APK"

smoke_launch() {
  local label="$1"
  local attempt
  adb shell am force-stop "$PKG"
  adb shell am start -W -n "$COMPONENT" | tee "$OUT/app-launch-$label.txt"

  for attempt in $(seq 1 30); do
    if adb shell pidof "$PKG" | tr -d '\r\n' | tee "$OUT/app-pid-$label.txt" | grep -Eq '^[0-9]+$'; then
      break
    fi
    sleep 1
  done
  grep -Eq '^[0-9]+$' "$OUT/app-pid-$label.txt"

  for attempt in $(seq 1 30); do
    if adb shell run-as "$PKG" ls -l databases > "$OUT/app-databases-$label.txt" 2>&1 &&
       grep -Fq 'secure_signal.db' "$OUT/app-databases-$label.txt"; then
      break
    fi
    sleep 1
  done
  grep -Fq 'secure_signal.db' "$OUT/app-databases-$label.txt"
}

smoke_launch first
smoke_launch second

#!/usr/bin/env bash
# check-sqlcipher-16kb-runtime.sh — 16 KB page emulator runtime evidence.
#
# Runs inside the booted emulator step of the SQLCipher 4.6.1 16 KB workflow.
# It verifies that the emulator really uses 16 KB pages, runs the existing
# instrumented suite with the declared sqlcipher-android 4.6.1 dependency,
# runs the process-death persistence harness, and smokes the debug APK through
# install, launch, force-stop and relaunch.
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
TEST_PKG="$PKG.test"
COMPONENT="$PKG/com.signalgate.pulse.MainActivity"
RUNNER="$TEST_PKG/androidx.test.runner.AndroidJUnitRunner"
APK="app/build/outputs/apk/pulse/debug/app-pulse-debug.apk"
PROCESS_DEATH_TEST="com.signalgate.pulse.database.ProcessDeathPersistenceTest#committedEncryptedWrite_survivesForceStop"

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

./gradlew :app:assemblePulseDebug :app:assemblePulseDebugAndroidTest --no-daemon --stacktrace
test -f "$APK"
TEST_APK="$(find app/build/outputs/apk/androidTest -name '*.apk' -print -quit)"
test -n "$TEST_APK"
test -f "$TEST_APK"
adb install -r "$APK"
adb install -r "$TEST_APK"

run_process_death_phase() {
  local phase="$1"
  local evidence="$OUT/process-death-$phase.txt"
  adb shell am instrument -w \
    -e class "$PROCESS_DEATH_TEST" \
    -e pulse.processDeathPhase "$phase" \
    "$RUNNER" | tee "$evidence"
  grep -Fq 'OK (1 test)' "$evidence"
}

# Lifecycle semantics for AP-10.17: clear app data first so the Keystore-wrapped
# passphrase is created and persisted by the real app startup path. The write
# phase commits a marker source row in the production SQLCipher database. The
# host force-stops the app and waits until the process is gone. The verify phase
# runs in a new process, requires the marker row to survive cold reopen, then
# removes it. Matrix: API 35 x86_64 16 KB emulator only; force-stop, not SIGKILL;
# fresh app data, not an upgraded database. Repeatable because pm clear resets
# data before every run.
run_process_death_check() {
  local attempt
  adb shell am force-stop "$PKG"
  test "$(adb shell pm clear "$PKG" | tr -d '\r\n')" = "Success"

  run_process_death_phase write

  adb shell am force-stop "$PKG"
  for attempt in $(seq 1 30); do
    if ! adb shell pidof "$PKG" | tr -d '\r\n' | grep -Eq '^[0-9]+$'; then
      break
    fi
    sleep 1
  done
  if adb shell pidof "$PKG" | tr -d '\r\n' | grep -Eq '^[0-9]+$'; then
    echo "::error::process-death check: app process is still running after force-stop"
    exit 1
  fi

  run_process_death_phase verify
  adb shell am force-stop "$PKG"
}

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

run_process_death_check
smoke_launch first
smoke_launch second

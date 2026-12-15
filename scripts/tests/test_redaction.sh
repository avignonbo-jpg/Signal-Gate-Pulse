#!/bin/bash
# scripts/redact-phone-numbers.sh and the diagnostic capture scripts that use it.
. "$(dirname "$0")/lib.sh"
HELPER="$REPO_ROOT/scripts/redact-phone-numbers.sh"

if [ ! -f "$HELPER" ]; then
  echo "  FAIL  $HELPER not found"
  exit 1
fi

echo "[redaction] helper self-test"
if bash "$HELPER" --self-test; then
  pass "redact-phone-numbers.sh --self-test"
else
  fail "redact-phone-numbers.sh --self-test"
fi

echo "[redaction] filter output"
assert_eq "$(printf 'Call 555-123-4567' | bash "$HELPER")" "Call [REDACTED-NUMBER]" "dashed number masked on stdin"
assert_eq "$(printf 'Call (555) 123-4567' | bash "$HELPER")" "Call [REDACTED-NUMBER]" "parenthesized number masked on stdin"
assert_eq "$(printf '2026-12-15 10:04:50.123 line' | bash "$HELPER")" "2026-12-15 10:04:50.123 line" "ISO timestamp passes through"
out="$(bash "$HELPER" --nope 2>&1)"; rc=$?
assert_rc "$rc" 2 "unknown option exits 2"
case "$out" in *"Unknown option"*) pass "unknown option says why" ;; *) fail "unknown option says why" ;; esac

echo "[redaction] capture-device-behavior self-test and helper use"
SELFTEST_OUT="$(mktemp)"
trap 'rm -f "$SELFTEST_OUT"' EXIT
if bash "$REPO_ROOT/scripts/capture-device-behavior.sh" --self-test >"$SELFTEST_OUT" 2>&1; then
  pass "capture-device-behavior.sh --self-test"
else
  fail "capture-device-behavior.sh --self-test"
fi
assert_has "$REPO_ROOT/scripts/capture-device-behavior.sh" "redact-phone-numbers.sh" "capture script uses the shared redaction filter"

echo "[redaction] launch capture writes only redacted artifacts"
LAUNCH="$REPO_ROOT/scripts/verify-launch-and-capture.sh"
assert_has "$LAUNCH" 'bash "$REDACT_PHONE_NUMBERS" < /tmp/full_logcat.txt > "$WORKSPACE_DIR/full_logcat.txt"' "full_logcat artifact is filtered"
assert_has "$LAUNCH" 'bash "$REDACT_PHONE_NUMBERS" | tee "$WORKSPACE_DIR/signalgate_diagnostic_logcat.txt"' "diagnostic logcat artifact is filtered"
assert_has "$LAUNCH" 'bash "$REDACT_PHONE_NUMBERS" | tee "$WORKSPACE_DIR/signalgate_screening_log.txt"' "screening log artifact is filtered"
assert_has "$LAUNCH" 'bash "$REDACT_PHONE_NUMBERS" | tee "$WORKSPACE_DIR/workmanager_state.txt"' "WorkManager state artifact is filtered"
if grep -Eq '^cp /tmp/full_logcat\.txt "\$WORKSPACE_DIR/full_logcat\.txt"' "$LAUNCH"; then
  fail "raw full_logcat copy is gone"
else
  pass "raw full_logcat copy is gone"
fi

finish

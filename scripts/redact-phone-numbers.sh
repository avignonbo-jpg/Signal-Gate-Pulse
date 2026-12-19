#!/bin/bash
##############################################################################
# SignalGate Pulse — phone-number redaction filter (stdin to stdout)
#
# Masks phone-number-like strings before diagnostic logs are written to
# artifacts. Covers plain runs of 7+ digits, dashed/dotted/spaced NANP forms,
# parenthesised area codes, and international numbers with a leading +.
# ISO dates/timestamps with colons and dotted version strings are not phone
# shapes and pass through unchanged.
#
# Usage: redact-phone-numbers.sh < input > output
#        redact-phone-numbers.sh --self-test
##############################################################################
set -euo pipefail

redact_stream() {
  sed -E \
    -e 's/\+[0-9]{1,3}[ .-]?[0-9()][0-9 .()-]{4,}[0-9]/[REDACTED-NUMBER]/g' \
    -e 's/\(?[0-9]{3}\)?[ .-][0-9]{3}[ .-][0-9]{4}/[REDACTED-NUMBER]/g' \
    -e 's/\(?[0-9]{3}\)?[ .-][0-9]{4}([^0-9]|$)/[REDACTED-NUMBER]\1/g' \
    -e 's/[0-9]{7,}/[REDACTED-NUMBER]/g'
}

if [ "${1:-}" = "--self-test" ]; then
  failures=0
  check() {
    local label="$1" input="$2" want="$3" got
    got="$(printf '%s' "$input" | redact_stream)"
    if [ "$got" = "$want" ]; then
      echo "PASS: $label"
    else
      echo "FAIL: $label (got: $got)"
      failures=$((failures + 1))
    fi
  }
  check "10-digit number masked" "Call 1234567890" "Call [REDACTED-NUMBER]"
  check "international number masked" "Call +442079460018" "Call [REDACTED-NUMBER]"
  check "dashed number masked" "Call 555-123-4567" "Call [REDACTED-NUMBER]"
  check "dotted number masked" "Call 555.123.4567" "Call [REDACTED-NUMBER]"
  check "spaced number masked" "Call 555 123 4567" "Call [REDACTED-NUMBER]"
  check "parenthesized number masked" "Call (555) 123-4567" "Call [REDACTED-NUMBER]"
  check "international with parentheses masked" "Call +1 (555) 123-4567" "Call [REDACTED-NUMBER]"
  check "local dashed number masked" "Call 555-1234" "Call [REDACTED-NUMBER]"
  check "ordinary text unchanged" "ALLOW tier=CLEAN_UNKNOWN" "ALLOW tier=CLEAN_UNKNOWN"
  check "ISO timestamp unchanged" "2026-12-15 10:04:50.123 line" "2026-12-15 10:04:50.123 line"
  check "version unchanged" "version 1.2.3.4" "version 1.2.3.4"
  [ "$failures" -eq 0 ]
  exit $?
fi

case "${1:-}" in
  "") redact_stream ;;
  -h|--help) sed -n '2,13p' "$0"; exit 0 ;;
  *) echo "Unknown option: $1" >&2; exit 2 ;;
esac

#!/bin/bash
# Runs every scripts/tests/test_*.sh and fails if any of them fail.
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
rc=0
for t in "$HERE"/test_*.sh; do
  echo "=== $(basename "$t")"
  bash "$t" || { echo "*** FAILED: $(basename "$t")"; rc=1; }
done
[ $rc -eq 0 ] && echo "ALL GOVERNANCE TESTS PASSED" || echo "GOVERNANCE TESTS FAILED"
exit $rc

#!/bin/bash
##############################################################################
# SignalGate Pulse — action pin check (Architecture Contract AC-BLD-007)
#
# Every third-party `uses:` reference in .github/workflows must name a full
# 40-hex commit SHA, with an optional trailing `# vN` comment. Tag references
# such as `@v4` fail: a tag can move to different code.
#
# Usage: check-action-pins.sh [WORKFLOW_DIR]
# Exit: 0 all pinned, 1 unpinned or no references, 2 usage error
##############################################################################
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="${PULSE_ROOT:-$(cd "$HERE/.." && pwd)}"
WF_DIR="${1:-$ROOT/.github/workflows}"

if [ ! -d "$WF_DIR" ]; then
  echo "no workflow directory: $WF_DIR" >&2
  exit 2
fi

FAIL=0
COUNT=0
for f in "$WF_DIR"/*.yml "$WF_DIR"/*.yaml; do
  [ -f "$f" ] || continue
  while IFS=: read -r line_no content; do
    COUNT=$((COUNT + 1))
    value="${content#*uses:}"
    value="$(printf '%s' "$value" | sed -E 's/[[:space:]]+#.*$//; s/^[[:space:]]+//; s/[[:space:]]+$//')"
    case "$value" in
      ./*|../*) continue ;;
    esac
    if ! printf '%s' "$value" | grep -Eq '^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+(/[^@[:space:]]+)?@[0-9a-f]{40}$'; then
      echo "::error file=${f#$ROOT/},line=$line_no::action is not pinned to a full commit SHA: $value"
      FAIL=1
    fi
  done < <(grep -nE '^[[:space:]]*(-[[:space:]]*)?uses:' "$f")
done

if [ "$COUNT" -eq 0 ]; then
  echo "FAIL: no uses: references found in $WF_DIR"
  exit 1
fi
if [ "$FAIL" -ne 0 ]; then
  echo "FAIL: at least one action reference is not pinned to a full commit SHA."
  exit 1
fi
echo "OK: all $COUNT action references use a full commit SHA."

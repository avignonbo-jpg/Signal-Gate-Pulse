#!/bin/bash
##############################################################################
# SignalGate Pulse — record one work item
#
# Appends ONE entry to PROJECT_LEDGER.md (newest first, append-only), adds ONE row
# to the "Changes since snapshot" table in Source-Of-Truth.md, runs the ledger gate,
# then runs any executable hooks in scripts/termux/hooks.d/. It never commits and
# never pushes. This is the interface an automated build process calls after each
# task, so every recorded item goes through the same checked path.
#
# Usage:
#   pulse-record.sh --title T --who W --what W --files F --scope S \
#                   --validation V --status ST [--signature SIG] [--date YYYY-MM-DD] \
#                   [--commit SHA] [--base REF] [--dry-run] [--no-hooks]
#
# Exit codes: 0 recorded; 2 bad usage; 3 a hook failed (ledger and SoT ARE written);
#             4 the ledger gate rejected the entry (both files restored);
#             5 an entry with this title already exists (nothing changed).
# Environment: PULSE_ROOT overrides the repository root (used by the tests).
##############################################################################
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=lib-governance.sh
. "$HERE/lib-governance.sh"

ROOT="${PULSE_ROOT:-$(git rev-parse --show-toplevel 2>/dev/null || (cd "$HERE/../.." && pwd))}"
TITLE=""; WHO=""; WHAT=""; FILES=""; SCOPE=""; VALID=""; STATUS=""; SIG=""; DATE=""; COMMIT=""; BASE=""
DRY=0; HOOKS=1
die() { echo "pulse-record: $*" >&2; exit 2; }
while [ $# -gt 0 ]; do
  case "$1" in
    --title) TITLE="${2-}"; shift 2;; --who) WHO="${2-}"; shift 2;; --what) WHAT="${2-}"; shift 2;;
    --files) FILES="${2-}"; shift 2;; --scope) SCOPE="${2-}"; shift 2;; --validation) VALID="${2-}"; shift 2;;
    --status) STATUS="${2-}"; shift 2;; --signature) SIG="${2-}"; shift 2;; --date) DATE="${2-}"; shift 2;;
    --commit) COMMIT="${2-}"; shift 2;; --base) BASE="${2-}"; shift 2;;
    --dry-run) DRY=1; shift;; --no-hooks) HOOKS=0; shift;;
    *) die "unknown argument: $1";;
  esac
done
for v in TITLE WHO WHAT FILES SCOPE VALID STATUS; do [ -n "${!v}" ] || die "missing --$(echo "$v" | tr 'A-Z' 'a-z')"; done
[ -n "$DATE" ] || DATE="$(date +%F)"
[[ "$DATE" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}$ ]] || die "--date must be YYYY-MM-DD"
[ -n "$SIG" ] || SIG="$WHO — $DATE"
[ -n "$COMMIT" ] || COMMIT="$(git -C "$ROOT" rev-parse --short HEAD 2>/dev/null || echo none)"
[ -n "$BASE" ] || BASE="HEAD"

LEDGER="$ROOT/PROJECT_LEDGER.md"; SOT="$ROOT/Source-Of-Truth.md"
[ -f "$LEDGER" ] || die "no PROJECT_LEDGER.md in $ROOT"
[ -f "$SOT" ] || die "no Source-Of-Truth.md in $ROOT"

ENT="$(mktemp)"
{
  echo "$DATE — $TITLE"
  echo "Who: $WHO"
  echo "What: $WHAT"
  echo "Files touched: $FILES"
  echo "Scope: $SCOPE"
  echo "Validation status: $VALID"
  echo "Status: $STATUS"
  echo "Signature: $SIG"
} > "$ENT"

if [ "$DRY" -eq 1 ]; then cat "$ENT"; rm -f "$ENT"; exit 0; fi

BK_L="$(mktemp)"; BK_S="$(mktemp)"; cp "$LEDGER" "$BK_L"; cp "$SOT" "$BK_S"
restore() { cp "$BK_L" "$LEDGER"; cp "$BK_S" "$SOT"; }
cleanup() { rm -f "$ENT" "$BK_L" "$BK_S"; }

gov_ledger_insert "$LEDGER" "$ENT"; rc=$?
if [ $rc -eq 10 ]; then echo "pulse-record: an entry titled '$TITLE' already exists; nothing changed" >&2; cleanup; exit 5; fi
if [ $rc -ne 0 ]; then restore; cleanup; die "could not insert into the ledger (code $rc)"; fi
gov_sot_append_row "$SOT" "$DATE" "$TITLE" "$COMMIT" "$FILES" || true

# The ledger gate only inspects COMMITTED changes (git diff BASE HEAD), so running it
# against uncommitted edits would check nothing. Validate in a throwaway clone where the
# new ledger and SoT are committed on top of BASE, then run the real gate there.
GATE_REL="scripts/check-ledger-updated.sh"
if git -C "$ROOT" rev-parse --verify "$BASE^{commit}" >/dev/null 2>&1 && [ -f "$ROOT/$GATE_REL" ]; then
  BASE_SHA="$(git -C "$ROOT" rev-parse "$BASE^{commit}")"
  CL="$(mktemp -d)"; GOUT="$(mktemp)"
  if git clone -q --shared "$ROOT" "$CL" >/dev/null 2>&1 \
     && cp "$LEDGER" "$CL/PROJECT_LEDGER.md" && cp "$SOT" "$CL/Source-Of-Truth.md" \
     && [ -f "$CL/$GATE_REL" ]; then
    ( cd "$CL" && git add PROJECT_LEDGER.md Source-Of-Truth.md \
        && git -c user.name=pulse-record -c user.email=pulse-record@localhost commit -q --allow-empty -m "pulse-record gate check" \
        && bash "$GATE_REL" "$BASE_SHA" ) > "$GOUT" 2>&1
    grc=$?
  else
    grc=99
  fi
  if [ "$grc" -eq 99 ]; then
    echo "pulse-record: warning: could not set up the gate check clone (is $GATE_REL committed?); gate skipped" >&2
  elif [ "$grc" -ne 0 ]; then
    echo "pulse-record: the ledger gate rejected this entry; files restored" >&2
    sed 's/^/    /' "$GOUT" | tail -8 >&2
    rm -rf "$CL" "$GOUT"; restore; cleanup; exit 4
  fi
  rm -rf "$CL" "$GOUT"
else
  echo "pulse-record: warning: no git base or no $GATE_REL; ledger gate skipped" >&2
fi

echo "recorded: $DATE — $TITLE"
if [ "$HOOKS" -eq 1 ]; then
  export PULSE_ROOT="$ROOT" PULSE_ENTRY_DATE="$DATE" PULSE_ENTRY_TITLE="$TITLE" PULSE_ENTRY_FILES="$FILES" \
         PULSE_ENTRY_COMMIT="$COMMIT" PULSE_ENTRY_STATUS="$STATUS" PULSE_ENTRY_SCOPE="$SCOPE"
  gov_run_hooks "$HERE/hooks.d" || { cleanup; exit 3; }
fi
cleanup
exit 0

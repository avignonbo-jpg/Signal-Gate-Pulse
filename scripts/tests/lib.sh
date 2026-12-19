#!/bin/bash
# Shared helpers for the governance shell tests. Plain bash; no bats required.
T_PASS=0; T_FAIL=0
REPO_ROOT="${PULSE_ROOT:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)}"
pass() { T_PASS=$((T_PASS + 1)); echo "  ok    $1"; }
fail() { T_FAIL=$((T_FAIL + 1)); echo "  FAIL  $1"; }
assert_eq() { if [ "$1" = "$2" ]; then pass "$3"; else fail "$3 (expected '$2', got '$1')"; fi; }
assert_rc() { if [ "$1" -eq "$2" ]; then pass "$3"; else fail "$3 (expected exit $2, got $1)"; fi; }
assert_has() { if grep -Fq -- "$2" "$1"; then pass "$3"; else fail "$3 ('$2' not found in $1)"; fi; }
assert_lacks() { if grep -Fq -- "$2" "$1"; then fail "$3 ('$2' unexpectedly in $1)"; else pass "$3"; fi; }
assert_same_file() { if cmp -s "$1" "$2"; then pass "$3"; else fail "$3 (files differ)"; fi; }
finish() { echo "  -> $T_PASS passed, $T_FAIL failed"; [ "$T_FAIL" -eq 0 ]; }

# mk_repo <dir>: a throwaway git repo holding the REAL gate script, the REAL recording
# tools, a small ledger (preamble + two entries) and a small SoT, committed as HEAD.
mk_repo() {
  local d="$1"
  mkdir -p "$d/scripts/termux/hooks.d"
  cp "$REPO_ROOT/scripts/check-ledger-updated.sh" "$d/scripts/"
  cp "$REPO_ROOT/scripts/termux/lib-governance.sh" "$REPO_ROOT/scripts/termux/pulse-record.sh" "$d/scripts/termux/"
  chmod +x "$d/scripts/termux/"*.sh "$d/scripts/check-ledger-updated.sh"
  cat > "$d/PROJECT_LEDGER.md" <<'LEDGER'
# Project Ledger

Frozen preamble. Everything above the first dated entry must never change.

2026-12-02 — Newer sample entry
Who: Tester
What: Newer.
Files touched: a
Scope: s
Validation status: v
Status: done
Signature: Tester — 2026-12-02

2026-10-28 — Older sample entry
Who: Tester
What: Older.
Files touched: b
Scope: s
Validation status: v
Status: done
Signature: Tester — 2026-10-28
LEDGER
  printf '# SoT\n\nBody line.\n\n## Changes since snapshot\n\n| Date | Ledger entry title | Commit | Files |\n|---|---|---|---|\n' > "$d/Source-Of-Truth.md"
  ( cd "$d" && git init -q && git -c user.name=t -c user.email=t@t add -A && git -c user.name=t -c user.email=t@t commit -q -m base )
}
rec() { # rec <dir> <title> [extra args...] : run the real recorder in <dir>
  local d="$1" t="$2"; shift 2
  ( cd "$d" && PULSE_ROOT="$d" bash scripts/termux/pulse-record.sh --title "$t" --who "Tester" --what "Did a thing." \
      --files "x.md" --scope "test only" --validation "sandbox" --status "recorded" --date 2026-12-10 "$@" )
}

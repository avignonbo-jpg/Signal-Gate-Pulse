#!/bin/bash
##############################################################################
# SignalGate Pulse — governance helpers (sourced, not executed)
#
# Shared by scripts/termux/pulse-record.sh and the one-time installer so there is
# exactly one code path that edits PROJECT_LEDGER.md and Source-Of-Truth.md.
# Every function is covered by scripts/tests/.
##############################################################################

# gov_ledger_insert <ledger> <entry-file>
#   Inserts the entry (first line "YYYY-MM-DD — Title") above the newest existing
#   entry, which is exactly what scripts/check-ledger-updated.sh requires.
#   Returns 0 inserted, 10 an entry with the same title already exists, 11 the
#   ledger has no dated entry to insert above.
gov_ledger_insert() {
  local ledger="$1" ent="$2" title line tmp
  title="$(head -1 "$ent" | sed -E 's/^[0-9]{4}-[0-9]{2}-[0-9]{2} — //')"
  if grep -Fq -- " — $title" "$ledger"; then return 10; fi
  line="$(grep -nE '^[0-9]{4}-[0-9]{2}-[0-9]{2} — ' "$ledger" | head -1 | cut -d: -f1)"
  [ -n "$line" ] || return 11
  tmp="$(mktemp)"
  { head -n $((line - 1)) "$ledger"; cat "$ent"; echo; tail -n +"$line" "$ledger"; } > "$tmp"
  cp "$tmp" "$ledger"
  rm -f "$tmp"
}

# gov_cell <text> : one-line, pipe-safe table cell
gov_cell() { printf '%s' "$1" | tr '\r\n' '  ' | sed 's/|/\\|/g; s/  */ /g; s/^ //; s/ $//'; }

# gov_sot_append_row <sot> <date> <title> <commit> <files>
#   Appends one row to the "Changes since snapshot" table, creating the section
#   if it is missing. Never edits an existing row. Returns 0 appended, 10 a row
#   with the same title already exists. The section must stay last in the file.
gov_sot_append_row() {
  local f="$1" date="$2" title commit files row
  title="$(gov_cell "$3")"; commit="$(gov_cell "$4")"; files="$(gov_cell "$5")"
  if ! grep -q '^## Changes since snapshot' "$f"; then
    printf '\n## Changes since snapshot\n\n| Date | Ledger entry title | Commit | Files |\n|---|---|---|---|\n' >> "$f"
  fi
  if grep -Fq -- "| $title |" "$f"; then return 10; fi
  row="| $date | $title | $commit | $files |"
  if [ -n "$(tail -c1 "$f")" ]; then printf '\n' >> "$f"; fi
  printf '%s\n' "$row" >> "$f"
}

# gov_run_hooks <dir>
#   Runs every executable *.sh in <dir>, in name order, after an entry is recorded.
#   Entry fields arrive as PULSE_ENTRY_* environment variables. Non-executable
#   files (for example README.md) are ignored. Returns 3 on the first failure.
gov_run_hooks() {
  local dir="$1" f
  [ -d "$dir" ] || return 0
  for f in "$dir"/*.sh; do
    [ -f "$f" ] && [ -x "$f" ] || continue
    echo "hook: $(basename "$f")"
    "$f" || { echo "hook failed: $(basename "$f")" >&2; return 3; }
  done
  return 0
}

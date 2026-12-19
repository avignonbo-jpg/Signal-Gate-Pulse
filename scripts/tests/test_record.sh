#!/bin/bash
# pulse-record.sh: ledger insertion, SoT row, gate enforcement, rollback, idempotency, hooks.
. "$(dirname "$0")/lib.sh"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
R="$TMP/r"; mk_repo "$R"
cp "$R/PROJECT_LEDGER.md" "$TMP/ledger.before"; cp "$R/Source-Of-Truth.md" "$TMP/sot.before"

echo "[record] happy path"
rec "$R" "First recorded item" >"$TMP/out" 2>&1; assert_rc $? 0 "recorder exits 0"
assert_eq "$(grep -nE '^[0-9]{4}-[0-9]{2}-[0-9]{2} — ' "$R/PROJECT_LEDGER.md" | head -1 | cut -d: -f2-)" "2026-12-10 — First recorded item" "new entry is the newest (top) entry"
assert_has "$R/PROJECT_LEDGER.md" "Signature: Tester — 2026-12-10" "default signature is who + date"
tail -n +"$(grep -n '^2026-12-02 — ' "$R/PROJECT_LEDGER.md" | cut -d: -f1)" "$R/PROJECT_LEDGER.md" > "$TMP/old.tail"
tail -n +"$(grep -n '^2026-12-02 — ' "$TMP/ledger.before" | cut -d: -f1)" "$TMP/ledger.before" > "$TMP/old.expected"
assert_same_file "$TMP/old.tail" "$TMP/old.expected" "all older entries are byte-for-byte unchanged"
head -n 3 "$R/PROJECT_LEDGER.md" > "$TMP/pre.now"; head -n 3 "$TMP/ledger.before" > "$TMP/pre.was"
assert_same_file "$TMP/pre.now" "$TMP/pre.was" "preamble is byte-for-byte unchanged"
assert_has "$R/Source-Of-Truth.md" "| 2026-12-10 | First recorded item |" "SoT row appended"
( cd "$R" && PREV="$(git rev-parse HEAD)" && git add -A && git -c user.name=t -c user.email=t@t commit -q -m rec \
    && bash scripts/check-ledger-updated.sh "$PREV" >/dev/null 2>&1 ); assert_rc $? 0 "real ledger gate accepts the committed result"

echo "[record] idempotency"
cp "$R/PROJECT_LEDGER.md" "$TMP/l1"; cp "$R/Source-Of-Truth.md" "$TMP/s1"
rec "$R" "First recorded item" >"$TMP/out" 2>&1; assert_rc $? 5 "same title exits 5"
assert_same_file "$R/PROJECT_LEDGER.md" "$TMP/l1" "ledger untouched on duplicate"
assert_same_file "$R/Source-Of-Truth.md" "$TMP/s1" "SoT untouched on duplicate"

echo "[record] pipe characters cannot break the SoT table"
rec "$R" "Title with | pipe" --files "a|b" >"$TMP/out" 2>&1; assert_rc $? 0 "title containing a pipe records"
assert_has "$R/Source-Of-Truth.md" 'Title with \| pipe' "pipe escaped in the SoT row"

echo "[record] dry run writes nothing"
cp "$R/PROJECT_LEDGER.md" "$TMP/l2"
rec "$R" "Dry run only" --dry-run >"$TMP/out" 2>&1; assert_rc $? 0 "dry run exits 0"
assert_same_file "$R/PROJECT_LEDGER.md" "$TMP/l2" "dry run leaves the ledger alone"
assert_has "$TMP/out" "Signature:" "dry run prints the entry"

echo "[record] bad input"
( cd "$R" && PULSE_ROOT="$R" bash scripts/termux/pulse-record.sh --title only >/dev/null 2>&1 ); assert_rc $? 2 "missing fields exit 2"
rec "$R" "Bad date" --date 10-12-2026 >/dev/null 2>&1; assert_rc $? 2 "malformed date exits 2"

echo "[record] gate rejection restores both files (negative control)"
# Tamper the committed preamble AFTER the base commit so the real gate must object.
sed -i 's/^Frozen preamble\./Frozen preamble, edited./' "$R/PROJECT_LEDGER.md"
cp "$R/PROJECT_LEDGER.md" "$TMP/l3"; cp "$R/Source-Of-Truth.md" "$TMP/s3"
rec "$R" "Should be rejected" >"$TMP/out" 2>&1; assert_rc $? 4 "gate rejection exits 4"
assert_same_file "$R/PROJECT_LEDGER.md" "$TMP/l3" "ledger restored after rejection"
assert_same_file "$R/Source-Of-Truth.md" "$TMP/s3" "SoT restored after rejection"
( cd "$R" && git checkout -q -- PROJECT_LEDGER.md )

echo "[record] hooks"
cat > "$R/scripts/termux/hooks.d/10-mark.sh" <<'H'
#!/bin/bash
echo "$PULSE_ENTRY_TITLE|$PULSE_ENTRY_DATE|$PULSE_ENTRY_COMMIT" > "$PULSE_ROOT/hook.out"
H
chmod +x "$R/scripts/termux/hooks.d/10-mark.sh"
printf 'ignored\n' > "$R/scripts/termux/hooks.d/20-not-executable.sh"
rec "$R" "Entry with hook" --commit abc1234 >"$TMP/out" 2>&1; assert_rc $? 0 "recorder exits 0 with a hook"
assert_eq "$(cat "$R/hook.out" 2>/dev/null)" "Entry with hook|2026-12-10|abc1234" "hook received entry fields"
assert_lacks "$TMP/out" "20-not-executable" "non-executable hook ignored"
rec "$R" "Entry with no hooks" --no-hooks >"$TMP/out" 2>&1; assert_lacks "$TMP/out" "hook:" "--no-hooks skips hooks"
printf '#!/bin/bash\nexit 7\n' > "$R/scripts/termux/hooks.d/30-fail.sh"; chmod +x "$R/scripts/termux/hooks.d/30-fail.sh"
rec "$R" "Entry with failing hook" >"$TMP/out" 2>&1; assert_rc $? 3 "failing hook exits 3"
assert_has "$R/PROJECT_LEDGER.md" "— Entry with failing hook" "entry stays written when a hook fails"
finish

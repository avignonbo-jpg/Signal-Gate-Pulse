#!/bin/bash
# check-contract.sh: passes on the real contract; each kind of damage is caught.
. "$(dirname "$0")/lib.sh"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
CHK="$REPO_ROOT/scripts/check-contract.sh"
C="$REPO_ROOT/Architecture-Contract.md"; S="$REPO_ROOT/Source-Of-Truth.md"
run() { bash "$CHK" --contract "$1" --sot "${S}" "${@:2}" >"$TMP/o" 2>&1; }

echo "[contract] the real contract"
run "$C"; assert_rc $? 0 "real contract passes"
n="$(grep -cE '^\*\*AC-[A-Z]+-[0-9]{3}\*\* — ' "$C")"; [ "$n" -gt 0 ] && pass "contract defines $n rules" || fail "no rules found"

echo "[contract] each kind of damage is caught"
cp "$C" "$TMP/c.md"; sed -i -E '0,/Totals: [0-9]+ rules/s//Totals: 999 rules/' "$TMP/c.md"
run "$TMP/c.md"; assert_rc $? 1 "wrong Totals line fails"; assert_has "$TMP/o" "Totals line says" "message names the Totals line"
cp "$C" "$TMP/c.md"; first="$(grep -m1 -E '^\| AC-[A-Z]+-[0-9]{3} \| [A-Z-]+ \|' "$TMP/c.md")"; grep -vFx -- "$first" "$TMP/c.md" > "$TMP/c2.md"
run "$TMP/c2.md"; assert_rc $? 1 "a register row removed fails"
cp "$C" "$TMP/c.md"; rule="$(grep -m1 -E '^\*\*AC-[A-Z]+-[0-9]{3}\*\* — ' "$TMP/c.md")"; printf '\n%s\n' "$rule" >> "$TMP/c.md"
run "$TMP/c.md"; assert_rc $? 1 "a duplicated rule definition fails"; assert_has "$TMP/o" "more than once" "message says duplicated"
cp "$C" "$TMP/c.md"; printf '\nSee also AC-ZZZ-999.\n' >> "$TMP/c.md"
run "$TMP/c.md"; assert_rc $? 1 "a citation of an undefined rule fails"; assert_has "$TMP/o" "AC-ZZZ-999" "message names the dangling rule"
cp "$C" "$TMP/c.md"; sed -i -E '0,/^\| (AC-[A-Z]+-[0-9]{3}) \| ([A-Z-]+) \| /s//| \1 | \2 | NV-999, /' "$TMP/c.md"
run "$TMP/c.md"; assert_rc $? 1 "an evidence ID missing from the SoT fails"; assert_has "$TMP/o" "NV-999" "message names the evidence ID"
cp "$C" "$TMP/c.md"; sed -i -E '0,/^- Severity:/{/^- Severity:/d}' "$TMP/c.md"
run "$TMP/c.md"; assert_rc $? 1 "a missing Severity line fails"
cp "$C" "$TMP/c.md"; sed -i -E '0,/^(\| AC-[A-Z]+-[0-9]{3} \| )COMPLIANT( \| )/s//\1NON-COMPLIANT\2/' "$TMP/c.md"
run "$TMP/c.md"; assert_rc $? 1 "a status changed without updating Totals fails"

echo "[contract] plan citations"
id="$(grep -m1 -oE '^\*\*AC-[A-Z]+-[0-9]{3}' "$C" | tr -d '*')"
printf 'Step cites %s.\n' "$id" > "$TMP/plan-ok.md"; run "$C" --plan "$TMP/plan-ok.md"; assert_rc $? 0 "plan citing a defined rule passes"
printf 'Step cites AC-017 and %s.\n' "$id" > "$TMP/plan-bad.md"; run "$C" --plan "$TMP/plan-bad.md"; assert_rc $? 1 "plan citing AC-017 fails"; assert_has "$TMP/o" "AC-017" "message names it"

echo "[contract] usage errors"
bash "$CHK" --contract "$TMP/none.md" >/dev/null 2>&1; assert_rc $? 2 "missing file exits 2"
bash "$CHK" --bogus >/dev/null 2>&1; assert_rc $? 2 "unknown option exits 2"
finish

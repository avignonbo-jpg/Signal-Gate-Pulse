#!/bin/bash
# The three Source-Of-Truth corrections from the verification pass, checked against source.
. "$(dirname "$0")/lib.sh"
cd "$REPO_ROOT" || exit 1
SOT=Source-Of-Truth.md
row() { grep -E "^  $1 " "$SOT" | head -1 | sed 's/  */ /g'; }
pkgof() { grep -m1 -E '^\s*package ' "$1" | sed -E 's/^\s*package\s+//; s/\s+$//'; }

VM="$(find android/app/src/main -name BlockedNumbersViewModel.kt | head -1)"
TEST="$(find android/app/src/test -name ScreeningServiceDeadlineTest.kt | head -1)"
echo "[sot] K-060 and K-102 package cells match the real files"
r60="$(row K-060)"; r102="$(row K-102)"
assert_has <(echo "$r60") "\`$(pkgof "$VM")\`" "K-060 package equals BlockedNumbersViewModel.kt's package"
assert_lacks <(echo "$r60") "ABSENT" "K-060 no longer says ABSENT"
assert_has <(echo "$r102") "\`$(pkgof "$TEST")\`" "K-102 package equals ScreeningServiceDeadlineTest.kt's package"
assert_lacks <(echo "$r102") "ABSENT" "K-102 no longer says ABSENT"

echo "[sot] K-039 row is repaired"
r39="$(row K-039)"
assert_has <(echo "$r39") "VERIFIED-BY-CODE" "K-039 status intact"
assert_has <(echo "$r39") "CallLogRepository.kt:8" "K-039 evidence cell intact"
# The damaged row read "this is  ata V   ERIFIED-BY-CODE": letters of two cells interleaved.
assert_lacks <(echo "$r39") "this is ata" "K-039 description no longer loses the word 'data'"
assert_lacks <(echo "$r39") " ERIFIED-BY-CODE" "K-039 status cell no longer loses its first letter"
assert_has <(echo "$r39") "this is data VERIFIED-BY-CODE" "K-039 description and status cells are separate again"
assert_has "$SOT" "the write chokepoint for" "K-039 description reads cleanly"
grep -Fq "write chokepoint for CallLogEntry" android/app/src/main/java/com/signalgate/pulse/database/repositories/CallLogRepository.kt \
  && pass "K-039 wording is what the source's own KDoc says" || fail "source KDoc no longer matches K-039 wording"

echo "[sot] audit-supplied facts are no longer marked as code-verified"
for k in S1-001 S1-005 S1-015; do
  assert_has <(row $k) "OBSERVED-IN-AUDIT" "$k status is OBSERVED-IN-AUDIT"
  assert_lacks <(row $k) "VERIFIED-BY-CODE" "$k is not VERIFIED-BY-CODE"
done
assert_has "$SOT" "\`OBSERVED-IN-AUDIT\` (observed during the audit run" "legend defines the new status"
finish

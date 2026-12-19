#!/bin/bash
# Document layout: what may sit at the repository root, the archive index, banners, README.
# If you add a root document on purpose, add it to ALLOWED below in the same change.
. "$(dirname "$0")/lib.sh"
cd "$REPO_ROOT" || exit 1
ALLOWED="README.md PROJECT_LEDGER.md Architecture-Contract.md Source-Of-Truth.md Build-Plan.md CONTRACT-CLAUSE-SECURITY-FAILURE.md"

echo "[layout] root documents"
extra=""
for f in *.md *.txt; do
  [ -e "$f" ] || continue
  case " $ALLOWED " in *" $f "*) ;; *) extra="$extra $f";; esac
done
assert_eq "${extra# }" "" "no unlisted document at the root${extra:+ (found:$extra)}"
for f in $ALLOWED; do [ -f "$f" ] && pass "root has $f" || fail "root is missing $f"; done

echo "[layout] archive index"
IDX="docs/archive/README.md"
[ -f "$IDX" ] || { fail "$IDX missing"; finish; exit 1; }
listed=0; bad=0
while IFS= read -r line; do
  case "$line" in '| `'*) ;; *) continue;; esac
  name="$(printf '%s' "$line" | awk -F'`' '{print $2}')"
  sum="$(printf '%s' "$line" | awk -F'`' '{print $4}')"
  listed=$((listed + 1))
  if [ ! -f "docs/archive/$name" ]; then fail "indexed file missing: $name"; bad=1; continue; fi
  actual="$(sha256sum "docs/archive/$name" | cut -d' ' -f1)"
  [ "$actual" = "$sum" ] || { fail "checksum mismatch: $name"; bad=1; }
done < "$IDX"
[ "$listed" -gt 0 ] && pass "archive index lists $listed file(s)" || fail "archive index lists nothing"
[ "$bad" -eq 0 ] && pass "every indexed file exists with a matching sha256"
unlisted=""
for f in docs/archive/*; do
  b="$(basename "$f")"; [ "$b" = "README.md" ] && continue
  if [ -d "$f" ]; then
    grep -Fq "\`$b/\`" "$IDX" || unlisted="$unlisted $b/"
    if [ -f "$f/MANIFEST.sha256" ] && ( cd "$f" && sha256sum -c MANIFEST.sha256 >/dev/null 2>&1 ); then pass "$b/ matches its own MANIFEST.sha256"; else fail "$b/ is missing or fails its MANIFEST.sha256"; fi
    [ -z "$(find "$f" -name '*.sh' -print -quit)" ] && pass "$b/ holds no runnable .sh file" || fail "$b/ holds a .sh file; archived scripts must be renamed"
    continue
  fi
  grep -Fq "\`$b\`" "$IDX" || unlisted="$unlisted $b"
done
assert_eq "${unlisted# }" "" "every archived file is in the index"

echo "[layout] banners and README"
head -30 Architecture-Contract.md | grep -Fq "SNAPSHOT NOTICE" && pass "contract carries the snapshot notice" || fail "contract lacks the snapshot notice"
head -40 Source-Of-Truth.md | grep -Fq "SNAPSHOT NOTICE" && pass "SoT carries the snapshot notice" || fail "SoT lacks the snapshot notice"
assert_has Source-Of-Truth.md "## Changes since snapshot" "SoT has the append-only section"
assert_has Build-Plan.md "## Phase 10" "build plan has Phase 10"
for f in Architecture-Contract.md Source-Of-Truth.md Build-Plan.md PROJECT_LEDGER.md; do assert_has README.md "$f" "README points at $f"; done
assert_lacks README.md "SignalGatePulseAudit_20261025" "README no longer names the archived audit file"
finish

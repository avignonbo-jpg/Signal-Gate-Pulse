#!/bin/bash
# scripts/check-action-pins.sh: pinned passes, moving tag fails, real workflows pass.
. "$(dirname "$0")/lib.sh"
SCRIPT="$REPO_ROOT/scripts/check-action-pins.sh"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/wf"

echo "[action-pins] fixture workflows"
cat > "$TMP/wf/pinned.yml" <<'YAML'
jobs:
  ok:
    steps:
      - uses: actions/checkout@11d5960a326750d5838078e36cf38b85af677262 # v4
      - uses: actions/upload-artifact@ea165f8d65b6e75b540449e92b4886f43607fa02 # v4
      - uses: owner/repo/.github/workflows/reuse.yml@0123456789abcdef0123456789abcdef01234567
YAML
out="$(bash "$SCRIPT" "$TMP/wf" 2>&1)"; rc=$?
assert_rc "$rc" 0 "pinned actions pass"
case "$out" in *"all 3 action references use a full commit SHA"*) pass "reports the checked count" ;; *) fail "reports the checked count" ;; esac

cat > "$TMP/wf/tagged.yml" <<'YAML'
jobs:
  bad:
    steps:
      - uses: actions/checkout@v4
YAML
out="$(bash "$SCRIPT" "$TMP/wf" 2>&1)"; rc=$?
assert_rc "$rc" 1 "moving tag fails"
case "$out" in *"not pinned to a full commit SHA: actions/checkout@v4"*) pass "names the unpinned action" ;; *) fail "names the unpinned action" ;; esac
rm "$TMP/wf/tagged.yml"

cat > "$TMP/wf/short.yml" <<'YAML'
jobs:
  bad:
    steps:
      - uses: actions/checkout@11d5960
YAML
out="$(bash "$SCRIPT" "$TMP/wf" 2>&1)"; rc=$?
assert_rc "$rc" 1 "short SHA fails"
rm "$TMP/wf/short.yml"

mkdir -p "$TMP/empty"
out="$(bash "$SCRIPT" "$TMP/empty" 2>&1)"; rc=$?
assert_rc "$rc" 1 "no references fails closed"
out="$(bash "$SCRIPT" "$TMP/missing" 2>&1)"; rc=$?
assert_rc "$rc" 2 "missing directory exits 2"

echo "[action-pins] real workflows"
out="$(bash "$SCRIPT" 2>&1)"; rc=$?
ALL_OUT="$(sed -n '1,20p' <(bash "$SCRIPT" 2>&1))"
if [ "$rc" -eq 0 ]; then
  pass "all repository workflow actions are pinned"
else
  fail "all repository workflow actions are pinned ($out)"
fi

finish

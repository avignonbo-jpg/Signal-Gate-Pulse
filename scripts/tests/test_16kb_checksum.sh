#!/bin/bash
# check-16kb-alignment.sh: downloaded Maven AAR must pass its published SHA-256.
. "$(dirname "$0")/lib.sh"
SCRIPT="$REPO_ROOT/scripts/check-16kb-alignment.sh"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/bin"
cat > "$TMP/bin/curl" <<'SH'
#!/usr/bin/env bash
url=""
out=""
while [ $# -gt 0 ]; do
  case "$1" in
    -o) out="$2"; shift 2 ;;
    -*) shift ;;
    *) url="$1"; shift ;;
  esac
done
case "$url" in
  *.aar.sha256)
    case "${FAKE_MODE:-wrong}" in
      fail) exit 22 ;;
      malformed) printf 'not-a-sha256\n' > "$out" ;;
      *) printf '%064d\n' 0 > "$out" ;;
    esac ;;
  *.aar)
    printf 'fake-aar-bytes' > "$out" ;;
  *) exit 22 ;;
esac
SH
chmod +x "$TMP/bin/curl"

echo "[16kb-checksum] downloaded AAR verification"
out="$(PATH="$TMP/bin:$PATH" FAKE_MODE=wrong bash "$SCRIPT" 4.6.1 2>&1)"; rc=$?
assert_rc "$rc" 1 "checksum mismatch exits 1"
case "$out" in *"SHA-256 mismatch"*) pass "mismatch names the failure" ;; *) fail "mismatch names the failure" ;; esac

out="$(PATH="$TMP/bin:$PATH" FAKE_MODE=fail bash "$SCRIPT" 4.6.1 2>&1)"; rc=$?
assert_rc "$rc" 2 "missing checksum exits 2"
case "$out" in *"Checksum download failed"*) pass "missing checksum says why" ;; *) fail "missing checksum says why" ;; esac

out="$(PATH="$TMP/bin:$PATH" FAKE_MODE=malformed bash "$SCRIPT" 4.6.1 2>&1)"; rc=$?
assert_rc "$rc" 2 "malformed checksum exits 2"
case "$out" in *"Checksum file is malformed"*) pass "malformed checksum says why" ;; *) fail "malformed checksum says why" ;; esac

finish

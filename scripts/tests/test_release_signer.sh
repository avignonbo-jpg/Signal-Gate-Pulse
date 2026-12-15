#!/bin/bash
# scripts/check-release-signer.sh: release signer identity must fail closed.
# A fake apksigner on PATH supplies the certificate output; no Android SDK needed.
. "$(dirname "$0")/lib.sh"
SCRIPT="$REPO_ROOT/scripts/check-release-signer.sh"

if [ ! -f "$SCRIPT" ]; then
  echo "  FAIL  $SCRIPT not found"
  exit 1
fi

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
mkdir -p "$WORK/bin"
FAKE_OUT="$WORK/apksigner.out"
APK_FIXTURE="$WORK/app-release.apk"
: > "$APK_FIXTURE"

cat > "$WORK/bin/apksigner" <<'FAKE'
#!/bin/bash
if [ "${FAKE_EXIT:-0}" -ne 0 ]; then
  echo "DOES NOT VERIFY" >&2
  exit "$FAKE_EXIT"
fi
cat "$FAKE_OUTPUT"
FAKE
chmod +x "$WORK/bin/apksigner"

DIGEST="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
OTHER="ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff"
DIGEST_UPPER="$(printf '%s' "$DIGEST" | tr 'a-f' 'A-F')"
DN="Signer #1 certificate DN: CN=Christopher Boothe, OU=SignalGate, O=SignalGate, L=Seattle, ST=Washington, C=WA"

fake_output() {
  printf '%s\n' "$@" > "$FAKE_OUT"
}

run_case() {
  local name="$1" want_rc="$2" want_msg="$3"; shift 3
  local out rc
  out="$(env -i PATH="$WORK/bin:/usr/bin:/bin" HOME="$WORK" \
        FAKE_OUTPUT="$FAKE_OUT" FAKE_EXIT="${FAKE_EXIT:-0}" "$@" \
        bash "$SCRIPT" "$APK_FIXTURE" 2>&1)"
  rc=$?
  if [ "$rc" -ne "$want_rc" ]; then fail "$name (exit $rc, wanted $want_rc)"; return; fi
  case "$out" in *"$want_msg"*) ;; *) fail "$name (message lacks '$want_msg'): $out"; return ;; esac
  pass "$name"
}

echo "[release-signer] missing or malformed expected digest stops the job"
fake_output "$DN" "Signer #1 certificate SHA-256 digest: $DIGEST"
run_case "missing variable" 1 "RELEASE_CERT_SHA256 is not set"
run_case "non-hex variable" 1 "must be exactly 64 hexadecimal characters" RELEASE_CERT_SHA256="not-a-digest"
run_case "short variable" 1 "must be exactly 64 hexadecimal characters" RELEASE_CERT_SHA256="0123456789abcdef"
run_case "long variable" 1 "must be exactly 64 hexadecimal characters" RELEASE_CERT_SHA256="${DIGEST}a"

echo "[release-signer] missing, malformed or multiple signers stop the job"
fake_output "$DN"
run_case "no signer digest" 1 "no signer certificate SHA-256 digest" RELEASE_CERT_SHA256="$DIGEST"

fake_output "$DN" "Signer #1 certificate SHA-256 digest: not-hex"
run_case "malformed observed digest" 1 "malformed certificate SHA-256 digest" RELEASE_CERT_SHA256="$DIGEST"

fake_output "$DN" "Signer #1 certificate SHA-256 digest: 0123456789abcdef"
run_case "short observed digest" 1 "expected 64" RELEASE_CERT_SHA256="$DIGEST"

fake_output \
  "Signer #1 certificate DN: CN=one" "Signer #1 certificate SHA-256 digest: $DIGEST" \
  "Signer #2 certificate DN: CN=two" "Signer #2 certificate SHA-256 digest: $OTHER"
run_case "multiple signers" 1 "reported 2 signer certificate SHA-256 digests" RELEASE_CERT_SHA256="$DIGEST"

fake_output "Signer #1 certificate DN: CN=Android Debug" "Signer #1 certificate SHA-256 digest: $DIGEST"
run_case "debug key rejected even with matching digest" 1 "signed with the debug key" RELEASE_CERT_SHA256="$DIGEST"

fake_output "$DN" "Signer #1 certificate SHA-256 digest: $DIGEST"
run_case "wrong digest" 1 "does not match RELEASE_CERT_SHA256" RELEASE_CERT_SHA256="$OTHER"

FAKE_EXIT=1
run_case "apksigner failure" 1 "could not verify the release APK" RELEASE_CERT_SHA256="$DIGEST"
FAKE_EXIT=0

echo "[release-signer] matching signer passes after normalisation"
fake_output "$DN" "Signer #1 certificate SHA-256 digest: $DIGEST"
run_case "exact match" 0 "Release signer certificate SHA-256 matches RELEASE_CERT_SHA256" RELEASE_CERT_SHA256="$DIGEST"
run_case "uppercase and whitespace normalised" 0 "Release signer certificate SHA-256 matches RELEASE_CERT_SHA256" RELEASE_CERT_SHA256="  ${DIGEST_UPPER}  "

echo "[release-signer] missing APK stops the job"
out="$(env -i PATH="$WORK/bin:/usr/bin:/bin" HOME="$WORK" \
      FAKE_OUTPUT="$FAKE_OUT" RELEASE_CERT_SHA256="$DIGEST" \
      bash "$SCRIPT" "$WORK/does-not-exist.apk" 2>&1)"
rc=$?
assert_rc "$rc" 1 "missing APK exits 1"
case "$out" in *"release APK not found"*) pass "missing APK says why" ;; *) fail "missing APK says why" ;; esac

finish

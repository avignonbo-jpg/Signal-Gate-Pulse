#!/bin/bash
# scripts/check-release-signer.sh: release signer identity must fail closed,
# and must print the observed signer digest before a missing or malformed
# RELEASE_CERT_SHA256 stops the job.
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
OBSERVED_LINE="Observed release signer certificate SHA-256: $DIGEST"

fake_output() {
  printf '%s\n' "$@" > "$FAKE_OUT"
}

run_script() {
  env -i PATH="$WORK/bin:/usr/bin:/bin" HOME="$WORK" \
    FAKE_OUTPUT="$FAKE_OUT" FAKE_EXIT="${FAKE_EXIT:-0}" "$@" \
    bash "$SCRIPT" "$APK_FIXTURE" 2>&1
}

run_case() {
  local name="$1" want_rc="$2" want_msg="$3"; shift 3
  local out rc
  out="$(run_script "$@")"
  rc=$?
  if [ "$rc" -ne "$want_rc" ]; then fail "$name (exit $rc, wanted $want_rc)"; return; fi
  case "$out" in *"$want_msg"*) ;; *) fail "$name (message lacks '$want_msg'): $out"; return ;; esac
  pass "$name"
}

# line_number <text> <needle>: first line number that holds the literal needle.
line_number() {
  printf '%s\n' "$1" | grep -Fn -- "$2" | head -1 | cut -d: -f1
}

echo "[release-signer] observed signer SHA-256 is printed before unset or malformed expected digest fails"
fake_output "$DN" "Signer #1 certificate SHA-256 digest: $DIGEST"

out="$(run_script)"
rc=$?
assert_rc "$rc" 1 "unset variable exits 1"
obs="$(line_number "$out" "$OBSERVED_LINE")"
err="$(line_number "$out" "RELEASE_CERT_SHA256 is not set")"
if [ -n "$obs" ] && [ -n "$err" ] && [ "$obs" -lt "$err" ]; then
  pass "unset variable prints observed digest before the error"
else
  fail "unset variable prints observed digest before the error: $out"
fi

for spec in "non-hex:not-a-digest" "short:0123456789abcdef"; do
  label="${spec%%:*}"; value="${spec#*:}"
  out="$(run_script RELEASE_CERT_SHA256="$value")"
  rc=$?
  assert_rc "$rc" 1 "$label variable exits 1"
  obs="$(line_number "$out" "$OBSERVED_LINE")"
  err="$(line_number "$out" "must be exactly 64 hexadecimal characters")"
  if [ -n "$obs" ] && [ -n "$err" ] && [ "$obs" -lt "$err" ]; then
    pass "$label variable prints observed digest before the error"
  else
    fail "$label variable prints observed digest before the error: $out"
  fi
done

echo "[release-signer] missing or malformed expected digest stops the job"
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
out="$(run_script RELEASE_CERT_SHA256="$DIGEST")"
rc=$?
assert_rc "$rc" 1 "apksigner failure exits 1"
case "$out" in
  *"Observed release signer certificate SHA-256"*) fail "apksigner failure prints no observed digest: $out" ;;
  *) pass "apksigner failure prints no observed digest" ;;
esac
FAKE_EXIT=0

echo "[release-signer] matching signer passes after normalisation"
fake_output "$DN" "Signer #1 certificate SHA-256 digest: $DIGEST"
out="$(run_script RELEASE_CERT_SHA256="$DIGEST")"
rc=$?
assert_rc "$rc" 0 "exact match exits 0"
case "$out" in
  *"$OBSERVED_LINE"*) pass "exact match prints observed digest" ;; *) fail "exact match prints observed digest: $out" ;;
esac
case "$out" in
  *"Release signer certificate SHA-256 matches RELEASE_CERT_SHA256"*) pass "exact match confirms the digest" ;; *) fail "exact match confirms the digest" ;;
esac
run_case "uppercase and whitespace normalised" 0 "Release signer certificate SHA-256 matches RELEASE_CERT_SHA256" RELEASE_CERT_SHA256="  ${DIGEST_UPPER}  "

echo "[release-signer] missing APK stops the job"
out="$(env -i PATH="$WORK/bin:/usr/bin:/bin" HOME="$WORK" \
      FAKE_OUTPUT="$FAKE_OUT" RELEASE_CERT_SHA256="$DIGEST" \
      bash "$SCRIPT" "$WORK/does-not-exist.apk" 2>&1)"
rc=$?
assert_rc "$rc" 1 "missing APK exits 1"
case "$out" in *"release APK not found"*) pass "missing APK says why" ;; *) fail "missing APK says why" ;; esac

finish

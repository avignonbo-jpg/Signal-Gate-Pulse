#!/usr/bin/env bash
# check-release-signer.sh — fail-closed release signer identity check.
#
# Usage: RELEASE_CERT_SHA256=<64 hex> bash scripts/check-release-signer.sh <apk>
#
# Verifies the APK with apksigner, rejects the Android debug signer, prints the
# observed signer certificate SHA-256, and requires that digest to equal
# RELEASE_CERT_SHA256. Expected and observed digests are normalised by removing
# whitespace and lowercasing; exactly 64 hexadecimal characters are required.
# No fallback or skip path: a missing or malformed variable, a missing signer,
# more than one signer, the debug key or a digest mismatch all exit non-zero.
# The observed digest and DN are public metadata, not signing material. They are
# printed before the variable is checked, so a failed job log shows the value
# to copy into RELEASE_CERT_SHA256.
set -euo pipefail

fail() {
    echo "::error::Release signer: $1"
    exit 1
}

APK="${1:-}"
[ -n "$APK" ] || fail "usage: RELEASE_CERT_SHA256=<64 hex> bash $0 <apk>"
[ -f "$APK" ] || fail "release APK not found: $APK"
command -v apksigner >/dev/null 2>&1 || fail "apksigner is not on PATH"

APKSIGNER_OUT="$(apksigner verify --print-certs "$APK" 2>&1)" || fail "apksigner could not verify the release APK"

DIGESTS="$(printf '%s\n' "$APKSIGNER_OUT" | sed -n 's/^.*certificate SHA-256 digest:[[:space:]]*//p')"
DIGEST_COUNT="$(printf '%s\n' "$DIGESTS" | sed '/^[[:space:]]*$/d' | wc -l | tr -d '[:space:]')"
if [ "$DIGEST_COUNT" -eq 0 ]; then
    fail "apksigner reported no signer certificate SHA-256 digest"
fi
if [ "$DIGEST_COUNT" -ne 1 ]; then
    fail "apksigner reported $DIGEST_COUNT signer certificate SHA-256 digests; expected exactly one"
fi

DN="$(printf '%s\n' "$APKSIGNER_OUT" | sed -n 's/^.*certificate DN:[[:space:]]*//p' | sed -n '1p')"
[ -n "$DN" ] || fail "apksigner reported no signer certificate DN"
case "$DN" in
    *"CN=Android Debug"*) fail "release APK is signed with the debug key" ;;
esac

OBSERVED="$(printf '%s\n' "$DIGESTS" | sed -n '1p' | tr -d '[:space:]' | tr '[:upper:]' '[:lower:]')"
case "$OBSERVED" in
    '' | *[!0-9a-f]*)
        fail "apksigner returned a malformed certificate SHA-256 digest" ;;
esac
[ "${#OBSERVED}" -eq 64 ] || fail "apksigner returned a certificate SHA-256 digest with ${#OBSERVED} characters; expected 64"

# Print the observed identity before the expected digest is checked, so the
# value can be copied from the job log when the variable is unset or malformed.
echo "Observed release signer certificate DN: $DN"
echo "Observed release signer certificate SHA-256: $OBSERVED"

RAW_EXPECTED="${RELEASE_CERT_SHA256:-}"
[ -n "$RAW_EXPECTED" ] || fail "RELEASE_CERT_SHA256 is not set; set this non-secret repository variable to the observed release signer certificate SHA-256 shown above"
EXPECTED="$(printf '%s' "$RAW_EXPECTED" | tr -d '[:space:]' | tr '[:upper:]' '[:lower:]')"
case "$EXPECTED" in
    '' | *[!0-9a-f]*)
        fail "RELEASE_CERT_SHA256 must be exactly 64 hexadecimal characters after removing whitespace; observed signer certificate SHA-256 is $OBSERVED" ;;
esac
[ "${#EXPECTED}" -eq 64 ] || fail "RELEASE_CERT_SHA256 must be exactly 64 hexadecimal characters after removing whitespace; observed signer certificate SHA-256 is $OBSERVED"

if [ "$OBSERVED" != "$EXPECTED" ]; then
    fail "signer certificate SHA-256 does not match RELEASE_CERT_SHA256 (observed $OBSERVED; expected $EXPECTED)"
fi

echo "Release signer verified: $DN"
echo "Release signer certificate SHA-256 matches RELEASE_CERT_SHA256."

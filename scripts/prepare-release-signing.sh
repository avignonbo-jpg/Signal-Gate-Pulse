#!/bin/bash
##############################################################################
# SignalGate Pulse — fail-closed release signing preparation
#
# Usage: bash scripts/prepare-release-signing.sh
#        bash scripts/prepare-release-signing.sh --cleanup
#
# Both release-producing jobs call this one script: pulse-ci.yml
# (build-release) and crash-diagnostic.yml (crash-diagnostic-release).
#
# Inputs (environment):
#   RELEASE_KEYSTORE_BASE64    base64 of the release keystore (PKCS12 or JKS)
#   RELEASE_KEYSTORE_PASSWORD  store password
#   RELEASE_KEY_ALIAS          private-key alias
#   RELEASE_KEY_PASSWORD       private-key password
# The three non-base64 inputs are also read under the older workflow-local
# names REAL_KEYSTORE_PASSWORD, REAL_KEY_ALIAS and REAL_KEY_PASSWORD, so
# pulse-ci.yml can keep its existing env mapping. Every message names the
# canonical RELEASE_* secret.
#
# Success: only RELEASE_KEYSTORE_PATH is appended to $GITHUB_ENV, and the
# script exits 0. Passwords and the alias are never written to GITHUB_ENV, so
# later steps and third-party actions do not receive them. The release build
# step reads the three credential secrets directly from its own env block,
# which android/app/build.gradle maps to the signing config.
#
# Cleanup (--cleanup): removes $RUNNER_TEMP/release.keystore and exits 0. The
# release workflows call it with `if: always()` after the build step, so the
# decoded keystore does not outlive the job on the runner.
#
# Failure: one ::error:: line names the input that is missing or rejected, and
# the script exits 1. No input value, password, keystore content or certificate
# metadata is printed. Passwords are passed to keytool through the environment,
# not on the command line, so they do not appear in the process arguments. An
# unexpected exit also removes the keystore and any temporary certificate
# request.
#
# Fail-closed: no APK is built when this script fails. android/app/build.gradle
# sets signingConfigs.release from the same variables, and AGP rejects a release
# build whose signing config has no keystore file.
#
# Limit: this check proves that the supplied key password opens the private key
# of the supplied keystore. It does not prove the identity of the certificate.
# Each release job checks the built APK's signer certificate identity with
# scripts/check-release-signer.sh against the non-secret RELEASE_CERT_SHA256
# repository variable.
##############################################################################
set -euo pipefail

fail() {
    echo "::error::Release signing: $1"
    exit 1
}

KEYSTORE=""
CSR=""
cleanup_on_error() {
    local rc=$?
    if [ "$rc" -ne 0 ]; then
        if [ -n "$CSR" ]; then rm -f "$CSR"; fi
        if [ -n "$KEYSTORE" ]; then rm -f "$KEYSTORE"; fi
    fi
}
trap cleanup_on_error EXIT

if [ "${1:-}" = "--cleanup" ]; then
    if [ $# -ne 1 ]; then fail "--cleanup takes no other arguments"; fi
    if [ -z "${RUNNER_TEMP:-}" ]; then
        fail "RUNNER_TEMP is not set; cannot locate the temporary keystore"
    fi
    rm -f "$RUNNER_TEMP/release.keystore"
    echo "Release signing material removed from the runner temp directory."
    exit 0
fi
if [ $# -ne 0 ]; then
    fail "unsupported argument: $1"
fi

# first_set <name>... : value of the first non-empty variable, else nothing.
first_set() {
    local name
    for name in "$@"; do
        if [ -n "${!name:-}" ]; then
            printf '%s' "${!name}"
            return 0
        fi
    done
    return 0
}

RAW_B64="$(first_set RELEASE_KEYSTORE_BASE64)"
STORE_PW="$(first_set RELEASE_KEYSTORE_PASSWORD REAL_KEYSTORE_PASSWORD)"
KEY_ALIAS="$(first_set RELEASE_KEY_ALIAS REAL_KEY_ALIAS)"
KEY_PW="$(first_set RELEASE_KEY_PASSWORD REAL_KEY_PASSWORD)"

MISSING=""
if [ -z "$RAW_B64" ]; then MISSING="$MISSING RELEASE_KEYSTORE_BASE64"; fi
if [ -z "$STORE_PW" ]; then MISSING="$MISSING RELEASE_KEYSTORE_PASSWORD"; fi
if [ -z "$KEY_ALIAS" ]; then MISSING="$MISSING RELEASE_KEY_ALIAS"; fi
if [ -z "$KEY_PW" ]; then MISSING="$MISSING RELEASE_KEY_PASSWORD"; fi
if [ -n "$MISSING" ]; then
    fail "missing input(s):$MISSING — set these repository secrets, then run the job again"
fi

# Strict base64: the standard alphabet and padding only. Whitespace that a
# wrapped secret carries is removed first; any other character, or a payload
# whose length cannot decode, is rejected before the decoder runs.
PAYLOAD="$(printf '%s' "$RAW_B64" | tr -d ' \t\r\n')"
case "$PAYLOAD" in
    '' | *[!A-Za-z0-9+/=]*)
        fail "RELEASE_KEYSTORE_BASE64 is not base64: it contains a character outside the base64 alphabet" ;;
esac
if [ $(( ${#PAYLOAD} % 4 )) -ne 0 ]; then
    fail "RELEASE_KEYSTORE_BASE64 is not base64: its length is not a multiple of four"
fi

# The keystore must outlive this step, because Gradle reads it in a later one.
KEYSTORE_BASE="${RUNNER_TEMP:-$(mktemp -d)}"
mkdir -p "$KEYSTORE_BASE"
KEYSTORE="$KEYSTORE_BASE/release.keystore"

if ! printf '%s' "$PAYLOAD" | base64 --decode > "$KEYSTORE" 2>/dev/null; then
    fail "RELEASE_KEYSTORE_BASE64 could not be decoded"
fi
if [ ! -s "$KEYSTORE" ]; then
    fail "RELEASE_KEYSTORE_BASE64 decoded to an empty file"
fi

# keytool reads both passwords from the environment, so neither appears in the
# process arguments or in an error message.
export PULSE_STORE_PASS="$STORE_PW"
export PULSE_KEY_PASS="$KEY_PW"

# Store password and file structure. keytool's own text is captured and never
# printed, because it can quote the keystore path and entry names.
if ! STORE_OUT="$(keytool -list -keystore "$KEYSTORE" -storepass:env PULSE_STORE_PASS 2>&1)"; then
    case "$STORE_OUT" in
        *"password was incorrect"* | *"Cannot recover key"* | *"keystore password"*)
            fail "RELEASE_KEYSTORE_PASSWORD was rejected by the keystore" ;;
        *)
            fail "RELEASE_KEYSTORE_BASE64 decoded to a file that keytool cannot read as a keystore" ;;
    esac
fi
unset STORE_OUT

# Alias. The store password is already known to be correct, so a failure here
# is the alias.
if ! ALIAS_OUT="$(keytool -list -keystore "$KEYSTORE" -storepass:env PULSE_STORE_PASS \
        -alias "$KEY_ALIAS" 2>&1)"; then
    fail "alias not found in keystore: RELEASE_KEY_ALIAS does not name an entry in this keystore"
fi
unset ALIAS_OUT

# Private-key access. keytool -list proves the store and the alias only, so a
# certificate request is generated: that needs the private key, and therefore
# the key password. The request goes to a temporary file and is deleted at once.
CSR="$(mktemp)"
if ! keytool -certreq -alias "$KEY_ALIAS" -keystore "$KEYSTORE" \
        -storepass:env PULSE_STORE_PASS -keypass:env PULSE_KEY_PASS \
        -file "$CSR" > /dev/null 2>&1; then
    fail "RELEASE_KEY_PASSWORD cannot access the private key: the key password was rejected"
fi
rm -f "$CSR"
CSR=""

if [ -z "${GITHUB_ENV:-}" ]; then
    fail "GITHUB_ENV is not set; this script must run inside GitHub Actions"
fi

# Only the non-secret path is exported. The release build step receives the
# three credential secrets from its own env block, directly from `secrets.*`.
echo "RELEASE_KEYSTORE_PATH=$KEYSTORE" >> "$GITHUB_ENV"

echo "Release signing inputs are valid. The keystore path is in GITHUB_ENV; passwords are not exported. Run with --cleanup after the build to remove the keystore."

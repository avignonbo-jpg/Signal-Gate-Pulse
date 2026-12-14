#!/bin/bash
# scripts/prepare-release-signing.sh: the release jobs must fail closed.
# Every case runs with env -i, so only the variables listed for that case exist.
# A real JDK is required: keytool builds the fixtures and the script is keytool-driven.
. "$(dirname "$0")/lib.sh"
SCRIPT="$REPO_ROOT/scripts/prepare-release-signing.sh"

if ! command -v keytool >/dev/null 2>&1; then
  echo "  FAIL  keytool not found on PATH; this test needs a JDK (CI sets one up with actions/setup-java)"
  exit 1
fi
if [ ! -f "$SCRIPT" ]; then
  echo "  FAIL  $SCRIPT not found"
  exit 1
fi

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
ALL_OUT=""

# Fixtures: one JKS with a key password that differs from the store password
# (so a wrong key password is detectable), and one PKCS12 for the limit probe.
keytool -genkeypair -keystore "$WORK/fixture.jks" -storetype JKS \
  -storepass storepw123 -keypass keypw456 -alias testalias \
  -keyalg RSA -keysize 2048 -validity 1 -dname "CN=fixture" >/dev/null 2>&1 \
  || { echo "  FAIL  JKS fixture generation failed"; exit 1; }
keytool -genkeypair -keystore "$WORK/fixture.p12" -storetype PKCS12 \
  -storepass abc123 -keypass abc123 -alias p12alias \
  -keyalg RSA -keysize 2048 -validity 1 -dname "CN=fixture" >/dev/null 2>&1 \
  || { echo "  FAIL  PKCS12 fixture generation failed"; exit 1; }

B64_JKS="$(base64 -w0 "$WORK/fixture.jks")"
B64_JUNK="$(printf 'this is not a keystore' | base64 -w0)"
B64_P12="$(base64 -w0 "$WORK/fixture.p12")"

# run_case <name> <want-rc> <want-substring> <want-genv-lines> [VAR=val ...]
run_case() {
  local name="$1" want_rc="$2" want_msg="$3" want_genv="$4"; shift 4
  local rt out rc genv lines
  rt="$(mktemp -d "$WORK/rt.XXXXXX")"
  genv="$rt/github_env"
  : > "$genv"
  out="$(env -i PATH="$PATH" HOME="$WORK" RUNNER_TEMP="$rt" GITHUB_ENV="$genv" \
        "$@" bash "$SCRIPT" 2>&1)"
  rc=$?
  ALL_OUT="$ALL_OUT$out"$'\n'
  lines=0
  [ -s "$genv" ] && lines="$(grep -c . "$genv")"
  if [ "$rc" -ne "$want_rc" ]; then fail "$name (exit $rc, wanted $want_rc)"; return; fi
  case "$out" in *"$want_msg"*) ;; *) fail "$name (message lacks '$want_msg')"; return ;; esac
  if [ "$lines" -ne "$want_genv" ]; then fail "$name (GITHUB_ENV has $lines lines, wanted $want_genv)"; return; fi
  if [ "$rc" -ne 0 ] && [ -f "$rt/release.keystore" ]; then
    fail "$name (keystore left behind after failure)"; return
  fi
  if [ "$rc" -eq 0 ] && ! grep -Fq "RELEASE_KEYSTORE_PATH=$rt/release.keystore" "$genv"; then
    fail "$name (GITHUB_ENV lacks the keystore path)"; return
  fi
  pass "$name"
}

echo "[signing-prep] every missing input stops the job"
run_case "all four unset" 1 "missing input(s): RELEASE_KEYSTORE_BASE64 RELEASE_KEYSTORE_PASSWORD RELEASE_KEY_ALIAS RELEASE_KEY_PASSWORD" 0
run_case "keystore unset" 1 "missing input(s): RELEASE_KEYSTORE_BASE64" 0 \
  RELEASE_KEYSTORE_PASSWORD=storepw123 RELEASE_KEY_ALIAS=testalias RELEASE_KEY_PASSWORD=keypw456
run_case "store password unset" 1 "missing input(s): RELEASE_KEYSTORE_PASSWORD" 0 \
  RELEASE_KEYSTORE_BASE64="$B64_JKS" RELEASE_KEY_ALIAS=testalias RELEASE_KEY_PASSWORD=keypw456
run_case "alias unset" 1 "missing input(s): RELEASE_KEY_ALIAS" 0 \
  RELEASE_KEYSTORE_BASE64="$B64_JKS" RELEASE_KEYSTORE_PASSWORD=storepw123 RELEASE_KEY_PASSWORD=keypw456
run_case "key password unset" 1 "missing input(s): RELEASE_KEY_PASSWORD" 0 \
  RELEASE_KEYSTORE_BASE64="$B64_JKS" RELEASE_KEYSTORE_PASSWORD=storepw123 RELEASE_KEY_ALIAS=testalias

echo "[signing-prep] a rejected or unusable keystore stops the job"
run_case "malformed base64" 1 "is not base64" 0 \
  RELEASE_KEYSTORE_BASE64='not*base64!!' RELEASE_KEYSTORE_PASSWORD=storepw123 RELEASE_KEY_ALIAS=testalias RELEASE_KEY_PASSWORD=keypw456
run_case "invalid keystore" 1 "cannot read as a keystore" 0 \
  RELEASE_KEYSTORE_BASE64="$B64_JUNK" RELEASE_KEYSTORE_PASSWORD=storepw123 RELEASE_KEY_ALIAS=testalias RELEASE_KEY_PASSWORD=keypw456
run_case "wrong store password" 1 "RELEASE_KEYSTORE_PASSWORD was rejected" 0 \
  RELEASE_KEYSTORE_BASE64="$B64_JKS" RELEASE_KEYSTORE_PASSWORD=wrongpw RELEASE_KEY_ALIAS=testalias RELEASE_KEY_PASSWORD=keypw456
run_case "alias not found" 1 "alias not found in keystore" 0 \
  RELEASE_KEYSTORE_BASE64="$B64_JKS" RELEASE_KEYSTORE_PASSWORD=storepw123 RELEASE_KEY_ALIAS=nosuch RELEASE_KEY_PASSWORD=keypw456
run_case "wrong private-key password (JKS)" 1 "cannot access the private key" 0 \
  RELEASE_KEYSTORE_BASE64="$B64_JKS" RELEASE_KEYSTORE_PASSWORD=storepw123 RELEASE_KEY_ALIAS=testalias RELEASE_KEY_PASSWORD=wrongpw

echo "[signing-prep] outside Actions the job stops too"
RT="$(mktemp -d "$WORK/rt.XXXXXX")"
out="$(env -i PATH="$PATH" HOME="$WORK" RUNNER_TEMP="$RT" \
      RELEASE_KEYSTORE_BASE64="$B64_JKS" RELEASE_KEYSTORE_PASSWORD=storepw123 \
      RELEASE_KEY_ALIAS=testalias RELEASE_KEY_PASSWORD=keypw456 bash "$SCRIPT" 2>&1)"
rc=$?
ALL_OUT="$ALL_OUT$out"$'\n'
assert_rc "$rc" 1 "unset GITHUB_ENV exits 1"
case "$out" in *"GITHUB_ENV is not set"*) pass "unset GITHUB_ENV says why" ;; *) fail "unset GITHUB_ENV says why" ;; esac
[ -f "$RT/release.keystore" ] && fail "unset GITHUB_ENV leaves no keystore" || pass "unset GITHUB_ENV leaves no keystore"

echo "[signing-prep] valid inputs pass and reach GITHUB_ENV"
run_case "positive control (JKS)" 0 "Release signing inputs are valid" 4 \
  RELEASE_KEYSTORE_BASE64="$B64_JKS" RELEASE_KEYSTORE_PASSWORD=storepw123 RELEASE_KEY_ALIAS=testalias RELEASE_KEY_PASSWORD=keypw456
run_case "pulse-ci REAL_* names" 0 "Release signing inputs are valid" 4 \
  RELEASE_KEYSTORE_BASE64="$B64_JKS" REAL_KEYSTORE_PASSWORD=storepw123 REAL_KEY_ALIAS=testalias REAL_KEY_PASSWORD=keypw456

# Documents a known limit: PKCS12 stores the key password with the entry, so a
# wrong key password is not detectable. If this case ever fails, keytool changed.
echo "[signing-prep] PKCS12 limit probe (expected to pass; records the limit)"
run_case "PKCS12 with wrong key password passes" 0 "Release signing inputs are valid" 4 \
  RELEASE_KEYSTORE_BASE64="$B64_P12" RELEASE_KEYSTORE_PASSWORD=abc123 RELEASE_KEY_ALIAS=p12alias RELEASE_KEY_PASSWORD=wrongpw

echo "[signing-prep] no secret value reaches the output"
for s in storepw123 keypw456 abc123; do
  case "$ALL_OUT" in *"$s"*) fail "output leaks '$s'" ;; *) pass "output does not contain '$s'" ;; esac
done
case "$ALL_OUT" in
  *"BEGIN RSA"*|*"BEGIN PRIVATE"*|*"Certificate["*) fail "output leaks key or certificate content" ;;
  *) pass "output carries no key or certificate content" ;;
esac

finish

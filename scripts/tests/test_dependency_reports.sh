#!/bin/bash
# check-dependency-reports.sh (SG-0.2 report-presence test): four configuration
# reports with matching headers and commit SHA pass; a missing report, an empty
# report, a wrong configuration header, a failed report, a missing SHA and a
# report with no dependency tree are each caught.
. "$(dirname "$0")/lib.sh"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
CHK="$REPO_ROOT/scripts/check-dependency-reports.sh"
SHA="946b6a124a46b71b50d9e7564bfd362c7ad3034e"
CONFIGS="pulseDebugCompileClasspath pulseDebugRuntimeClasspath testPulseDebugUnitTestCompileClasspath pulseDebugAndroidTestCompileClasspath"
run() { bash "$CHK" "$1" >"$TMP/o" 2>&1; }

mkbase() { # mkbase <dir>
  local d="$1" cfg
  mkdir -p "$d"
  for cfg in $CONFIGS; do
    cat > "$d/$cfg.txt" <<EOF
# sg-0.2 dependency report
# configuration: $cfg
# commit: $SHA
# run-id: 123456
# attempt: 1
# gradle --version:
------------------------------------------------------------
Gradle 8.9
------------------------------------------------------------
------------------------------------------------------------
Project :app
------------------------------------------------------------

$cfg - dependency configuration
+--- net.zetetic:sqlcipher-android:4.6.1
\\--- androidx.room:room-runtime:2.6.1
EOF
  done
}
clone() { rm -rf "$TMP/$1"; cp -r "$TMP/base" "$TMP/$1"; }
mutate() { # mutate <file> <python-expr on s>
  python3 - "$TMP/$1" "$2" "${3:-}" <<'PY'
import sys
path, op, sha = sys.argv[1], sys.argv[2], sys.argv[3]
s = open(path, encoding="utf-8").read()
if op == "empty":
    s = ""
elif op == "wrong_config":
    s = s.replace("# configuration: pulseDebugCompileClasspath", "# configuration: pulseReleaseCompileClasspath", 1)
elif op == "no_config":
    s = s.replace("# configuration: pulseDebugCompileClasspath\n", "", 1)
elif op == "no_commit":
    assert not sha or ("# commit: " + sha + "\n") in s
    s = s.replace("# commit: " + sha + "\n", "", 1)
elif op == "short_commit":
    s = s.replace("# commit: " + sha, "# commit: 946b6a1", 1)
elif op == "other_commit":
    s = s.replace("# commit: " + sha, "# commit: " + "0" * 40, 1)
elif op == "failed":
    s += "\n> Task :app:dependencies FAILED\n"
elif op == "unresolved":
    s += "\n   > Could not resolve net.zetetic:sqlcipher-android:4.6.1.\n"
elif op == "header_only":
    s = s.split("------------------------------------------------------------\nProject :app")[0]
open(path, "w", encoding="utf-8").write(s)
PY
}

echo "[reports] a well-formed set of four is accepted"
mkbase "$TMP/base"
run "$TMP/base"; assert_rc $? 0 "well-formed set of four passes"
assert_has "$TMP/o" "OK: four dependency reports present and well-formed for commit $SHA" "message names the commit"

echo "[reports] presence checks reject missing and empty reports"
clone missing; rm "$TMP/missing/pulseDebugRuntimeClasspath.txt"
run "$TMP/missing"; assert_rc $? 1 "missing runtime report fails"
assert_has "$TMP/o" "missing report: pulseDebugRuntimeClasspath.txt" "message names the missing report"
clone empty; mutate empty/pulseDebugCompileClasspath.txt empty
run "$TMP/empty"; assert_rc $? 1 "empty compile report fails"
assert_has "$TMP/o" "empty report: pulseDebugCompileClasspath.txt" "message names the empty report"

echo "[reports] header checks reject wrong or missing configuration and missing SHA"
clone wrongcfg; mutate wrongcfg/pulseDebugCompileClasspath.txt wrong_config
run "$TMP/wrongcfg"; assert_rc $? 1 "wrong configuration name in header fails"
assert_has "$TMP/o" "header configuration" "message names the configuration mismatch"
clone nocfg; mutate nocfg/pulseDebugCompileClasspath.txt no_config
run "$TMP/nocfg"; assert_rc $? 1 "missing configuration header fails"
clone nosha; mutate nosha/pulseDebugCompileClasspath.txt no_commit "$SHA"
run "$TMP/nosha"; assert_rc $? 1 "report missing commit SHA metadata fails"
assert_has "$TMP/o" "missing commit SHA metadata: pulseDebugCompileClasspath.txt" "message names missing SHA"
clone shortsha; mutate shortsha/pulseDebugCompileClasspath.txt short_commit "$SHA"
run "$TMP/shortsha"; assert_rc $? 1 "short commit SHA fails"
assert_has "$TMP/o" "invalid commit SHA" "message names the invalid SHA"
clone others; mutate others/pulseDebugCompileClasspath.txt other_commit "$SHA"
run "$TMP/others"; assert_rc $? 1 "commit SHA differing across reports fails"
assert_has "$TMP/o" "commit mismatch" "message names the SHA mismatch"

echo "[reports] failed and empty-tree reports are rejected"
clone failed; mutate failed/pulseDebugCompileClasspath.txt failed
run "$TMP/failed"; assert_rc $? 1 "report containing FAILED fails"
assert_has "$TMP/o" "report contains FAILED: pulseDebugCompileClasspath.txt" "message names FAILED"
clone unres; mutate unres/pulseDebugCompileClasspath.txt unresolved
run "$TMP/unres"; assert_rc $? 1 "report containing Could not resolve fails"
assert_has "$TMP/o" "report contains Could not resolve: pulseDebugCompileClasspath.txt" "message names Could not resolve"
clone hdr; mutate hdr/pulseDebugCompileClasspath.txt header_only
run "$TMP/hdr"; assert_rc $? 1 "report with no dependency tree fails"
assert_has "$TMP/o" "no dependency tree content: pulseDebugCompileClasspath.txt" "message names the empty tree"

echo "[reports] usage errors"
bash "$CHK" >/dev/null 2>&1; assert_rc $? 2 "missing directory argument exits 2"
bash "$CHK" "$TMP/none" >/dev/null 2>&1; assert_rc $? 2 "missing directory exits 2"
finish

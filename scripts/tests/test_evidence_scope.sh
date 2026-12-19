#!/bin/bash
# check-evidence-scope.sh: the SG-0.1 baseline manifest passes; a wrong commit,
# a branch-root path, a path traversal, an out-of-scope command, a count drift,
# a declaration drift and an inventory mismatch are each caught.
. "$(dirname "$0")/lib.sh"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
CHK="$REPO_ROOT/scripts/check-evidence-scope.sh"
M="$REPO_ROOT/evidence/sg-0.1/evidence-manifest.json"
run() { bash "$CHK" --manifest "$1" >"$TMP/o" 2>&1; }
mut() {
  cp "$M" "$TMP/m.json"
  python3 - "$TMP/m.json" "$1" <<'PY'
import json, sys
path, op = sys.argv[1], sys.argv[2]
m = json.load(open(path, encoding="utf-8"))
ev = m["evidence"]
if op == "commit":
    m["pinnedBaselineCommit"] = "0000000000000000000000000000000000000000"
elif op == "modules":
    m["includedModules"] = [":app", ":extra"]
elif op == "wrapper":
    m["declarations"]["gradleWrapper"] = "8.10"
elif op == "count":
    ev["source"]["count"] += 1
elif op == "fake_source":
    ev["source"]["files"] = sorted(ev["source"]["files"] + ["android/app/src/main/NotInBaseline.kt"])
    ev["source"]["count"] += 1
elif op == "root_source":
    ev["source"]["files"] = sorted(ev["source"]["files"] + ["README.md"])
    ev["source"]["count"] += 1
elif op == "root_documentation":
    ev["documentation"]["files"] = sorted(ev["documentation"]["files"] + ["Architecture-Contract.md"])
    ev["documentation"]["count"] += 1
elif op == "traversal":
    ev["documentation"]["files"] = sorted(ev["documentation"]["files"] + ["docs/../README.md"])
    ev["documentation"]["count"] += 1
elif op == "command":
    m["inspection"]["commands"].append("cat Source-Of-Truth.md")
elif op == "runtime_root":
    ev["runtime"]["items"] = ["PROJECT_LEDGER.md"]
    ev["runtime"]["count"] = 1
json.dump(m, open(path, "w", encoding="utf-8"), indent=2)
PY
}

echo "[evidence] the real SG-0.1 baseline manifest"
run "$M"; assert_rc $? 0 "real baseline manifest passes"
assert_has "$TMP/o" "OK: SG-0.1 baseline manifest matches pinned commit afaa165a20bdcf12f17cfea16ba3fdb9613967ad" "message names the pinned baseline commit"

echo "[evidence] exact baseline identity and declarations"
mut commit; run "$TMP/m.json"; assert_rc $? 1 "a changed baseline commit fails"
assert_has "$TMP/o" "does not match the expected pinned baseline" "message names the commit mismatch"
mut modules; run "$TMP/m.json"; assert_rc $? 1 "a changed module list fails"
assert_has "$TMP/o" "includedModules" "message names includedModules"
mut wrapper; run "$TMP/m.json"; assert_rc $? 1 "a changed Gradle wrapper declaration fails"
assert_has "$TMP/o" "gradleWrapper" "message names gradleWrapper"
mut count; run "$TMP/m.json"; assert_rc $? 1 "a count mismatch fails"
assert_has "$TMP/o" "count" "message names count"
mut fake_source; run "$TMP/m.json"; assert_rc $? 1 "a source list that differs from the baseline fails"
assert_has "$TMP/o" "differs from pinned baseline" "message names the baseline difference"

echo "[evidence] path scope rejects branch-root files and out-of-scope reads"
mut root_source; run "$TMP/m.json"; assert_rc $? 1 "a branch-root file in the source list fails"
assert_has "$TMP/o" "branch-root file path 'README.md'" "message names the branch-root file"
mut root_documentation; run "$TMP/m.json"; assert_rc $? 1 "a branch-root file in the documentation list fails"
assert_has "$TMP/o" "branch-root file path 'Architecture-Contract.md'" "message names the branch-root documentation file"
mut runtime_root; run "$TMP/m.json"; assert_rc $? 1 "a branch-root file in the runtime list fails"
assert_has "$TMP/o" "branch-root file path 'PROJECT_LEDGER.md'" "message names the branch-root runtime file"
mut traversal; run "$TMP/m.json"; assert_rc $? 1 "a path-traversal entry fails"
assert_has "$TMP/o" "path-traversal" "message names the path traversal"
mut command; run "$TMP/m.json"; assert_rc $? 1 "an inspection command that reads a branch-root file fails"
assert_has "$TMP/o" "outside the allowed nested scope" "message names the out-of-scope command"

echo "[evidence] usage errors"
bash "$CHK" --manifest "$TMP/none.json" >/dev/null 2>&1; assert_rc $? 2 "missing manifest exits 2"
bash "$CHK" --bogus >/dev/null 2>&1; assert_rc $? 2 "unknown option exits 2"
finish

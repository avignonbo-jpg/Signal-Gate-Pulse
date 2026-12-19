#!/bin/bash
# check-workflow-branches.sh: nothing may be able to run on the live branch.
. "$(dirname "$0")/lib.sh"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
CHK="$REPO_ROOT/scripts/check-workflow-branches.sh"
TB="test/sqlcipher-4.6.1-candidate"
mkfix() { mkdir -p "$TMP/$1"; cat > "$TMP/$1/$2"; }
run() { bash "$CHK" --dir "$TMP/$1" >"$TMP/o" 2>&1; }

echo "[triggers] the real workflows"
bash "$CHK" >"$TMP/o" 2>&1; assert_rc $? 0 "real workflows pass"
n="$(grep -l "push:\|pull_request:" "$REPO_ROOT"/.github/workflows/*.yml | wc -l)"
[ "$n" -ge 7 ] && pass "real repo has $n push/pull_request workflows under the rule" || fail "expected at least 7 push/pull_request workflows, found $n"
for f in "$REPO_ROOT"/.github/workflows/*.yml; do
  b="$(basename "$f")"
  if grep -qE 'branches:.*consumer-v1' "$f"; then
    case "$b" in governance-tests.yml|secret-scan.yml|dependency-scan.yml|pulse-ci.yml) ;; *) fail "$b lists consumer-v1 on a branch trigger but is not allowlisted" ;; esac
  fi
done
pass "only the four allowlisted workflows list consumer-v1 on a branch trigger"

echo "[triggers] fixtures that must pass"
mkfix ok1 a.yml <<YML
on:
  push:
    branches: [ $TB ]
  pull_request:
    branches:
      - $TB
YML
run ok1; assert_rc $? 0 "inline and block lists with the test bed pass"
mkfix ok2 a.yml <<YML
on:
  workflow_dispatch:
YML
run ok2; assert_rc $? 0 "dispatch-only workflow passes"
mkfix ok3 a.yml <<YML
on:
  pull_request:
    branches: [ $TB ]
    paths:
      - scripts/x.sh
  workflow_dispatch:
YML
run ok3; assert_rc $? 0 "pull_request with branches and paths passes"

echo "[triggers] every way of reaching the live branch must fail"
mkfix bad1 a.yml <<YML
on:
  push:
    branches: [ $TB, consumer-v1 ]
YML
run bad1; assert_rc $? 1 "branches list naming consumer-v1 fails"; assert_has "$TMP/o" "a.yml:2" "failure names file and line"
mkfix bad2 a.yml <<YML
on:
  push:
    branches:
      - $TB
      - consumer-v1 # live
YML
run bad2; assert_rc $? 1 "block list naming consumer-v1 (with comment) fails"
mkfix bad3 a.yml <<YML
on:
  pull_request:
    paths:
      - scripts/x.sh
YML
run bad3; assert_rc $? 1 "pull_request with no branches filter fails"; assert_has "$TMP/o" "no branches filter" "message says why"
mkfix bad4 a.yml <<YML
on:
  push:
YML
run bad4; assert_rc $? 1 "bare push: trigger fails"
mkfix bad5 a.yml <<YML
on:
  schedule:
    - cron: '0 3 * * *'
YML
run bad5; assert_rc $? 1 "schedule trigger fails (runs on the default branch)"
mkfix bad6 a.yml <<YML
on:
  workflow_run:
    workflows: [ x ]
YML
run bad6; assert_rc $? 1 "workflow_run trigger fails"
mkfix bad7 a.yml <<YML
on:
  push:
    branches: [ some/other-branch ]
YML
run bad7; assert_rc $? 1 "list without the test bed fails"
mkfix bad8 a.yml <<YML
on:
  workflow_dispatch:
jobs:
  j:
    steps:
      - uses: actions/checkout@aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa # v4
        with:
          ref: consumer-v1
YML
run bad8; assert_rc $? 1 "checkout pinned to consumer-v1 fails"
mkfix bad9 a.yml <<YML
on:
  pull_request_target:
    branches: [ consumer-v1 ]
YML
run bad9; assert_rc $? 1 "pull_request_target on consumer-v1 fails"
mkfix ok4 pulse-ci.yml <<YML
on:
  push:
    branches: [ $TB ]
  pull_request:
    branches: [ $TB, consumer-v1 ]
YML
run ok4; assert_rc $? 0 "allowlisted workflow may run read-only pull_request checks on consumer-v1"
mkfix bad10 other-workflow.yml <<YML
on:
  pull_request:
    branches: [ $TB, consumer-v1 ]
YML
run bad10; assert_rc $? 1 "non-allowlisted workflow listing consumer-v1 on pull_request fails"
mkfix bad11 pulse-ci.yml <<YML
on:
  push:
    branches: [ $TB, consumer-v1 ]
YML
run bad11; assert_rc $? 1 "allowlisted workflow listing consumer-v1 on push fails"
mkfix bad12 pulse-ci.yml <<YML
on:
  pull_request_target:
    branches: [ $TB, consumer-v1 ]
YML
run bad12; assert_rc $? 1 "allowlisted workflow listing consumer-v1 on pull_request_target fails"

echo "[triggers] usage errors"
bash "$CHK" --dir "$TMP/none" >/dev/null 2>&1; assert_rc $? 2 "missing directory exits 2"
bash "$CHK" --bogus >/dev/null 2>&1; assert_rc $? 2 "unknown option exits 2"
finish

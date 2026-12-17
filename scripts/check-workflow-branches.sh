#!/bin/bash
##############################################################################
# SignalGate Pulse — workflow trigger check ("nothing runs on the live branch")
#
# Policy: the test-bed branch is where every workflow runs. By owner decision D-7
# (2026-12-17), read-only checks may also run on pull_request events that target the
# live branch (consumer-v1), but only for the allowlisted workflow files below. A
# workflow can reach the live branch in more ways than naming it:
#   - a branches list that names it (allowed only for pull_request on the allowlist)
#   - a push / pull_request trigger with NO branches filter (it then runs for every branch)
#   - schedule: and workflow_run: triggers (they run against the repository default branch)
#   - a checkout step that pins "ref: consumer-v1" (the code under test would not be the
#     code that triggered the run)
# Every push / pull_request branches list must also contain the test-bed branch.
#
# To enable live-branch automation later, change this policy in the same reviewed PR
# that adds the trigger; do not just delete the check.
#
# Usage: check-workflow-branches.sh [--testbed B] [--release B] [--dir D]
# Exit: 0 ok, 1 violations (printed with file:line), 2 bad usage.
##############################################################################
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TESTBED="test/sqlcipher-4.6.1-candidate"; RELEASE="consumer-v1"
DIR="${PULSE_ROOT:-$(cd "$HERE/.." && pwd)}/.github/workflows"
while [ $# -gt 0 ]; do
  case "$1" in
    --testbed) TESTBED="${2-}"; shift 2;; --release) RELEASE="${2-}"; shift 2;; --dir) DIR="${2-}"; shift 2;;
    *) echo "unknown argument: $1" >&2; exit 2;;
  esac
done
[ -d "$DIR" ] || { echo "no such directory: $DIR" >&2; exit 2; }
python3 - "$TESTBED" "$RELEASE" "$DIR" <<'PY'
import re, sys, glob, os
testbed, release, d = sys.argv[1:4]
# Read-only workflows allowed to run on pull_request events into the live branch.
PR_READONLY_ALLOWLIST = {
    'governance-tests.yml',
    'secret-scan.yml',
    'dependency-scan.yml',
    'pulse-ci.yml',
}
errors = []
def uncomment(s): return re.sub(r'\s+#.*$', '', s).strip()
def indent(s): return len(s) - len(s.lstrip(' '))
for path in sorted(glob.glob(os.path.join(d, '*.yml')) + glob.glob(os.path.join(d, '*.yaml'))):
    name = os.path.basename(path)
    L = open(path, encoding='utf-8').read().split('\n')
    # 1. checkout pinned to the release branch
    for i, ln in enumerate(L):
        if re.match(r'^\s*ref:\s*[\'"]?' + re.escape(release) + r'[\'"]?\s*(#.*)?$', ln):
            errors.append(f'{name}:{i+1}: checkout pins ref: {release}; the code under test must be the triggering ref')
    # 2. locate the top-level "on:" block
    start = next((i for i, ln in enumerate(L) if re.match(r'^(on|"on"|\'on\'):\s*(#.*)?$', ln)), None)
    if start is None: continue
    end = len(L)
    for j in range(start + 1, len(L)):
        if L[j].strip() and not L[j].lstrip().startswith('#') and indent(L[j]) == 0: end = j; break
    block = L[start + 1:end]
    # trigger keys are the children at the first indent level inside the block
    kids = [(i, ln) for i, ln in enumerate(block) if ln.strip() and not ln.lstrip().startswith('#')]
    if not kids: continue
    base = min(indent(ln) for _, ln in kids)
    keys = [(i, re.match(r'^\s*([A-Za-z_]+):', ln).group(1)) for i, ln in kids if indent(ln) == base and re.match(r'^\s*([A-Za-z_]+):', ln)]
    for n, (i, key) in enumerate(keys):
        lineno = start + 1 + i + 1
        stop = keys[n + 1][0] if n + 1 < len(keys) else len(block)
        sub = block[i + 1:stop]
        if key in ('schedule', 'workflow_run'):
            errors.append(f'{name}:{lineno}: "{key}:" runs against the default branch; not allowed while nothing may run on {release}')
            continue
        if key not in ('push', 'pull_request', 'pull_request_target'): continue
        vals = None
        for k, ln in enumerate(sub):
            m = re.match(r'^(\s*)branches:\s*(.*)$', ln)
            if not m: continue
            rest = uncomment(m.group(2))
            if rest.startswith('['):
                vals = [v.strip().strip('\'"') for v in rest.strip('[]').split(',') if v.strip()]
            else:
                vals = []
                for nx in sub[k + 1:]:
                    lm = re.match(r'^\s*-\s*(.+)$', nx)
                    if not lm: break
                    vals.append(uncomment(lm.group(1)).strip('\'"'))
            break
        if vals is None:
            errors.append(f'{name}:{lineno}: "{key}:" has no branches filter, so it runs for every branch including {release}')
        else:
            live_ok = key == 'pull_request' and name in PR_READONLY_ALLOWLIST
            if release in vals and not live_ok:
                errors.append(f'{name}:{lineno}: "{key}:" lists {release}; only allowlisted read-only workflows may run on pull_request into {release}')
            if testbed not in vals: errors.append(f'{name}:{lineno}: "{key}:" does not list the test-bed branch {testbed}')
if errors:
    print('FAIL:')
    for e in errors: print('  ' + e)
    sys.exit(1)
print(f'OK: only allowlisted read-only pull_request checks can run on {release}; every push/pull_request list includes {testbed}')
PY

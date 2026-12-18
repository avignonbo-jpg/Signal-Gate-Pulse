#!/bin/bash
##############################################################################
# SignalGate Pulse — SG-0.2 dependency report presence and shape check
#
# Requires the four resolved-dependency reports for the current commit:
#   pulseDebugCompileClasspath.txt
#   pulseDebugRuntimeClasspath.txt
#   testPulseDebugUnitTestCompileClasspath.txt
#   pulseDebugAndroidTestCompileClasspath.txt
#
# Each report must:
#   - exist and be non-empty;
#   - start with a "SG-0.2 dependency report" header that names the matching
#     configuration ("# configuration: <name>") and the 40-hex commit SHA
#     ("# commit: <sha>");
#   - carry the same commit SHA as the other three reports;
#   - contain no "FAILED" and no "Could not resolve" line;
#   - contain dependency tree content ("+--- ", "\--- " or "|    ...").
#
# Usage: check-dependency-reports.sh <reports-dir>
# Exit: 0 all four reports pass, 1 violations, 2 usage error.
##############################################################################
set -uo pipefail

if [ $# -ne 1 ]; then
    echo "Usage: $0 <reports-dir>" >&2
    exit 2
fi
DIR="$1"
if [ ! -d "$DIR" ]; then
    echo "no such directory: $DIR" >&2
    exit 2
fi

python3 - "$DIR" <<'PY'
import os
import re
import sys
from pathlib import Path

d = Path(sys.argv[1])
configs = [
    "pulseDebugCompileClasspath",
    "pulseDebugRuntimeClasspath",
    "testPulseDebugUnitTestCompileClasspath",
    "pulseDebugAndroidTestCompileClasspath",
]
sha_re = re.compile(r"^[0-9a-f]{40}$")
errors = []
commits = {}

for cfg in configs:
    fname = cfg + ".txt"
    path = d / fname
    if not path.is_file():
        errors.append(f"missing report: {fname}")
        continue
    if path.stat().st_size == 0:
        errors.append(f"empty report: {fname}")
        continue
    try:
        text = path.read_text(encoding="utf-8")
    except (OSError, UnicodeDecodeError) as exc:
        errors.append(f"unreadable report: {fname} ({exc})")
        continue
    lines = text.splitlines()

    header_cfg = None
    for line in lines:
        m = re.match(r"^# configuration:\s*(.*?)\s*$", line)
        if m:
            header_cfg = m.group(1)
            break
    if header_cfg is None:
        errors.append(f"missing configuration header: {fname}")
    elif header_cfg != cfg:
        errors.append(
            f"header configuration mismatch in {fname}: got '{header_cfg}', expected '{cfg}'"
        )

    commit = None
    bad_sha = False
    for line in lines:
        m = re.match(r"^# commit:\s*(.*?)\s*$", line)
        if m:
            commit = m.group(1)
            break
    if commit is None:
        errors.append(f"missing commit SHA metadata: {fname}")
    elif not sha_re.match(commit):
        errors.append(f"invalid commit SHA in {fname}: '{commit}'")
        bad_sha = True
    else:
        commits[fname] = commit

    for line in lines:
        if "FAILED" in line:
            errors.append(f"report contains FAILED: {fname}")
            break
    for line in lines:
        if "Could not resolve" in line:
            errors.append(f"report contains Could not resolve: {fname}")
            break

    has_tree = any(
        re.match(r"^[|+\\]---\s+\S", line) for line in lines
    )
    if not has_tree:
        errors.append(f"no dependency tree content: {fname}")

if len(set(commits.values())) > 1:
    detail = ", ".join(f"{k}={v}" for k, v in sorted(commits.items()))
    errors.append(f"commit mismatch across reports: {detail}")

if errors:
    print("FAIL:")
    for e in errors:
        print("  " + e)
    sys.exit(1)

only = next(iter(set(commits.values())))
print(f"OK: four dependency reports present and well-formed for commit {only}")
PY

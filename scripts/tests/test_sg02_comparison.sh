#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
EVIDENCE="$ROOT/evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986"
COMPARISON="$EVIDENCE/declared-resolved-comparison.md"

if [[ ! -f "$COMPARISON" ]]; then
  echo "FAIL: missing G4 comparison artifact: $COMPARISON" >&2
  exit 1
fi

[[ -f "$EVIDENCE/run-metadata.json" ]] || { echo "FAIL: missing run-metadata.json" >&2; exit 1; }

run_check() {
  python3 - "$ROOT" "$1" "$EVIDENCE/run-metadata.json" <<'PY'
import json
import pathlib
import re
import sys

root = pathlib.Path(sys.argv[1])
comparison = pathlib.Path(sys.argv[2]).read_text()
metadata = json.loads(pathlib.Path(sys.argv[3]).read_text())
expected = {
    "SQLCipher", "Room", "SQLite", "Kotlin", "Koin",
    "WorkManager", "Compose", "Test libraries",
}
headings = set(re.findall(r"^### Group: (.+)$", comparison, re.MULTILINE))
missing = expected - headings
if missing:
    raise SystemExit(f"FAIL: missing comparison groups: {sorted(missing)}")
if metadata.get("commit") != "5e87663e176e3f4e54b84334da32d134718c2986":
    raise SystemExit("FAIL: archived evidence commit is not unambiguous")
if metadata.get("scope", {}).get("excludedRuntimeClasspathsByOwnerDecision2026_12_18") is None:
    raise SystemExit("FAIL: runtime-classpath exclusion is not recorded")
if "**Agent-authored comparison.**" not in comparison:
    raise SystemExit("FAIL: comparison is not labeled agent-authored")
hashed = {f["path"] for f in metadata.get("files", [])}
if "declared-resolved-comparison.md" in hashed:
    raise SystemExit("FAIL: agent-authored comparison must not be among the 34 hashed files")
if not re.search(r"`androidx\.room:room-compiler`.*not captured", comparison):
    raise SystemExit("FAIL: room-compiler coverage gap is not recorded")
for line in comparison.splitlines():
    if line.startswith("|") and "|" in line[1:]:
        cells = [c.strip() for c in line.strip("|").split("|")]
        if len(cells) >= 5 and cells[0] not in {"Coordinate", "---"}:
            resolved_codes = re.findall(r"`([^`]+)`", cells[2])
            resolved = resolved_codes[0] if resolved_codes else cells[2].strip('`')
            report = pathlib.Path(cells[4].strip('`'))
            if not report.is_absolute():
                report = root / report
            if resolved and resolved != "not captured" and not report.exists():
                raise SystemExit(f"FAIL: report path does not exist: {report}")
            if resolved and resolved != "not captured" and resolved not in report.read_text(errors="replace"):
                raise SystemExit(f"FAIL: resolved value {resolved!r} absent from {report}")
print("PASS: SG-0.2 declared/resolved comparison contains all eight groups and report-backed values")
PY
}

# Real artifact must pass.
run_check "$COMPARISON"

# Mutation cases: wrong resolved value and missing group must each fail.
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
python3 - "$COMPARISON" "$TMP/wrong-resolved.md" "$TMP/missing-group.md" <<'PY'
import pathlib
import sys

src = pathlib.Path(sys.argv[1]).read_text()

old = "| `4.6.1` (`android/app/build.gradle:185`) | `4.6.1` |"
new = "| `4.6.1` (`android/app/build.gradle:185`) | `9.9.9` |"
assert src.count(old) == 1, "SQLCipher row not found for wrong resolved value mutation"
pathlib.Path(sys.argv[2]).write_text(src.replace(old, new))

heading = "### Group: Koin\n"
assert src.count(heading) == 1, "Koin heading not found for missing group mutation"
pathlib.Path(sys.argv[3]).write_text(src.replace(heading, ""))
PY

if run_check "$TMP/wrong-resolved.md" >"$TMP/out" 2>&1; then
  echo "FAIL: mutation with wrong resolved value was accepted" >&2
  exit 1
fi
grep -q "FAIL: resolved value" "$TMP/out" || {
  echo "FAIL: wrong resolved value mutation did not report a resolved value error" >&2
  cat "$TMP/out" >&2
  exit 1
}
echo "PASS: mutation with wrong resolved value is rejected"

if run_check "$TMP/missing-group.md" >"$TMP/out" 2>&1; then
  echo "FAIL: mutation with a missing group was accepted" >&2
  exit 1
fi
grep -q "FAIL: missing comparison groups" "$TMP/out" || {
  echo "FAIL: missing group mutation did not report a missing group error" >&2
  cat "$TMP/out" >&2
  exit 1
}
echo "PASS: mutation with a missing group is rejected"

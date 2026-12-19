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
python3 - "$ROOT" "$COMPARISON" "$EVIDENCE/run-metadata.json" <<'PY'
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

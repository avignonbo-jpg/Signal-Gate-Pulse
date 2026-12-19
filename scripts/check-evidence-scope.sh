#!/bin/bash
##############################################################################
# SignalGate Pulse — SG-0.1 baseline evidence manifest and scope check
#
# Checked rules from Build-Plan.md SG-0.1 (static evidence control, not a build,
# test or runtime result):
#   1. the pinned baseline commit equals
#      afaa165a20bdcf12f17cfea16ba3fdb9613967ad;
#   2. source, test-source, CI, documentation and runtime evidence are listed
#      separately, and every file list matches the pinned baseline git tree;
#   3. every listed path stays inside the allowed nested scopes; any
#      branch-root file path is rejected;
#   4. every recorded inspection command stays inside the allowed nested scopes;
#   5. recorded Android/Gradle declarations match the pinned baseline files.
#
# Usage: check-evidence-scope.sh [--manifest FILE] [--expected-commit SHA] [--root DIR]
# Exit: 0 ok, 1 findings, 2 usage error
##############################################################################
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="${PULSE_ROOT:-$(cd "$HERE/.." && pwd)}"
MANIFEST="$ROOT/evidence/sg-0.1/evidence-manifest.json"
EXPECTED="afaa165a20bdcf12f17cfea16ba3fdb9613967ad"
while [ $# -gt 0 ]; do
  case "$1" in
    --manifest) MANIFEST="${2-}"; shift 2;;
    --expected-commit) EXPECTED="${2-}"; shift 2;;
    --root) ROOT="${2-}"; shift 2;;
    *) echo "unknown argument: $1" >&2; exit 2;;
  esac
done
[ -f "$MANIFEST" ] || { echo "no such manifest: $MANIFEST" >&2; exit 2; }
git -C "$ROOT" rev-parse --git-dir >/dev/null 2>&1 || { echo "not a git repository: $ROOT" >&2; exit 2; }

python3 - "$ROOT" "$MANIFEST" "$EXPECTED" <<'PY'
import json
import re
import subprocess
import sys

root, mpath, expected = sys.argv[1:4]
errs = []

def git(*args):
    r = subprocess.run(["git", "-C", root, *args], text=True, capture_output=True)
    return r.returncode, r.stdout, r.stderr

try:
    m = json.load(open(mpath, encoding="utf-8"))
except Exception as e:
    print(f"FAIL:\n  manifest is not valid JSON: {e}")
    sys.exit(1)

if not isinstance(m, dict):
    print("FAIL:\n  manifest root must be a JSON object")
    sys.exit(1)

if m.get("manifestVersion") != 1:
    errs.append("manifestVersion must be 1")
if m.get("step") != "SG-0.1":
    errs.append("step must be SG-0.1")

base = m.get("pinnedBaselineCommit", "")
if not isinstance(base, str) or not re.fullmatch(r"[0-9a-f]{40}", base):
    errs.append("pinnedBaselineCommit must be a 40-character lowercase hex commit SHA")
if base != expected:
    errs.append(
        f"pinnedBaselineCommit {base!r} does not match the expected pinned baseline {expected}"
    )

expected_ok = False
rc, out, _ = git("cat-file", "-t", expected)
if rc != 0 or out.strip() != "commit":
    errs.append(f"pinned baseline {expected} is not available in the git object store")
else:
    expected_ok = True

if m.get("branch") != "test/sqlcipher-4.6.1-candidate":
    errs.append("branch must be test/sqlcipher-4.6.1-candidate")
if m.get("repository") != "https://github.com/avignonbo-jpg/Signal-Gate-Pulse":
    errs.append("repository must be https://github.com/avignonbo-jpg/Signal-Gate-Pulse")
if m.get("androidProjectPath") != "android":
    errs.append("androidProjectPath must be android")

ALLOWED_PREFIXES = ["android/", ".github/", "docs/"]
CLASS_PREFIXES = {
    "source": ["android/app/src/main/"],
    "testSource": ["android/app/src/test/", "android/app/src/androidTest/"],
    "ci": [".github/workflows/"],
    "documentation": ["docs/"],
}

def path_error(p, prefixes):
    if not isinstance(p, str) or not p:
        return "path is empty or not a string"
    if p.startswith("/") or "\\" in p:
        return f"path {p!r} is not a relative POSIX path"
    parts = p.split("/")
    if ".." in parts or "." in parts:
        return f"path {p!r} contains a path-traversal or dot segment"
    if len(parts) < 2:
        return f"branch-root file path {p!r} is outside the nested evidence scope"
    if not p.startswith(tuple(ALLOWED_PREFIXES)):
        return f"path {p!r} is outside the allowed nested prefixes {ALLOWED_PREFIXES}"
    if prefixes is not None and not p.startswith(tuple(prefixes)):
        return f"path {p!r} is outside the class prefixes {prefixes}"
    return None

ins = m.get("inspection")
if not isinstance(ins, dict):
    errs.append("inspection object is missing")
else:
    prefixes = ins.get("allowedPathPrefixes")
    if prefixes != ALLOWED_PREFIXES:
        errs.append(f"inspection.allowedPathPrefixes must be {ALLOWED_PREFIXES}")
    commands = ins.get("commands")
    if not isinstance(commands, list) or not commands:
        errs.append("inspection.commands must be a non-empty list")
    else:
        sha = re.escape(expected)
        allowed_cmd = [
            r"^git rev-parse HEAD$",
            r"^git diff --check$",
            r"^find android -type f \| sort$",
            rf"^git cat-file -t {sha}$",
            rf"^git ls-tree -r --name-only {sha} -- (android|android/app/src/main|android/app/src/test|android/app/src/androidTest|\.github/workflows|docs)$",
            rf"^git show {sha}:android/(settings\.gradle|build\.gradle|gradle/wrapper/gradle-wrapper\.properties|app/build\.gradle)$",
        ]
        for c in commands:
            if not isinstance(c, str) or not any(re.fullmatch(pat, c) for pat in allowed_cmd):
                errs.append(f"inspection command is outside the allowed nested scope: {c!r}")

ev = m.get("evidence")
if not isinstance(ev, dict):
    errs.append("evidence object is missing")
else:
    for cls in ("source", "testSource", "ci", "documentation", "runtime"):
        item = ev.get(cls)
        if not isinstance(item, dict):
            errs.append(f"evidence class missing or not an object: {cls}")
            continue
        if cls == "runtime":
            items = item.get("items")
            if not isinstance(items, list):
                errs.append("runtime.items must be a list")
                continue
            if item.get("count") != len(items):
                errs.append(
                    f"runtime.count {item.get('count')!r} does not match {len(items)} runtime items"
                )
            for p in items:
                e = path_error(p, None)
                if e:
                    errs.append(f"runtime: {e}")
            if items:
                errs.append("runtime.items must be empty at baseline SG-0.1")
            continue
        prefixes = CLASS_PREFIXES[cls]
        if item.get("pathPrefixes") != prefixes:
            errs.append(f"{cls}.pathPrefixes must be {prefixes}")
        files = item.get("files")
        if not isinstance(files, list):
            errs.append(f"{cls}.files must be a list")
            continue
        if item.get("count") != len(files):
            errs.append(f"{cls}.count {item.get('count')!r} does not match {len(files)} listed files")
        if len(set(files)) != len(files):
            errs.append(f"{cls}: duplicate file paths")
        if files != sorted(files):
            errs.append(f"{cls}: files are not sorted")
        for p in files:
            e = path_error(p, prefixes)
            if e:
                errs.append(f"{cls}: {e}")
        if expected_ok:
            pathspecs = [p.rstrip("/") for p in prefixes]
            rc, out, err = git("ls-tree", "-r", "--name-only", expected, "--", *pathspecs)
            if rc != 0:
                errs.append(f"{cls}: could not read pinned baseline tree: {err.strip()}")
            else:
                want = sorted(line for line in out.splitlines() if line)
                if files != want:
                    missing = sorted(set(want) - set(files))
                    extra = sorted(set(files) - set(want))
                    errs.append(
                        f"{cls}: file list differs from pinned baseline {expected[:12]} "
                        f"(missing {len(missing)} e.g. {missing[:3]}; unexpected {len(extra)} e.g. {extra[:3]})"
                    )

decl = m.get("declarations")
if not isinstance(decl, dict):
    errs.append("declarations object is missing")
elif expected_ok:
    def show(path):
        rc, out, err = git("show", f"{expected}:{path}")
        if rc != 0:
            errs.append(f"could not read pinned baseline file {path}: {err.strip()}")
            return ""
        return out

    settings = show("android/settings.gradle")
    top = show("android/build.gradle")
    wrapper = show("android/gradle/wrapper/gradle-wrapper.properties")
    app = show("android/app/build.gradle")

    def grab(text, pattern, label):
        mm = re.search(pattern, text)
        if not mm:
            errs.append(f"could not read {label} from the pinned baseline")
            return None
        return mm.group(1)

    modules = [f":{x}" for x in re.findall(r"include\s+['\"]:([^'\"]+)['\"]", settings)]
    if m.get("includedModules") != modules:
        errs.append(
            f"includedModules {m.get('includedModules')!r} does not match pinned baseline {modules!r}"
        )

    wants = {
        "rootProjectName": grab(settings, r"rootProject\.name\s*=\s*['\"]([^'\"]+)['\"]", "rootProject.name"),
        "namespace": grab(app, r'namespace\s+"([^"]+)"', "namespace"),
        "buildTools": grab(top, r'buildToolsVersion\s*=\s*"([^"]+)"', "buildToolsVersion"),
        "agp": grab(top, r"com\.android\.tools\.build:gradle:([0-9.]+)", "AGP version"),
        "kotlin": grab(top, r'kotlinVersion\s*=\s*"([^"]+)"', "kotlinVersion"),
        "ksp": grab(top, r'kspVersion\s*=\s*"([^"]+)"', "kspVersion"),
        "jvmTarget": grab(top, r'jvmTarget\s*=\s*"([^"]+)"', "jvmTarget"),
        "gradleWrapper": grab(wrapper, r"gradle-([0-9.]+)-(?:all|bin)\.zip", "Gradle wrapper version"),
    }
    for key, want in wants.items():
        if want is not None and decl.get(key) != want:
            errs.append(
                f"declaration {key} does not match pinned baseline (manifest {decl.get(key)!r}, baseline {want!r})"
            )
    for key, pat, label in (
        ("compileSdk", r"compileSdkVersion\s*=\s*(\d+)", "compileSdkVersion"),
        ("targetSdk", r"targetSdkVersion\s*=\s*(\d+)", "targetSdkVersion"),
        ("minSdk", r"minSdkVersion\s*=\s*(\d+)", "minSdkVersion"),
    ):
        want = grab(top, pat, label)
        if want is not None and decl.get(key) != int(want):
            errs.append(
                f"declaration {key} does not match pinned baseline (manifest {decl.get(key)!r}, baseline {want!r})"
            )
    app_ids = re.findall(r'applicationId\s+"([^"]+)"', app)
    ids = decl.get("applicationIds")
    if not isinstance(ids, dict) or [ids.get("defaultConfig"), ids.get("pulse")] != app_ids:
        errs.append(
            f"declaration applicationIds {ids!r} does not match pinned baseline {app_ids!r}"
        )

if errs:
    print("FAIL:")
    for e in errs:
        print("  " + e)
    sys.exit(1)

counts = {k: len(ev[k]["files"]) for k in ("source", "testSource", "ci", "documentation")}
print(
    f"OK: SG-0.1 baseline manifest matches pinned commit {expected}; "
    f"{counts['source']} source, {counts['testSource']} test-source, {counts['ci']} CI, "
    f"{counts['documentation']} documentation, 0 runtime entries; "
    "all paths and commands stay inside android/, .github/ and docs/."
)
PY

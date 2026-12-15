#!/bin/bash
##############################################################################
# SignalGate Pulse — contract consistency check
#
# Checks Architecture-Contract.md against itself and against Source-Of-Truth.md, so a
# miscount or a dangling reference cannot go unnoticed (including when an automated
# task edits the contract):
#   1. every rule is defined once, as "**AC-XXX-NNN** — MUST|MUST NOT|SHOULD: ..." (any family code length);
#   2. the gap register (Appendix A) and the traceability matrix (Appendix B) list exactly those rules;
#   3. the Totals line equals the real counts (rules, and each status);
#   4. every rule has Rationale, Verification, Owner layer and Severity lines;
#   5. every AC- identifier cited anywhere is a defined rule;
#   6. every evidence identifier in the register exists in the Source-Of-Truth, or is a
#      defined rule written without its AC- prefix.
# Optional: --plan FILE also requires every AC- identifier in the plan to be a defined rule
# (run by Governance Tests against Build-Plan.md; R-1 mapping is proposed pending owner review).
#
# Usage: check-contract.sh [--contract F] [--sot F] [--plan F]      Exit: 0 ok, 1 findings, 2 usage
##############################################################################
set -uo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="${PULSE_ROOT:-$(cd "$HERE/.." && pwd)}"
CONTRACT="$ROOT/Architecture-Contract.md"; SOT="$ROOT/Source-Of-Truth.md"; PLAN=""
while [ $# -gt 0 ]; do
  case "$1" in --contract) CONTRACT="${2-}"; shift 2;; --sot) SOT="${2-}"; shift 2;; --plan) PLAN="${2-}"; shift 2;;
    *) echo "unknown argument: $1" >&2; exit 2;; esac
done
[ -f "$CONTRACT" ] || { echo "no such file: $CONTRACT" >&2; exit 2; }
[ -f "$SOT" ] || { echo "no such file: $SOT" >&2; exit 2; }
[ -z "$PLAN" ] || [ -f "$PLAN" ] || { echo "no such file: $PLAN" >&2; exit 2; }
python3 - "$CONTRACT" "$SOT" "$PLAN" <<'PY'
import re, sys
from collections import Counter
cpath, spath, ppath = sys.argv[1:4]
c = open(cpath, encoding='utf-8').read(); sot = open(spath, encoding='utf-8').read()
errs = []
defined = re.findall(r'^\*\*(AC-[A-Z]+-\d{3})\*\* — (?:MUST NOT|MUST|SHOULD): ', c, re.M)
D = set(defined)
dups = sorted(k for k, v in Counter(defined).items() if v > 1)
if dups: errs.append(f'rules defined more than once: {dups}')
def section(a, b):
    i = c.find(a)
    if i < 0: errs.append(f'section "{a}" not found'); return ''
    j = c.find(b, i)
    return c[i:j if j > 0 else len(c)]
A = section('## Appendix A', '## Appendix B'); B = section('## Appendix B', '## Appendix C')
reg = re.findall(r'^\| (AC-[A-Z]+-\d{3}) \| ([A-Z-]+) \| (.*?) \|\s*$', A, re.M)
trace = [l.split('|')[1].strip() for l in B.split('\n') if l.startswith('| AC-')]
rid = [r[0] for r in reg]
if sorted(rid) != sorted(defined):
    errs.append(f'register rows differ from definitions: missing {sorted(D - set(rid))[:5]}, extra {sorted(set(rid) - D)[:5]}')
if sorted(trace) != sorted(defined):
    errs.append(f'traceability rows differ from definitions: missing {sorted(D - set(trace))[:5]}, extra {sorted(set(trace) - D)[:5]}')
st = Counter(r[1] for r in reg)
m = re.search(r'Totals: (\d+) rules; (\d+) COMPLIANT, (\d+) NON-COMPLIANT, (\d+) BLOCKED-ON-VERIFICATION', c)
if not m: errs.append('no "Totals: N rules; a COMPLIANT, b NON-COMPLIANT, c BLOCKED-ON-VERIFICATION" line found')
else:
    want = tuple(int(x) for x in m.groups()); got = (len(defined), st['COMPLIANT'], st['NON-COMPLIANT'], st['BLOCKED-ON-VERIFICATION'])
    if want != got: errs.append(f'Totals line says {want} but the contract has {got} (rules, compliant, non-compliant, blocked)')
for label, pat in (('Rationale', r'^- Rationale:'), ('Verification', r'^- Verification:'), ('Owner layer', r'^- Owner layer:'), ('Severity', r'^- Severity:')):
    n = len(re.findall(pat, c, re.M))
    if n != len(defined): errs.append(f'{n} "{label}" lines for {len(defined)} rules')
for x in sorted(set(re.findall(r'AC-[A-Z]+-\d{3}', c)) - D): errs.append(f'cited rule is not defined: {x}')
idpat = r'(?<![A-Za-z0-9-])[A-Z][A-Z0-9]*(?:-R)?-\d{3}(?![0-9])'
SOT = set(re.findall(idpat, sot))
def evid(txt):
    out = set()
    for mm in re.finditer(r'((?:[A-Z][A-Z0-9]*(?:-R)?))-(\d{3})(?:\s*[–-]\s*(?:(?:[A-Z][A-Z0-9]*(?:-R)?)-)?(\d{3}))?', txt):
        fam = mm.group(1)
        if fam.startswith('AC') or fam in ('MASVS', 'MASTG'): continue
        out.add(f'{fam}-{int(mm.group(2)):03d}')
        if mm.group(3): out.add(f'{fam}-{int(mm.group(3)):03d}')
    return out
for r in reg:
    for x in sorted(evid(r[2])):
        if x not in SOT and ('AC-' + x) not in D: errs.append(f'{r[0]}: evidence {x} is not in the Source-Of-Truth and is not a rule')
plan_n = 0
if ppath:
    p = open(ppath, encoding='utf-8').read()
    bad = sorted(set(re.findall(r'AC-\d{3}\b', p)) | {x for x in re.findall(r'AC-[A-Z]+-\d{3}', p) if x not in D})
    plan_n = len(bad)
    if bad: errs.append(f'plan cites {len(bad)} identifiers that are not defined rules, for example {bad[:6]}')
if errs:
    print('FAIL:'); [print('  ' + e) for e in errs]; sys.exit(1)
print(f'OK: {len(defined)} rules; register, traceability and Totals agree; all citations and evidence resolve' + (f'; plan citations resolve' if ppath else ''))
PY

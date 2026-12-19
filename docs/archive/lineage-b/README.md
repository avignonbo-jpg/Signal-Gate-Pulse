# Lineage B: Phase R bundle (reference only)

A parallel governance set written against `consumer-v1` at commit `27dc736` plus an
uncommitted snapshot (`1b38a22`), dated 2026-11. It is **not authoritative on this branch**.

- Its identifiers (`INV-0xx`, `T-xxx`, `D-xx`, `EX-xx`) do not exist in the live
  `Architecture-Contract.md`, and its owner decisions (D3-LEDGER, D12, D17, D18) are not
  recorded in this branch's ledger.
- Every shell script here carries a `.txt` suffix on purpose, so nothing runs by accident.
  In particular, do not run `install-phase-r.sh`: it expects history this branch lacks and
  would overwrite the live contract and source of truth.
- Kept because it holds reusable material: the Manus task schema
  (`docs/SignalGate-Pulse-Manus-Instructions-B1.json`), the governance-references and
  shrink check (`scripts/check-governance-refs.sh.txt`), the pre-Play tripwire patch and
  checklist, and the reasoning behind its decisions. Anything adopted goes through
  `Build-Plan.md` first.
- Integrity: `sha256sum -c MANIFEST.sha256` from this folder.

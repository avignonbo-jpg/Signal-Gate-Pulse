# Signal-Gate Pulse — Consumer v1 Overview

This document is a practical project overview and setup guide for people who want to understand the app, run it locally, or explore collaboration opportunities.

It is intended to help future users and contributors understand the project direction and technical structure, not to serve as a strict, authoritative design specification.

## Current authoritative documents

Read these in this order. They live at the repository root.

- `Architecture-Contract.md`: the binding rules (`AC-` numbers). Its statuses are a snapshot of commit `afaa165`.
- `Source-Of-Truth.md`: verified facts about the code as of commit `afaa165`, plus an append-only "Changes since snapshot" table that grows with every ledger entry.
- `Build-Plan.md`: the ordered work (`SG-` steps, then the adopted items in Phase 10).
- `PROJECT_LEDGER.md`: the append-only history of every change. Its opening "Current State" and "Open Items" text is frozen history; the three documents above replace it as the live record.
- `CONTRACT-CLAUSE-SECURITY-FAILURE.md`: the owner-approved screening-failure policy, kept at the root until it is merged into the contract.
- `docs/archive/`: superseded documents, kept for history only. Nothing there is authoritative.

`consumer-v1` is the release branch. `test/sqlcipher-4.6.1-candidate` is the test bed where changes are validated before the pull request to `consumer-v1`.

---

## What is Signal-Gate Pulse?

Signal-Gate Pulse is a native Android application built with Kotlin to provide real-time call screening and protection for everyday users.

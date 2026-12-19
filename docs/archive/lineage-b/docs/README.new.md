# Signal-Gate Pulse — Consumer v1 Overview

This document is a practical project overview and setup guide for people who want to understand the app, run it locally, or explore collaboration opportunities.

It is intended to help future users and contributors understand the project direction and technical structure, not to serve as a strict, authoritative design specification.

## Where the project's truth lives

When documents disagree, the higher item wins and the lower one is corrected (full rule: `Architecture-Contract.md`, section 0.5):

1. The code and build configuration at the pinned commit, then CI runs that carry a run id.
2. `Architecture-Contract.md` — what must be true (version 2.1).
3. `PULSE-BUILD-PLAN.md` — what we will do, and in what order.
4. `Source-Of-Truth.md` — what is true now (revision B2; descriptive, never normative).
5. `PROJECT_LEDGER.md` — history; append-only; every sign-off is an entry here.

Older material is archived and not authoritative: `docs/archive/` (pre-rollover files exported from commit `fda4c83`) and `docs/audit/SOURCE_OF_TRUTH_2026-10-25.md`. Evidence behind the current documents is in `docs/audit/PULSE-BRANCH40-FINDINGS.md`.

`consumer-v1` is the active branch. Before anything is sent to Google Play, work through `PRE-PLAY-CHECKLIST.md` (a build guard refuses to produce a Play bundle until it is fully ticked).

---

## What is Signal-Gate Pulse?

Signal-Gate Pulse is a native Android application built with Kotlin to provide real-time call screening and protection for everyday users.

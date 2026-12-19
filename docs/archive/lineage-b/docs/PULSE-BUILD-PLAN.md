# SignalGate Pulse — Build Plan, Rev B1

Status: DRAFT for owner adoption. Mutable: task status changes here as work lands.
Governs: order, scope and gates of work. Subordinate to `Architecture-Contract.md (v2.1)`.
Facts live in `Source-Of-Truth.md (rev B2)`. History lives in `PROJECT_LEDGER.md`.
Baseline SHA: `27dc7364a9e161a038f93323091cf023bb671fe6` (branch 40 = `origin/consumer-v1` head, 2026-10-28).

This plan reconciles the Manus Rev6 JSON, the 2026-10-18 audit report, the open ledger items and
`PULSE-BRANCH40-FINDINGS.md`. The Rev6 "Consolidated Build Plan" file turned out to be the audit snapshot under a new name (no tasks), so the Manus JSON is the only source of the Rev6 task list. Requirements from the pre-rollover security plan are restored in §12.

## 1. Plan and ledger: keep them separate

Recommendation: do not make the signed build plan the ledger. Reasons:

1. `scripts/check-ledger-updated.sh` requires `PROJECT_LEDGER.md` to be append-only: preamble and every older entry byte-for-byte frozen. A plan whose task statuses change cannot live there.
2. A plan says what will be done and changes; a signature says "I checked this scope at this SHA" and must never change. Mixing them lets a later edit silently alter what was signed.
3. The ledger is already the repo's signed record (every entry has a `Signature:` line). Reusing it keeps one signature mechanism that CI already checks.

Mechanism (keeps your intent that everyone who worked on Pulse signs):

- Each person or entity signs by appending **one ledger entry per sign-off** (template in §9).
- This plan carries only a **Sign-off Index** (§9): who, scope, SHA, ledger entry title. The index points to the entry; it never replaces it.
- The existing ledger preamble ("Current State", "Open Items") is frozen as-is. T-004 appends an entry declaring those items historical; live status moves to §4–§8 of this plan.

A human owner approves all gates. An AI entity's signature means: "I checked the stated scope against the stated SHA, here is what I could not check." It is not approval.

## 2. Global guardrails (carried from Manus Rev6, with corrections)

1. `allowed_files` is the complete scope. Touching another file is stop-and-flag. **Correction:** every task below lists the files it genuinely needs, including tests and gate files (Rev6 omitted several; see findings X-10, X-12).
2. Forbidden actions are absolute; no workaround to the same outcome.
3. Never weaken CI, delete a test, or lower a count. Gate-file edits (`scripts/*.sh`, `.github/workflows/*`) always carry `human_gate: true`.
4. Any seed/bootstrap work goes through the single coordinator (INV-016) once it exists.
5. Human-gated tasks stop and wait. Decision options are exhaustive; if none fit, stop and flag.
6. Read the full target file and its neighbours before editing it. Do not delete a file on search evidence alone.
7. One truthful ledger entry per task, win or lose (template §9).
8. Run the task's acceptance commands locally before pushing.
9. **Test-total change protocol** (until T-104): any PR that adds or removes `@Test` methods changes exactly three places in the same PR: `wp-2-build-gates.yml` expected dict, `check-test-integrity.sh` required string, `Source-Of-Truth.md (rev B2)` §4.1.
10. No timing-improvement claim without same-device before/after evidence.
11. Do not edit existing governance files except where a task lists them. New governance content goes in new files or new ledger entries.

## 3. Status key

`open` · `blocked(<id>)` · `in-progress` · `done(<SHA>,<run id>)` · `retired(<ledger entry>)`
`H` = human gate (stop for owner input). `G` = touches a CI/gate file (implies H).

## 4. Phase R — re-baseline (hard gate: nothing in later phases starts until T-001..T-005 are done)

| ID | Task | Files | Acceptance | Gate |
|---|---|---|---|---|
| T-001 | Baseline is pinned (`27dc736`). Restore the pre-rollover versions from `fda4c83` as **new** files under `docs/archive/` (`git show fda4c83:<file>`; do not overwrite the live ones): ledger (1,473 lines), security plan (582), README (239), contract v4 (189), `Source-Of-Truth.md`. Triage them using §12. | new files in `docs/archive/` | Archive files exist; one ledger entry marks each requirement kept (→ plan task) or retired (reason) | H |
| T-002 | Adopt precedence and ledger structure (D14). | none until decided | Decision recorded in ledger | H |
| T-003 | Governance-integrity check: new `scripts/check-governance-refs.sh` that fails when a cited `Contract §N`/`INV-NNN`/task id does not resolve, or a governance `.md` loses more than 20% of its lines without a ledger entry. Wire it into `pulse-ci.yml` and `wp-2-build-gates.yml`. Add its name to the required strings in `check-test-integrity.sh`. | new script, two workflows, `check-test-integrity.sh` | Script exits 0 on the adopted tree and non-zero on a seeded failure (test with a scratch branch) | G |
| T-004 | Append one ledger entry declaring the existing preamble checklist historical and pointing to this plan for live status. No preamble edits. | `PROJECT_LEDGER.md` (append only) | `check-ledger-updated.sh` passes | — |
| T-005 | Adopt `Architecture-Contract.md (v2.1)` as `Architecture-Contract.md`; adopt `Source-Of-Truth.md (rev B2)`; move the old audit snapshot to `docs/audit/SOURCE_OF_TRUTH_2026-10-25.md` (no spaces); fix README and `Source-Of-Truth.md` pointers and point the ledger by appended entry only. **Do not merge** `docs/authoritative-source-of-truth-rev6` or `-rev6-pr`: same text under another name, it would create a second authority; archive or delete those branches after T-001. | the named files | Drift script Rule 0 still passes; T-003 passes; owner signature on contract adoption | H |

## 5. Phase 1 — contained fixes (after Phase R; may run in parallel unless noted)

| ID | Task (Manus origin) | Allowed files | Key acceptance | Gate |
|---|---|---|---|---|
| T-101 | Remove `BlocklistRepository` (Rev6 0.1, **scope corrected**). Swap to `SecurityRuleRepository` in `PendingCardViewModel`, `BlockedNumbersViewModel`, `ContactsViewModel`; remove binding in `AppModule.kt`; delete `BlocklistRepository.kt` last. **Also** update `KoinModuleTest.kt:137` and `GrayZoneReviewabilityTest.kt:79` which use it. | the 3 VMs, `AppModule.kt`, `BlocklistRepository.kt`, `KoinModuleTest.kt`, `GrayZoneReviewabilityTest.kt` | No production reference remains; `@Test` count unchanged; `testPulseDebugUnitTest` green incl. `KoinModuleTest` | — |
| T-102 | Build-gate the logcat route (Rev6 1.1). `BuildConfig.ENABLE_LOGCAT_SCREEN` true in debug, false in release; guard `NavGraph` route and Settings trigger. Verify `NavGraphRoutePolicyTest` still passes. | `app/build.gradle`, `NavGraph.kt`, `SettingsScreens.kt` | `assemblePulseRelease` and `assemblePulseDebug` succeed | — |
| T-103 | Default-deny source deletion (Rev6 2.1). **Note (2026-11-23): the current behavior is documented as deliberate for future user-created source types, so this is a decision, not a defect.** **Recommended option A** (allow-list of deletable types; everything else refused). Also fix `SourceRowControls.kt:59` so unknown types show no Remove. Add a test for an unknown persisted type. Record the A/B choice in the ledger first. | `DatabaseEntities.kt`, `DatabaseDAOs.kt`, `DataSourceRepository.kt`, `SourceRowControls.kt`, the three deletion tests, `SourceRowControlsTest.kt` | Unknown type refused; all existing deletion tests pass; test total updated per guardrail 9 | — |
| T-104 | (Optional, after Part 2) single source for the test total read by both the workflow and the integrity script. | `wp-2-build-gates.yml`, `check-test-integrity.sh`, new totals file | Both gates read the same value; integrity script still requires the gate | G |
| T-105 | Pin floating actions (Rev6 7.2): `dependency-scan.yml` lines 20, 35, 41; add `scripts/check-action-pins.sh` run from `pulse-ci.yml`. Look up real SHAs; never guess. | `dependency-scan.yml`, new script, `pulse-ci.yml` | Gate fails on any future floating tag | G |
| T-106 | Remove `navigation-fragment-ktx`, `navigation-ui-ktx` (Rev6 2.2); append DAO field-accessor Pass 2 to the drift script (Rev6 2.3). Separate PRs. | `app/build.gradle` / `check-architecture-drift.sh` | Debug build passes / script exits 0 with no false positive | G for the script |
| T-107 | Narrow R8 rules (Rev6 3.1). Fix the two rules that match nothing (`extends androidx.room.Entity`, `…Dao` are annotations). **Cannot be validated on a PR until T-405**; do T-405 first. | `proguard-rules.pro` | Release CI build, crash-diagnostic run and ledger entry before merge | H |
| T-108 | Release checksum and SBOM (Rev6 3.2). | `android/build.gradle`, `app/build.gradle`, `pulse-ci.yml` | `.apk` and `.sha256` in `pulse-release-{sha}`; retention ≥ 30 days | G |
| T-109 | Real-engine timeout test (Rev6 7.1, **scope corrected**): add the test, and update the total per guardrail 9. | `ScreeningServiceDeadlineTest.kt` (or one new test file), `wp-2-build-gates.yml`, `check-test-integrity.sh`, SOT B1 | One SECURITY_FAILURE response, no normal response; totals gate green | G |
| T-110 | **RETIRED 2026-11 by decision D18: the debug-log number is the recorded exception EX-06 in Contract v2.1; no code change.** (Original text, kept for history:) **Owner decision first (D18):** record the 2026-10-06 owner-authorized debug exception in the contract (T-413) or redact. This task applies only if the owner chooses redaction. Log redaction (INV-007). Add a `redactNumber()` helper; replace the raw log at `CallScreeningEngine.kt:76`; add a grep gate to the drift script for `Timber` lines interpolating number variables. | `CallScreeningEngine.kt`, new helper file, test, drift script | No raw number in any log line; gate fails on a seeded violation | G |

## 6. Part 2 — startup and screening (reconciles audit-report §5.1, ledger 10-28, Rev6 Part 6)

One focused PR sequence; terminal human gate at T-211. The 10-28 `withTimeoutOrNull` change stays in place until T-203 replaces it, and carries no claimed benefit until measured.

| ID | Task | Allowed files | Acceptance | Gate |
|---|---|---|---|---|
| T-201 | Inventory every DB-dependent ingress: `MainActivity`/`NavGraph` (`koinViewModel`), screening service (5 injects), `CallActionReceiver` (2), `CommunitySyncWorker` (2), `SyncBootReceiver` (schedule only), `PhoneStateReceiver` (no-op). Read each in full. | ledger entry only | Inventory in ledger; contract INV-016/012 confirmed against it | — |
| T-202 | (Warm-start numbers exist, see SOT §4.5; the first-run numbers do not. Restoring `AppLogCapture.install()` first makes them capturable from the in-app buffer.) Measure on a physical device, cold process, three runs: Keystore derivation, DB open, seed, first Koin resolution, first Telecom response. Use existing `StartupDiagnostics` markers. | none | Numbers in ledger with device and build id | H |
| T-203 | Decide D15 (bootstrap budget B, decision budget D) from T-202; require B + D + service overhead + margin < 5,000 ms. | none | Decision in ledger | H |
| T-204 | Coordinator + atomic seed (Rev6 6.2, **scope corrected**): new `DatabaseBootstrapCoordinator.kt`; seed and verification in one `withTransaction`; secure-DB open/Keystore/migration on `Dispatchers.IO`; remove `runBlocking` and the `withTimeoutOrNull` wrapper from `MainApplication`; `AppReadiness` becomes a projection of coordinator state, never set in catch/timeout. | coordinator (new), `MainApplication.kt`, `AppModule.kt`, `DatabaseInitializer.kt`, `SecureDatabase.kt`, `SecurityUtils.kt` (IO move only, reset semantics unchanged), `AppReadiness` file | Generic failure keeps encrypted data and wrapped secrets; `KeystoreInvalidatedException` reset unchanged; drift Rule 5 still passes | H |
| T-205 | Gate composition (Rev6 6.3): non-DB loading surface, retry on Failed, mount `NavGraph` only on Ready; preserve onboarding, consent, saved state and `signalgate://digest` links that arrive during init. | `MainActivity.kt`, startup/navigation files listed during T-201 | Fake pending coordinator proves zero DB-backed Koin resolution before Ready | — |
| T-206 | Screening gate with one shared deadline (Rev6 6.4, corrected): resolve dependencies **inside** the timed region; deadline value from D15; response before persistence; exactly one response in all six cases (malformed handle, bootstrap failure, readiness timeout, dependency failure, engine failure, success). | `SignalGateCallScreeningService.kt`, `CallScreeningEngine.kt` if needed | One-response tests green; mapping unchanged | — |
| T-207 | Gate `CallActionReceiver` (`goAsync`, bounded, failure = no mutation) and `CommunitySyncWorker` (documented retry results, no busy loop). | the two files | No DB access before Ready; worker retry tested | — |
| T-208 | Tests: coordinator (single-flight, shared result, no false Ready, cancellation), seed atomicity (rollback, idempotent, retained ids), UI states, screening, receiver/worker. Replace `StartupTimingTest`'s trivial assertion (do not leave both). Update totals per guardrail 9. Rewrite stale comments that cite "Contract §2" or call `BlocklistRepository` the first binding (`MainApplication`, `AppModule`) to cite INV-016. | new tests, `StartupTimingTest.kt`, `StartupDiagnostics.kt`, the comment files | Targeted JVM and instrumented suites green | G (totals) |
| T-209 | Run all required workflows on the final commit; compare same-device before/after. | none | All required checks green with run ids; evidence or "physical validation pending" stated | H |
| T-210 | Ledger entry (contract revision, files, tests, run ids, residual limits). | `PROJECT_LEDGER.md` append | Gate passes | — |
| T-211 | Open the PR against `consumer-v1`; do not merge. | none | `git diff --check` clean | H (owner merges) |

## 7. Part 3 — external source trust

| ID | Task | Acceptance | Gate |
|---|---|---|---|
| T-301 | **DECIDED 2026-11 (D17): defer FCC from v1.0 and remove the FTC fallback.** (Original:) | Decide FCC trust (Rev6 7.3 options A signed mirror / B lower-trust) **and** the FTC fallback (remove it, recommended, or sign it). Same decision frame for both. | Decision in ledger | H |
| T-302 | Implement the chosen options in `ReliableSourceManager.kt`, `ArtifactAuthenticityVerifier.kt`, contract §5 INV-018, plus tests. Option A: fail closed on missing or invalid signature. Option B: constraint (e.g. advisory-only) documented and enforced by a test. | Tests prove the stated behavior; no fetch path reaches `replaceSourceSnapshot()` unclassified | H |
| T-303 | Key rotation and revocation design: key id in the manifest, two pinned keys, revocation path; write the threat model for `signalgate-dnc-mirror` (branch protection, secret scope, who can run the signing workflow) and record owner (D13). | Design and mirror controls reviewed and recorded | H |
| T-304 | Product review of FCC *complaint* data as BLOCK at confidence 70. | Decision in ledger | H |

## 8. Phase 4 — release readiness, and hygiene

| ID | Task | Acceptance | Gate |
|---|---|---|---|
| T-401 | Permission audit (D5) using the register below; remove unused permissions and, if confirmed unneeded on a real device, `PhoneStateReceiver`. | Manifest matches register | H |
| T-402 | Gate: manifest `uses-permission` set must equal the register. | Fails on drift | G |
| T-403 | Final EULA text and version; privacy policy; D2 acceptance-record decision. | Recorded; `EULA_CURRENT_VERSION` no longer `placeholder-v0` | H |
| T-404 | **DEFERRED 2026-11 (D12): tracked by `PRE-PLAY-CHECKLIST.md` and a Gradle guard on release bundles (patch-03); do it before the first Play upload, in its own branch.** (Original:) | Decide release `applicationId` (D12) before any store upload; update drift Rule 0 and launch scripts together. | Decision and change in one PR | G |
| T-405 | Exercise R8 on pull requests: add an unsigned minified release assemble job to `pulse-ci.yml` (signing secrets are not available to PRs). | Job runs on PRs | G |
| T-406 | Real-device evidence: Telecom cold start, recovery, notification privacy, boot/update delivery (D4, D10). | Evidence in ledger | H |
| T-407 | Add `.github/CODEOWNERS`; decide whether `debug.keystore` stays committed; align JDK/runner versions across workflows. | Recorded | G |
| T-408 | BLOCK semantics (D11): wording in UI/docs and whether `skipCallLog=true` is intended. | Decision and matching UI text | H |
| T-901 | Fix `app/build.gradle` comment "schema versions 1–3" (Room is at 4). | — | — |
| T-902 | Check `ShieldStatusGlow.kt` `.hashCode()` vs `.toArgb()` (old Contract §9.4); fix or close. | — | — |
| T-903 | Compare existing tests with the old §10.2 list (five-tier matrix, fresh-install migration, Keystore invalidation); list gaps. | Gap list in ledger | — |
| T-904 | Confirm the dependency/CVE scan is a *required* status check on `consumer-v1` (branch protection is invisible from a zip). | Screenshot/ID recorded | H |
| T-905 | Close stale ledger items by appended entry: orphaned XML layouts (`res/layout` is gone), Rule 6 `ui/theme` (already in the drift script), HEURISTIC_FLAG. | Entry appended | — |
| T-906 | Rev6 backlog: BP-07 dead `DashboardViewModel` members, BP-10/11 (owner call first), BP-12 add-source comment. | — | H for BP-10/11 |

### Permission Register (starting point for T-401; owner confirms)

| Permission | Named feature | Status at baseline |
|---|---|---|
| `READ_CONTACTS` | Contacts allow-list import | used |
| `POST_NOTIFICATIONS`, `VIBRATE` | Review notifications, haptics | used |
| `INTERNET` | Source sync | used |
| `RECEIVE_BOOT_COMPLETED` | Reschedule sync | used |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Background reliability toggle | used |
| `READ_PHONE_STATE` | none (inert receiver) | candidate for removal after device check |
| `READ_PHONE_NUMBERS` | none found | candidate for removal |
| `ANSWER_PHONE_CALLS` | none found | candidate for removal |
| `READ_CALL_LOG`, `WRITE_CALL_LOG` | none found | candidate for removal (store policy risk) |

## 9. Owner decisions

| ID | Decision | Options | My recommendation (not a decision) |
|---|---|---|---|
| D1 | Drawer capability inventory, per screen | KEEP / MIGRATE / PURGE / DEFER | Decide per screen after Phase 1 |
| D2 | EULA persistence | three settings / one coherent record | One record with rollback test, before v1.0 |
| D3 | Light theme | dark-only / light supported | Dark-only for v1.0 unless a store requirement says otherwise |
| D4 | Real-device screening validation | record now / defer with risk accepted | Record now; it also feeds D15 |
| D5 | Permission audit | audit now / flag for removal | Audit now using the register |
| D6 | `SecurityRuleRepository` split | retain / split | Retain |
| D7 | Contacts source after skip | enabled-empty / disabled-on-skip / enable-on-first-import | Enable on first import |
| D8 | Retention 14 d / 250 entries | required / not required | The requirement is not in any current text: define it fully or drop it |
| D9 | `PrecedenceEngine` | remove / document deprecated | Remove (it is only constructed) |
| D10 | Boot receiver evidence | record now / defer with risk | Record now with D4 |
| D11 | BLOCK semantics and `skipCallLog` | keep silence-only / change | Owner product call; align wording either way |
| D12 | Release `applicationId` | keep `…multipoint.pulse` / change | Decide before any upload; it is permanent after |
| D13 | Owner and key custody for the mirror repo | name an owner | Name one and record it |
| D14 | Authority and ledger structure | keep plan and ledger separate / merge | Separate (§1) |
| D15 | Startup and decision deadline budgets | numbers from T-202 | Decide from measurements, not from the 2,000 ms placeholder |

## 10. Mapping from Rev6 JSON to this plan

| Rev6 | This plan | Change |
|---|---|---|
| 0.1 | T-101 | added two test files |
| 1.1 | T-102 | none |
| 2.1 | T-103 | added UI fix and test |
| 2.2, 2.3 | T-106 | none |
| 3.1 | T-107 | blocked on T-405 |
| 3.2 | T-108 | none |
| 5.1 | — | verify-only: still true |
| 6.1 | T-201, contract R1 | contract text now exists |
| 6.2 | T-204 | added `DatabaseInitializer`, `SecureDatabase`, `SecurityUtils` |
| 6.3 | T-205 | none |
| 6.4 | T-206 | resolution moved inside the deadline |
| 6.5 | T-207 | none |
| 6.6 | T-208 | totals protocol |
| 6.7, 6.8 | T-209..T-211 | none |
| 7.1 | T-109 | added gate files |
| 7.2 | T-105 | none |
| 7.3 | T-301/T-302 | adds FTC fallback |
| D1–D10 | D1–D10 | D8 reframed |
| BP-13 "resolved" | reopened under Part 2 | startup blocking is not resolved |

## 11. Sign-off

### Sign-off Index (this table is an index; each row points to an immutable ledger entry)

| Entity | Role | Scope attested | Baseline SHA | Plan rev | Ledger entry title | Date |
|---|---|---|---|---|---|---|
| Owner | approves gates | whole plan | | B1 | | |
| Claude | analysis and plan authoring | `PULSE-BRANCH40-FINDINGS.md`, SOT B1, Contract v2.1, this plan | | B1 | | |
| Manus | task execution | tasks it executes (list ids) | | B1 | | |
| other contributors | | | | | | |

### Ledger entry template (compatible with `check-ledger-updated.sh`)

Insert as the newest entry, directly above the previous newest entry. The first line must match `YYYY-MM-DD — Title`.

```
2026-MM-DD — Sign-off: <entity> on Plan B1 / Contract v2.1 (scope: <ids>)
Who: <entity, tool or person>
Baseline SHA: <sha>
Scope attested: <task or document ids>
Checked: <what was actually read, run or measured, with run ids>
Not checked: <what was not>
Files touched: <list or "none">
Contract consulted: <INV ids>
Status: <attested | attested with exceptions: …>
Signature: <entity> — <date>
--- End of ledger entry ---
```

## 12. Restored requirements and numbering map

Recovered from `fda4c83:SECURITY-DEVOPS-BUILD-PLAN.md` (582 lines, cut to 22 by `20748ce`). The active docs
no longer carry these, so they are re-adopted here as release gates. Owner may retire any with a ledger reason (T-001).

### 12.1 Four phase numbering schemes in circulation

| Scheme | Where | Example |
|---|---|---|
| Security plan Phases 0–7 | old `SECURITY-DEVOPS-BUILD-PLAN.md` | 4.0.7 pre-release gate, 6.5 permission audit, 7 RC gate |
| Release Roadmap Steps 1–8 | `SignalGate-Pulse-Release-Roadmap.md` | Step 3.6 = 4.0.7, Step 8 = Phase 7 |
| Next Architectural Plan Phases 0–9 | `SIGNALGATE-PULSE-NEXT-ARCHITECTURAL-BUILD-PLAN.md` | 8.2 permission audit, 9 RC gate |
| Manus JSON task ids and "Phase 5.2/5.4/5.5/1.4.4/8.2/9" | Rev6 JSON | D1–D10 cite the Next Architectural numbering |

This plan uses T-ids only. Old ids are cited in parentheses where they matter. Do not mint a fifth scheme.

### 12.2 Release candidate gates (from old Phase 7, plus new items)

A release candidate advances only when every gate has evidence in the ledger (run id or device record).

| Gate | Requirement | Plan tasks | State at baseline |
|---|---|---|---|
| RC-01 | INV-001..016 each have evidence | T-903 | INV-004/005/010 never audited |
| RC-02 | Single rule-mutation boundary | — | done, behavior-tested (old note said DI-only) |
| RC-03 | Bloom non-authoritative under cold/warm/reset | — | tests exist; run evidence needed |
| RC-04 | Source datasets atomic, last-known-good | T-302 | transactional activation done; fallback paths not |
| RC-05 | Partial/truncated source data rejected | — | done (parser limits, tests) |
| RC-06 | Screening failure explicit and tested; exactly one response | T-206, T-208 | tested for the current design |
| RC-07 | All six tiers tested | T-903 | verify |
| RC-08 | Gray-zone review works end to end | — | tests exist (`GrayZoneReviewabilityTest`) |
| RC-09 | Keystore invalidation and DB reset instrumented-tested | T-208 | `SecurityUtilsInstrumentedTest`; run evidence needed |
| RC-10 | Required CI cannot silently fail | T-104, T-105 | unit tests no longer advisory; stale comment remains |
| RC-11 | Dependency and secret scans green or excepted | T-904 | workflows exist; required-check status unknown |
| RC-12 | R8 release build validated | T-107, T-405 | open |
| RC-13 | SBOM, checksum, provenance, fail-closed signing | T-108 | signing fails closed (verified); SBOM and checksum open |
| RC-14 | Manifest, exported-component, privacy reviews | T-401, T-110 | open |
| RC-15 | Manifest permissions individually justified (old 6.5) | T-401, T-402 | open; five unused permissions |
| RC-16 | Pre-release screening assurance (old 4.0.7), six criteria: one response always; timing under a documented budget below the platform ceiling; response independent of persistence/notification/haptic; source and index failures keep last-known-good; no log/notification/diagnostic leaks call metadata; JVM, instrumented and real-device evidence in the ledger | T-110, T-203..T-211, T-406 | open; budget and device evidence missing |
| RC-17 | Release identity, EULA, privacy policy final | T-403, T-404 | open |

### 12.3 Old items to triage under T-001 (owner marks keep or retire)

4.0.4 disabled-source sync semantics · 4.0.5 EULA/onboarding persistence reliability · 4.0.6 `SecurityRuleRepository` scope review (= D6) ·
4.1–4.7 orphans, onboarding, contacts boundary, UI quality, legacy resources, cold-start UX, package identity ·
4.8.1–4.8.4 performance (pattern hot path, DataSyncEngine not truly streaming, chunked-but-not-batched insert, XLSX shared-string byte budget) ·
4.9.D–G tests (snapshot failure with Bloom contamination, disabled-source sync, bounded-batch streaming, EULA persistence failure) ·
5.1–5.6 mandatory CI hardening · 6.1–6.5 release hardening.
Non-goals carried forward: no Apache POI; no TLS pinning as a substitute for artifact authenticity; Bloom never authoritative; notification/rate-limit code never decides disposition; UI/edge never a persistence path.

## 13. Second-pass additions and recommended route to v1.0

### 13.1 Disposition of the old plan items (answers "which do we keep")

| Old item | Disposition | Plan task |
|---|---|---|
| 4.0.1, 4.0.3, 4.0.4, 4.1 (screens), 4.3, 4.4, 4.5, 4.8.1, 4.8.4, 4.9.A–G, 5.1, 5.2, 5.4, 5.6, 6.2 | **Retire as done**; keep the ledger evidence | T-905 appends the closure entry |
| 4.8.2, 4.8.3 (streaming activation) | **Reopened 2026-11-23**: wrappers exist but production does not call them | T-306 |
| 4.0.2 | Keep one residue: real-device "Sync Now" check on the MANUAL row | T-406 |
| 4.0.5 EULA coherent record | **Keep.** Recommend one serialized record under one key (old plan option a) | T-403, D2 |
| 4.0.6 SecurityRuleRepository scope | **Keep as decision**; recommend retain | D6 |
| 4.0.7 pre-release assurance gate | **Keep as RC-16** | T-203..T-211, T-406 |
| 4.1 orphan classes `BenchmarkResult`, `PermissionStatus`, `ThreatSource` | Keep; **do not delete** until owner classifies (UNKNOWN means keep) | T-906 |
| 4.2 | Retire as duplicate of 4.0.5 | — |
| 4.6 cold-start/splash | Keep; verify on device | T-406 |
| 4.7 applicationId | Keep as D12 | T-404 |
| 5.3.1 mutation-site scan | Keep; merge with Manus 2.3 into one drift pass | T-106 |
| 5.5 action pins | Keep (one workflow left) | T-105 |
| 6.1 R8 | Keep | T-107, T-405 |
| 6.3 SBOM/checksum | Keep | T-108 |
| 6.4 release validation | Keep | RC-12..RC-15 |
| 6.5 permissions | Keep | T-401, T-402 |
| Non-goals | **Keep**, amended: the "do not remove blocking init" rule is replaced by INV-016 only once the owner signs it | T-005 |

### 13.2 New tasks from the second pass

| ID | Task | Files | Acceptance | Gate |
|---|---|---|---|---|
| T-111 | **Interim startup safety (do first).** Remove the `withTimeoutOrNull(2000)` wrapper from `MainApplication.onCreate()` and restore the pre-10-28 blocking behavior; keep the class-doc text that records the 5,500 ms arithmetic and rewrite it to say the timeout was removed and why. Do not touch the exception path (T-204 owns it). Do not use `git revert`: it would also drop the useful documentation. Also decide with the owner whether to restore `AppLogCapture.install()` removed by the same commit (N-27) and move `DATABASE_INIT_END` back to success-only so the marker means what its name says | `MainApplication.kt` | Behavior matches `fda4c83` on the normal and slow paths; drift Rule 5 passes; ledger entry cites the 2026-08-22/09-26 rule | H |
| T-208b | Add the missing test: cancel `serviceScope` mid-persist and prove the audit write still completes (ledger 2026-09-26 gap) | one new test, totals protocol | Test fails without the `NonCancellable` shield | G (totals) |
| T-305 | **FCC viability.** Measure the real response size, then choose: fix (narrow columns/limit, signed mirror) or defer FCC out of v1.0 and ship it disabled and hidden | `ReliableSourceManager.kt`, tests | A decision in the ledger and a green sync or an explicit "not in v1.0" | H (D17) |
| T-409 | Store-listing and in-app wording match what v1.0 does (N-26) | README, listing text, strings | Owner-reviewed text | H |
| T-410 | Owner defines WP-7..WP-11 and the "community blocklist" question, or retires them | ledger entry | Each is defined or retired | H |
| T-411 | Ledger hygiene: append a correction entry for the unsigned 2026-09-28 note and the bare `55`; no edits to old entries (the gate forbids them) | `PROJECT_LEDGER.md` append | Gate passes | — |
| T-412 | Decide the Manus guardrail spec: implement a minimal scope check (changed files must be within the task's list, protected paths listed in one file) or retire the spec and state that scope is review-enforced | new script or ledger entry | One of the two recorded | G |
| T-413 | Record the debug-log exception (N-23) in the contract: scope, owner, expiry | contract R2 note | Entry signed by owner | H |

New owner decisions: **D16** show screening failures to the user (clause §7.1, recommend yes: Recent Calls row "Could not screen this call"); **D17** ship or defer FCC for v1.0 (recommend defer unless T-305 shows it can be made reliable and signed).

### 13.3 Recommended route (critical path)

1. **Stabilise the record (days).** T-001, T-002, T-004, T-005, T-411. No code. The repo has no single authority until this is done.
2. **Fix what is unsafe today.** T-111 (startup), T-103 (unknown source deletable), T-110 (log redaction wording per N-23), T-101, T-102.
3. **Make CI honest.** T-105, T-405 (R8 on PRs), T-106, T-003, T-412. After this, a PR can prove a release build works.
4. **Real device, early.** T-202 and T-406 on one physical phone. This number decides D15 and the shape of T-204. Do not design the coordinator before it.
5. **Startup redesign.** T-204..T-211, T-208b, with the owner-signed INV-016 and INV-017.
6. **Trust and sources.** T-301..T-305. Cheapest v1.0 outcome: FTC signed mirror + Manual + Contacts; FCC deferred.
7. **Release readiness.** T-401..T-404, T-403 legal text, T-108, T-107, T-409, then run RC-01..RC-17 and record evidence.
8. **Then** v1.1 detection quality (roadmap Part 2), under its own contract addendum.

What to leave out of v1.0: FCC (unless fixed), the advanced drawer migration (D1) beyond removing Multi-Port branding, orphan-class deletion, T-104 refactor, any new detection or screening actions.

## 14. Sign-off roster (entities that have worked on Pulse, from the ledger)

Owner (device testing, approvals) · Manus AI · Claude (Sonnet, chat sessions) · "SignalGate Analyst 2" · ChatGPT (named in the 2026-09-28 note and likely behind the 10-25 governance commits; owner to confirm) · any other tool that committed under `avignonbo-jpg`. Each signs by appending one ledger entry using the §11 template; the Sign-off Index in §11 points to it.

## 15. Additions after reviewing the TRUTH/V2/Programme package (2026-11-23)

New tasks (findings N-28..N-35):

| ID | Task | Gate |
|---|---|---|
| T-306 | Route production sync through the batched activation API so a large federal file is never fully materialized, or delete the unreachable API; keep the mid-candidate failure test either way. Decide with T-305/T-301 (if FCC is deferred, the pressure drops) | H |
| T-414 | Verify 16 KB page-size support (run `check-16kb/check-16kb-alignment.sh` in Termux, or have Manus run it): inspect `sqlcipher-android 4.5.5` native libraries per ABI (ELF LOAD alignment 0x4000 or higher) and the packaged APK (`zipalign -c -P 16`). Treat as launch-blocking until proven. Do this first; it is an afternoon | — |
| T-415 | Automate `versionCode`/`versionName` from CI counter and tag; fail release if they disagree | G |
| T-416 | Render `SECURITY_FAILURE` in Recent Calls in plain language, with a 7-day count in Settings (decision D16) | H |
| T-417 | Give `permission_settings` its own ViewModel; remove the duplicate `syncAllSources()` from one ViewModel (V2 DEV-01, DEV-02); remove unused notification channels or document them | H |

Programme S-ids map to this plan: S0 = Phase R (T-001..T-005); S1.1/S1.2 = T-203..T-206; S1.3 = T-208/T-208b; S1.4 = T-416; S1.5 = T-110 (D18); S1.6 = T-306; S1.7 = T-305/T-305a; S2.1 = T-415; S2.2 = T-405/T-107; S2.3 = T-414; S2.4 = T-108; S2.6 = T-105; S4.1 = D7; S4.2 = D8; S4.3 = T-417; S6.* = T-409 and RC-17.

## 16. Merge with the Development Programme (2026-11-24)

The other package's Programme (47 tasks, phases S0..S6) and this plan are now mapped instead of competing. Rule: **this plan's T-ids are the executable list; the Programme is the narrative and estimate layer.** Do not mint a third id scheme.

| Programme | This plan |
|---|---|
| S0.1 reconcile inherited items | T-001 triage, T-905 |
| S0.2 adopt the contract | T-005 (adopt `Architecture-Contract.md (v2.1)`, which merges V2) |
| S0.4 citation rule | Contract §0.4 and §0.6 |
| S0.5 archive superseded plans | T-001 (`docs/archive/`, each file pointing at what replaced it) |
| S0.6 contract traceability | Contract §0.7 and §12 change log |
| S0.7 whole-branch ledger gate | T-418 (read-only enumeration) then T-003 |
| S1.* | as listed in section 15 |
| S3 (ktlint, detekt, coverage, mutation, fuzz) | **Deferred past v1.0** except what is free; not on the critical path |
| S4.6-S4.8 (second locale, RTL, export UI) | **Deferred past v1.0** |
| S6.5 telemetry | Product decision; off by default or not at all (privacy policy first) |

New tasks: **T-418** Enumerate every revision of `PROJECT_LEDGER.md` through the ledger gate and attach the list; record the 2026-10-25 rollover as an accepted reset or repair it (decision D3-LEDGER). **D-RT**: owner confirms the ring-through policy before the contract is adopted (contract §8.3).

## 17. Sign-off status (owner statement, recorded 2026-11)

The owner stated: "I approve the ring-through and sign off on the whole thing." Scope as recorded in the ledger entry (`signoff-01/apply-signoff-01.sh`): D-RT confirmed; Contract v2.1 adoption approved (effective when T-005 merges, including section 2.6 and INV-016/INV-017 as principles); this plan rev B1 approved with section 13.1 accepted; the Manus instruction file approved for ready tasks only. **Still open and not decided by the sign-off:** D1, D2, D4 to D13, D15 to D19, D3-LEDGER, and the deadline numbers. Early tasks that these gate: T-004 (D3-LEDGER wording), T-302/T-301 (D17), T-110/T-413 (D18).

## 18. Decisions recorded after the sign-off (owner answers 1a, 2a, 3a)

| Decision | Outcome | Effect on the plan |
|---|---|---|
| D3-LEDGER | Accept the 2026-10-25 ledger cut as a reset; old ledger archived | T-001 archives; T-418 stays as evidence only; no ledger reconstruction |
| D17 | Defer FCC from v1.0; remove the unauthenticated FTC fallback | T-301 done; **T-302a** removes the FTC fallback; **T-302b** defers FCC (design note first, then a named constant, no migration without the owner); T-305a and T-306 become v1.1 inputs |
| D18 | Record the debug-only caller-number log as exception EX-06; do not redact | T-110 retired; T-413 folded into Contract v2.1 before adoption (INV-007, DEV-05, EX-06, section 8.3, change log) |

Contract v2.1 was amended before adoption to record these three; the amendment is listed in its change log and in the ledger entry `Owner decisions D3-LEDGER, D17, D18`.

## 19. applicationId decision and how Phase R lands (2026-11)

**D12 decided: deferred.** Nothing has been uploaded to Google Play. The final id is a pre-Play item, tracked in `PRE-PLAY-CHECKLIST.md` (eight items; item 1 is the rename). A guard at the end of `android/app/build.gradle` makes a Play bundle (`bundle...Release`) fail while any checklist box is unticked; release APKs (what CI builds) only print a reminder. The rename is **applicationId only**: the Kotlin package and `namespace` (`com.signalgate.pulse`) do not change. Files that spell the id out and must change together: `android/app/build.gradle` (two lines), `scripts/check-architecture-drift.sh` Rule 0 (three lines), `scripts/verify-launch-and-capture.sh`, `.github/workflows/crash-diagnostic.yml`, `scripts/capture-device-behavior.sh`, plus docs.

**Phase R through Termux.** The owner has repo access only through Termux, so T-001, T-002, T-004 and T-005 are applied by `install-phase-r.sh` (local branch, four commits, repo gates run, nothing pushed) and checked by `verify-phase-r.sh`. T-003's script is written (`scripts/check-governance-refs.sh`) but **not wired into CI**; wiring needs the owner's approval of the workflow edit. Manus does not need to do T-001, T-002, T-004 or T-005 if the installer is used.

## 20. Re-baseline on the working tree (rev B2; supersedes the baseline assumptions above)

**New starting point.** The owner's working tree is `27dc736` plus the programme work from snapshot `1b38a22` (uncommitted when this was written), plus the D18 exception and the pre-Play tripwire. The Phase R installer (`install-phase-r.sh`) commits all of it on one local branch in four stages and runs the repo gates after each.

**Decision changes since section 18**
- **D18 is final: keep the debug exception (EX-06).** The owner needs the caller number in debug logs for live-device testing and will remove it before release. The snapshot's S1.5 had removed the number and added drift Rule 9; the installer restores one `BuildConfig.DEBUG`-guarded line marked `// EX-06`, narrows Rule 9 to allow exactly that one line, and the pre-Play tripwire refuses a Play bundle while the marker exists (`PRE-PLAY-CHECKLIST.md` item 2). T-110 and T-413 are done by this.
- **D12 deferred** (section 19), unchanged.
- **D16 implemented** by the snapshot (S1.4); the owner confirms the wording.
- **Contract naming.** `Architecture-Contract-R2.md` is retired. The merged contract is **version 2.1** of the in-repo `Architecture-Contract.md` (v2.0 adopted 2026-11-24, plus this plan's additions), keeping its `CONTRACT-v2` citation grammar because `CODEOWNERS` and the PR template use it. Every commit message and ledger entry carries a `CONTRACT-v2 §… / SEC-L… / INV-…` citation.

**Tasks already done by the snapshot** (evidence: its 2026-11-24 ledger entries): T-105 pins (the gate that keeps them is not built), T-407 CODEOWNERS, T-415 version identity (`scripts/version-identity.sh`), T-416 failure visibility, T-417 permission ViewModel (DEV-02, the duplicate `syncAllSources`, is not claimed closed), part of T-306 (batched path; the list is still buffered), the S0 governance files, ledger continuity gate, PR template.

**Still open and unchanged by the snapshot:** the startup rule and the 27dc736 timeout (T-111, T-204 onward), FTC fallback removal and FCC deferral (T-302a/T-302b), unused permissions (T-401/T-402), EULA and privacy policy (T-403), 16 KB check (T-414), R8 on pull requests (T-405), real-device evidence (T-406, T-202), the deadline numbers (D15), and the gates G-5 to G-10 in the contract.

**Installer stages, as built.** `install-phase-r.sh` makes these commits on one local branch, running the drift and ledger gates after each stage: (1) the snapshot work as one commit; (2) the D18 exception (`CallScreeningEngine.kt`, drift Rule 9); (3) the T-001 archive, the ledger entries, a one-line edit of `check-ledger-continuity.sh` so it honours `Accepted-reset: <commit>` ledger lines (without it that gate fails permanently on `efb5c64`; it accepts only commits named in the ledger), Contract v2.1 and the other documents, and the T-003 and 16 KB scripts; (4) the pre-Play tripwire. If the continuity gate names a removal commit other than `efb5c64`, the installer stops and says so; accept further resets only deliberately.

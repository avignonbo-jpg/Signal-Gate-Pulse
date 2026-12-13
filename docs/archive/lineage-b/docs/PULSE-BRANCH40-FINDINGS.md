# SignalGate Pulse — Branch 40 Findings Report

Date: 2026-10-31
Reviewer: Claude (chat session)
Subject: `Signal-Gate-Pulse-consumer-v1__40_.zip` compared with
`SignalGatePulseAudit_20261025_SOURCE_OF_TRUTH`, `COMPREHENSIVE_AUDIT_REPORT.md`,
and `SignalGate-Pulse-Manus-Instructions-Rev6.json`.

## 0. Method and limits

I read all four attachments in full and inspected the branch-40 tree directly
(manifest, Gradle, ProGuard, backup/network XML, CI workflows, the three CI scripts,
and the startup, screening, source-sync, deletion, onboarding and DI code).

Could not do, and therefore not claimed:
- The zip has no `.git`. (Update 2026-10-31: the SHA was read from the zip comment, `27dc7364…`, and confirmed as the `origin/consumer-v1` head by the owner's fetch. History was then exported from git; see §6.)
- No Gradle build, unit test or CI run happened. Network is disabled here.
- `SignalGate-Pulse-Consolidated-Build-Plan-Rev6.md` was not supplied at first. It was later recovered from branch `docs/authoritative-source-of-truth-rev6` (see §6).
- Nothing here is device-verified. Startup-timing conclusions come from reading code.

Severity: HIGH = affects safety, release, or whether the governance can be trusted.
MED = real defect or gap, not blocking alone. LOW = hygiene.

---

## 1. Contradictions between the documents and the branch

| ID | Sev | What conflicts | Evidence | Verdict |
|---|---|---|---|---|
| X-01 | HIGH | Five documents each claim final authority | Contract: "single authoritative architecture reference". Ledger: "single authoritative log" and names the audit snapshot as authoritative. README: audit snapshot is "current governing". Manus JSON: missing Rev6 `.md` wins. Contract "Source basis" cites the audit snapshot, while the snapshot's INV table quotes the contract. | Circular. No precedence rule exists. |
| X-02 | HIGH | Audit snapshot says it is "a new file outside the repository; no repository files were modified" | A byte-identical copy (`cmp` clean) sits at repo root as `SignalGatePulseAudit_20261025_SOURCE_OF_TRUTH (1).md`. README, `Source-Of-Truth.md`, the ledger and the contract were all edited to point at it. | Header is false. Also the filename (spaces, "(1)") is now hard-coded in four governance docs. |
| X-03 | HIGH | Contract version labels | Audit snapshot: "v4 — Final Target Architecture". Manus JSON: "v4, adopted". Manifest comment: "Architecture Contract v5". Audit report: "v2 (Reconciled)". Instrumented workflow and Bloom test: `Architecture-Contract-v3-DRAFT.md` (file does not exist). Branch-40 contract: no version label. | No reader can tell which contract is meant. |
| X-04 | HIGH | The contract the audit snapshot quoted is not the contract in branch 40 | Snapshot quotes contract lines 1, 3, 134–143 and 188–189 (v4 label, supersession note, INV text such as "INV-004 … unchanged from v3; not re-audited", "only Architecture Contract lineage"). Branch-40 contract has none of that text; its INV-001..010 are shorter, generic statements. | Contract was rewritten after the snapshot (or the snapshot quoted a different file). The snapshot's INV table is not evidence about this contract. |
| X-05 | HIGH | Section references that point at nothing | Ledger open items cite Contract §9.3, §9.4, §9.6, §10.2, §10.3. Audit report cites §9.5 (HEURISTIC_FLAG). `MainApplication.kt`, `AppModule.kt`, `build.gradle` and the 10-28 ledger entry cite "Contract §2 — BINDING startup ordering". Manus D6 cites §3.4. Branch-40 contract: §2 = target architecture, §9 = "Final status", §10 = two resolved bullets, no §3.4, no startup text, no retention text, no 3,500 ms text. | Requirements that code comments call BINDING are no longer in the contract. |
| X-06 | HIGH | History the documents cite does not exist in branch 40 | Snapshot and Manus cite ledger lines 50, 1083, 1188–1194, 1363–1371, 1459, 1461–1472 and entries dated 2026-06 to 2026-09. Branch-40 ledger is 81 lines, newest three entries 10-25 to 10-28, no older entries. Same pattern: `SECURITY-DEVOPS-BUILD-PLAN.md` (snapshot cites lines 251–253 and 573; now 22 lines, Phase 0 only), `README.md` (snapshot cites :53-54, :71; now 17 lines), `Source-Of-Truth.md` (21 lines; still says 83/17/8/108 files, real figures are 87/36/10/133). | Either the zip is condensed or the "governance" commits rewrote the docs. Phases 1–9 of the security plan and the old ledger are not in this tree. Needs `git log` to settle. |
| X-07 | HIGH | Ledger structure vs its own CI gate | `scripts/check-ledger-updated.sh` requires the ledger preamble (everything before the first `YYYY-MM-DD — ` line) and every older entry to be preserved byte for byte. The branch-40 ledger puts a mutable "Open Items" checklist and "Current State" in the preamble, and the 10-25 entry edited the preamble. | Any future tick of a checkbox fails CI. The 10-25 change could not have passed this gate as written. |
| X-08 | MED | Task numbering collides | Ledger 10-28 entry: "Task 2.1 (real-device Telecom cold-start measurement)" and "§4.0.7". Manus: 2.1 = fail-closed deletion; real-device validation is D4. | Two different "Task 2.1". |
| X-09 | HIGH | Three different startup fixes | Audit report: `CompletableDeferred`, service awaits. Ledger 10-28 (code in branch): `withTimeoutOrNull(2000)` around `runBlocking`. Manus Part 6: coordinator state machine, remove `runBlocking`, one shared 3,500 ms deadline. | Not compatible. The code already has the second one. |
| X-10 | MED | `BlocklistRepository` | Contract: "compatibility facade only". Ledger: migrate callers (open). Audit report: "no longer the first binding". `MainApplication` doc and FATAL log text: still the first binding. Manus 0.1: delete it, but `KoinModuleTest.kt:137` and `GrayZoneReviewabilityTest.kt:79` still use it and are not in 0.1 `allowed_files`; 0.1 requires `KoinModuleTest` to pass. | 0.1 cannot be completed as written. |
| X-11 | MED | Baseline commit | Snapshot: `fda4c83…`. Manus: `d270379…`. `MANUS-HANDOFF.md`: head `9631f68`. Branch 40: unknown. | Four baselines, none provable here. |
| X-12 | HIGH | Manus JSON contradicts itself | 6.2 acceptance needs the seed in one Room transaction, but `DatabaseInitializer.kt` and `SecureDatabase.kt` are not in 6.2 `allowed_files`. 7.1 requires changing the 138 count in `wp-2-build-gates.yml`, but that file is not in `allowed_files`, and `check-test-integrity.sh` hard-codes the literal `"tests": 138`, so that script must change too. 6.3–6.5 say "confirm exact list during 6.1" while the global rule says touching an unlisted file is a stop event. 3.1 requires a release CI build before merge, but `build-release` runs only on push to `consumer-v1` (BP-08). | Tasks block themselves. |
| X-13 | MED | Is `StartupTimingTest` a real gate? | Ledger 10-26 closes it because the workflow runs the whole suite. Audit report: never executed. The test asserts `AppReadiness.isReady` after `Application.onCreate()`, and `isReady` is set true unconditionally (see N-01), so it cannot fail for the failures it is meant to catch. | "Closed" is a paperwork closure with no run evidence. |
| X-14 | LOW | Stale ledger open item | "Delete 3 orphaned XML layouts + 26 view IDs": `res/layout` does not exist in branch 40. | Already done; ledger still open. |
| X-15 | LOW | Stale workflow comment | `pulse-instrumented-tests.yml` says the JVM unit-test step in `pulse-ci.yml` "still has continue-on-error". It does not. | Comment is wrong. |
| X-16 | MED | Manus D8 retention policy | Cites `Architecture-Contract.md:163` and `PROJECT_LEDGER.md:50` as recording the 14-day/250 requirement. Branch-40 contract has no retention text; ledger says "no such policy was found". | The requirement may not exist anywhere. D8 should be framed as "define or drop". |

---

## 2. Found in branch 40, not in the audit snapshot

| ID | Sev | Finding | Evidence |
|---|---|---|---|
| N-01 | HIGH | The 10-28 DB-init deadline probably does not bound the slow part, and readiness is set even on failure | `initializeDatabase()` first calls `koin.get<SourceDao>()`, which builds `SignalGateDatabase` through `SecureDatabase.getDatabase()` and the Keystore passphrase call (audit report measured 1.1–2.8 s on one device) before any suspension point, on the main thread. `withTimeoutOrNull` only fires at suspension points. After a timeout or caught exception, `AppReadiness.isReady.value = true` still runs. Seeding is three-plus separate writes (`DatabaseInitializer`), not one transaction, so a cancel mid-seed can leave a source row without its setting. 2,000 + 3,500 = 5,500 ms exceeds Telecom's 5,000 ms (the code comment admits it). Reasoned from code; confirm with the `SQLCIPHER_INIT_BEGIN` → `SQLCIPHER_FACTORY_READY` markers on a device. |
| N-02 | HIGH | Governance requirements were lost | See X-06. Anything that lived only in the old ledger, security plan phases 1–9, README or `Source-Of-Truth.md` is unrecoverable from this zip. |
| N-03 | HIGH | The FTC *fallback* URL is unauthenticated | `ReliableSourceManager.kt:355-358`: only `url == FTC_API_BASE` goes through the signed-mirror verifier; the FTC fallback goes through `fetchCsvSnapshot()` with no signature check. It reads the column `Caller ID Number`, which is the FCC header, and the code comment (DIR-003) says the URL may be dead. Manus 7.3 and the snapshot treat FCC as the only gap. Also: one hard-coded public key (`SourceAuthenticityTrustAnchor`), no rotation or revocation path, and the mirror repo `signalgate-dnc-mirror` (signing key in its Actions secret) appears in no audit, ledger or threat model. |
| N-04 | HIGH | Sensitive permissions are declared and requested but I found no code that uses them | `ANSWER_PHONE_CALLS`, `READ_CALL_LOG`, `WRITE_CALL_LOG`, `READ_PHONE_NUMBERS`, `READ_PHONE_STATE` appear only in the manifest, `OnboardingViewModel`, `OnboardingWizardScreen` (and the inert `PhoneStateReceiver`). No `CallLog.Calls`, `TelecomManager` or `endCall` use exists. Audit report flagged only two of the five; Manus D5 asks for an audit but lists none. Play treats call-log permissions as restricted; check current policy before submitting. |
| N-05 | HIGH | Release blockers outside every plan | EULA text is an explicit placeholder ("must not ship as-is"), `EULA_CURRENT_VERSION = "placeholder-v0"`. No privacy-policy reference found in source. Manus D2 covers only how acceptance is stored. |
| N-06 | MED | Release identity | Flavor `applicationId` is `com.signalgate.multipoint.pulse`, and drift Rule 0 enforces it. A published applicationId cannot change. No document records this as a decision. |
| N-07 | LOW (decision) | **Corrected 2026-11-23.** Unknown persisted source types are deletable, but the code documents this as deliberate: `DataSourceRepository.kt` KDoc says types other than MANUAL/FTC/FCC (CSV, XLSX, URL, future types) identify user-created sources that may be disabled or deleted. Only three types exist today and no user-created-source UI ships in v1.0, so default-deny would be safe and stricter, but it is a design choice, not a defect. I previously called this a gap and said Manus 2.1 was right; that overstated it. Left as an owner decision (Plan T-103). Detail: | `DataSourceRepository.deleteSource()` lines ~146–159 treat `fromPersisted(type)` of null as not protected. `SourceRowControls.kt:59` shows Remove for any type not in the protected set, so unknown types get a Remove button. |
| N-08 | MED | Raw phone number in a log line | `CallScreeningEngine.kt:76` logs original and normalized number via `Timber.d`. INV-007 says never. Release filters it out, but debug builds and CI crash-diagnostic artifacts keep it. The snapshot lists INV-007 as enforced. |
| N-09 | MED | Test-count literal lives in three places | `wp-2-build-gates.yml`, `check-test-integrity.sh` (required string), and the Manus plan. Any test addition (Part 6, 7.1) must change all of them in one PR or CI fails. |
| N-10 | MED | R8 is only exercised after merge | `build-release` is gated to push on `consumer-v1` (BP-08, still open). A ProGuard change cannot be validated on its PR. |
| N-11 | LOW | CI toolchain inconsistency | `wp-2` uses JDK 21 and `ubuntu-24.04`; `pulse-ci` uses JDK 17 and `ubuntu-latest`; instrumented uses Zulu, others Temurin. Emulator is API 33 only (min 29, target 35). No real-device coverage. |
| N-12 | LOW | Claimed controls that are absent | `build.gradle` says "PULSE-LOCKED … see CODEOWNERS": no CODEOWNERS file exists (`.github/` has only `workflows/`). `debug.keystore` is committed. `fileTree(libs/*.jar)` is declared but `android/app/libs` does not exist. `enableJetifier=true`. |
| N-13 | LOW | ProGuard rules `-keep class * extends androidx.room.Entity` and `… Dao` | `Entity` and `Dao` are annotations, so these match nothing. Probably harmless (Room's generated code is kept by the `RoomDatabase` rule), but the rules do not do what the comments say. |
| N-14 | MED | `BLOCK` means "silence", not "reject" | `responsePolicy`: BLOCK = `disallowCall=false, silenceCall=true, skipCallLog=true, skipNotification=true`. Intentional per the code, but no document states it and the UI/docs say "blocked". Needs an owner decision on wording and on `skipCallLog` (see D11). |
| N-15 | LOW | FCC dataset is consumer *complaints*, used as BLOCK at confidence 70 | Spoofed legitimate numbers appear in complaint data. Product risk, not a code defect. |
| N-16 | OK | Backup is configured safely | `allowBackup=true` but both `backup_rules.xml` and `data_extraction_rules.xml` exclude the database domain and `signalgate_secure_prefs.xml` (name matches `SecurityUtils`). The snapshot never mentions these files. |

---

## 3. Inaccurate claims, by document

### Audit snapshot (`SOURCE_OF_TRUTH`)
- "Outside the repository / no repo files modified": false (X-02).
- INV table quotes a contract that is not the branch-40 contract (X-04).
- MainApplication line refs are stale: class is at line 91 (snapshot: 56), `AppReadiness` at 238 (snapshot: 165). SHA `fda4c83` cannot be matched to branch 40.
- "Startup init failure outcome is UNKNOWN": answerable from code (caught exception logs FATAL and continues; timeout logs SECURITY and continues; readiness set true either way).
- Workflows tagged `[VERIFIED-CI]` although its own limitations say no CI result was inspected; the workflow section lists line numbers only and does not record steps despite saying it does.
- `androidx.compose.ui:ui` "resolved 1.5.1" is implausible with BOM 2024.09.00 (which maps `ui` to the 1.7 line). Treat as suspect and re-run `dependencies`.
- Template bug: `{len(workers)}` printed literally; "Workers" section is boilerplate; "Settings" section dumps `SettingKeys.kt`, not app settings; test table "Class" column contains junk ("doc, doc", "of", "relies", "no"); promised table of contents missing.
- All 16 BP items marked UNKNOWN, yet Manus JSON marks BP-05, 09, 13, 16 resolved with no evidence in the snapshot.
- Omits: backup/network XML, ProGuard contents, signing/buildTypes, the three CI scripts and the 138 gate, SDK/JDK versions, the EULA placeholder, the mirror repo.

### `COMPREHENSIVE_AUDIT_REPORT.md`
- "Duplicate `SyncBootReceiver` in manifest": false, one declaration.
- "No `minifyEnabled`": false, release has `minifyEnabled true` and `shrinkResources true`.
- "Catch blocks silently fall back with no log": false for the screening service, which logs `Timber.e` in both catches.
- Counts: "87 Kotlin files" is main-only (total 133); "36 test files" is JVM-only (plus 10 instrumented); Kotlin "1.8+" is actually 1.9.24.
- Issue totals do not add up: header says 36; section headings sum to 50.
- "HEURISTIC_FLAG known incomplete (Contract §9.5)": that section does not exist; code, DigestScreen and tests treat it as implemented.
- "PASS — approved for production": contradicted by N-01, N-03, N-04, N-05, N-07.
- Cites ledger entries (2026-08-14, 08-15) absent from the branch-40 ledger.

### Manus Rev6 JSON
- Authoritative source is a file nobody holds.
- Baseline `d270379…` differs from the snapshot's (X-11).
- `governing_contract: v4 (adopted)`: no such label in branch 40.
- 0.1, 6.2, 7.1 self-contradictions (X-10, X-12).
- 7.3 omits the FTC fallback (N-03).
- BP-13 "resolved_no_action; superseded by Part 6": startup blocking is the subject of Part 6 and is not resolved.
- D8 citations do not exist (X-16).

### Repo docs and comments
- Ledger: open item X-14; "Task 2.1" collision X-08; 10-26 closure of Phase 0.8 X-13.
- Contract: no startup, deadline, retention or trust-model text, yet code calls those "Contract §2 BINDING".
- `MainApplication` class doc and FATAL log: still describe `BlocklistRepository` as the first binding.
- `pulse-instrumented-tests.yml` header: X-15 and the nonexistent v3 draft.

---

## 4. Verified accurate (safe to rely on)

- Manifest is identical to the snapshot (only a trailing blank line differs).
- 133 Kotlin files (87 main, 36 JVM test, 10 instrumented); 138 JVM and 46 instrumented `@Test` annotations; 47 dependency lines; Room `version = 4`, schemas 1–4 present.
- Telecom response is emitted before persistence and UX; persistence is `NonCancellable` with a 2 s bound; SECURITY_FAILURE rings through by explicit policy and is audited separately.
- Manus 1.1 (logcat route and Settings trigger are not build-gated; the screen only returns early under `!BuildConfig.DEBUG`), 2.1, 2.2 (both fragment/ui nav deps present), 2.3 (no DAO field-accessor pass in the drift script), 3.1 (no blanket keep; no entry-point rules), 7.2 (floating `@v4`/`@v3` at `dependency-scan.yml` lines 20, 35, 41).
- `PrecedenceEngine` is only constructed (`AppModule.kt:179`), never on the decision path (Manus D9).
- BP-16 resolved (`.gitignore` has `/android/app/build/` and `/android/build/`).
- `skipContactImport()` and `ContactsRepository` boundary exist as the JSON describes.

## 5. Needs you, because I cannot determine it from a zip

1. Run `git rev-parse HEAD` and `git log --stat -- PROJECT_LEDGER.md SECURITY-DEVOPS-BUILD-PLAN.md README.md Architecture-Contract.md` on the real repo. Find the commit before the 10-25 governance rollover; those versions are the recoverable history.
2. Confirm whether Rev6 `.md` exists anywhere (Manus workspace?).
3. Confirm whether a privacy policy and reviewed EULA exist outside the repo.
4. Confirm whether the Play listing identity has ever been uploaded under `com.signalgate.multipoint.pulse`.

---

## 6. Update: resolved by git history (2026-10-31)

The owner fetched the repo and exported the pre-rollover files from commit `fda4c83`. This changes several findings.

| Finding | What the history shows |
|---|---|
| Baseline | Branch 40 is `27dc736` (2026-10-28), the `origin/consumer-v1` head. The audit snapshot examined `fda4c83`; six commits by `avignonbo-jpg` came after it |
| X-06 / N-02 history "missing" | Not lost. `efb5c64` cut the ledger from 1,473 lines (145 dated entries) to 98 and README 239 → 17; `c9b5b86` rewrote the contract (189 → 356) and cut the ledger again; `20748ce` cut `SECURITY-DEVOPS-BUILD-PLAN.md` 582 → 22. All recoverable with `git show fda4c83:<file>` |
| Governance entries dated 10-26 | Commits `c9b5b86` and `20748ce` are dated 2026-10-25 in git; the ledger entries describing them say 2026-10-26. Minor, but the ledger dates are not the commit dates |
| X-03 / X-04 contract "v4" | Real. The 189-line v4 contract exists at `fda4c83` and is what the snapshot and Manus quoted. Branch 40 holds a different, unlabeled rewrite. The R1 contract now restores v4 as its basis |
| X-05 "Contract §9.x" citations | Explained: §9.1–9.6 was the v3 numbering of the known-violations list; v4 renumbered it §10.x. The ledger kept the old numbers. "Startup ordering §2" was never in v4; it came from code comments |
| X-01 Rev6 "Consolidated Build Plan" | The Rev6 file (2,040 lines) is the 2026-10-25 audit snapshot renamed; one header line differs ("generated outside the repository and now repository-tracked"). It has no task list, so the Manus JSON's "authoritative source" is a descriptive audit, not a plan. Branch `docs/authoritative-source-of-truth-rev6` (commit `8128754`) forked from `fda4c83` and was never merged |
| N-04 permissions "not in any plan" | Wrong as stated. The old security plan §6.5 (added 2026-08-20) already listed these permissions and required each be justified; the Next Architectural Plan has it as 8.2. It dropped out of the active plan when the file was cut. The gap itself (unused permissions still requested) stands |
| Manus Phase 5.2/5.4/5.5/1.4.4/8.2/9 | These come from the Next Architectural Plan (Phase 0–9), a third numbering scheme next to the security plan (0–7) and the roadmap (Steps 1–8) |
| `c9b5b86` corrections | Verified correct against branch 40: `PermissionSettingsScreen` is routed (`NavGraph.kt:100`); `TelemetryViewModel` no longer exists |

Still true after the update: X-02, X-07 (ledger gate vs mutable preamble), X-09..X-13, X-15, X-16, and N-01, N-03, N-05..N-15.

Not done: I did not read the rest of the 1,473-line old ledger or the other 500+ lines of the old security plan. Plan §12.3 lists what needs an owner keep-or-retire call.

---

## 7. Second pass: after reading the recovered plans, ledger and roadmap (2026-10-31)

Read in full: old security plan (582 lines), Release Roadmap, Next Architectural Plan, `MANUS-HANDOFF.md`, `CONTRACT-CLAUSE-SECURITY-FAILURE.md`. Read in part: the old 1,473-line ledger (preamble, the 13 newest entries, all 145 titles, and every entry on startup, FCC, process-kill and real-device evidence). Not read line by line: ledger entries from 2026-06 to 2026-08, old `README.md`/`Source-Of-Truth.md`, `TRUTH-CF-1/2`, the guardrail spec body.

| ID | Sev | Finding |
|---|---|---|
| N-17 | HIGH | **`27dc736` weakens a rule the project wrote down four times (revised after reading the 10-28 entry: the normal path still seeds before `onCreate` continues; the new hazard is the timeout path).** Ledger 2026-08-22 ("`initializeDatabase()` remains synchronous and completes required source seeding before AppReadiness is set or screening dependencies can be used"), 2026-09-10, 2026-09-26 ("do not simply move seeding to an unawaited background coroutine"), the old plan's non-goals, and Next Architectural Plan §1.3 all say `onCreate` must not return before required rows exist, since Telecom can cold-start the process into the screening service. The 10-28 change returns after 2 s and sets readiness anyway. `AppReadiness.isReady` is read only by the splash screen (`MainActivity.kt:28`), so nothing else stops a screening call from running against a partly seeded database. The 10-28 ledger entry says this matches the "already-tolerated" exception path, which is true for exceptions; the new part is the timeout. Likely worst case, reasoned from code and not device-tested: on a slow first launch the blocking Keystore step alone exceeds 2 s, the next suspension point then cancels the remaining seeding, and the app proceeds with missing rows. The ledger entry also left commit hash and CI run ids as unfilled placeholders and was merged anyway. Fix: Plan T-111 (remove the timeout wrapper, keep the documentation), then T-204 after device measurement |
| N-18 | HIGH | **FCC sync probably cannot succeed on a real device.** Ledger 2026-09-26: the worker fetched 50,000 numbers and the validator rejected the body at its 25 MiB limit; "measure the byte count" was left as an open item and no later entry closes it. Branch 40 still uses the full-dataset download as primary and `$limit=50000` as fallback, with `maxBytes = 25 MiB` |
| N-19 | MED | **The approved SECURITY_FAILURE clause was never merged.** Owner approved ring-through on 2026-10-05; the clause says it is "ready to merge". Its proposed INV-011/012/013 collided with the ids I had used, so mine are now INV-018..021. R1 now carries the clause |
| N-20 | MED | **Work packages WP-7 to WP-11 and the "community/GitHub blocklist question" are undefined anywhere in the repo.** Ledger entries from 10-09 to 10-13 say they "remain open". Only the owner or Manus can say what they are |
| N-21 | LOW | **Ledger hygiene.** Entries are not strictly newest-first (2026-08-17 entries sit after 2026-07-15); the 2026-09-28 item ("worked with Claude Manus ChatGPT … FYI FOLLOw UP!!!!! 55") has no signature and no format, and the bare `55` is what the Manus JSON calls a stray line; git dates for the governance commits (10-25) differ from the entry dates (10-26) |
| N-22 | MED | **The Manus CI Guardrails spec is not implemented.** The Next Architectural Plan requires per-step scope manifests and a machine-readable protected-artifact inventory enforced by CI. No workflow or script contains scope-manifest or protected-path checks (`grep` finds none). `WP-2` gates cover only test integrity, drift and ledger. So every "allowed_files / forbidden" rule in the Manus JSON is honor-system |
| N-23 | LOW | **Correction to N-08.** Ledger 2026-10-06: the owner explicitly authorized verbatim messages in the debug-only Logcat viewer for local troubleshooting. The raw number at `CallScreeningEngine.kt:76` is therefore an authorized debug exception, but it is recorded only in the ledger, not in the contract. The old plan's Phase 2.4 also says screening-path logs no longer emit raw numbers, which that line contradicts. Action: record the exception in the contract with its scope (debug builds only, never in CI artifacts or release); do not treat it as a defect to fix |
| N-24 | MED | **Test gaps the ledger itself named.** No test cancels `serviceScope` mid-persist (2026-09-26); the process-kill diagnostic (2026-09-30) was written but its result is unknown; no measured real-device baseline for Telecom cold start exists (2026-08-22); only one real-device record exists at all (2026-09-10, owner, Motorola: EULA before dashboard; StrictMode Keystore stall about 1.2 s) |
| N-25 | MED | **Document sprawl.** Four phase numberings (security plan, roadmap, next architectural plan, Manus) plus WP-n, BP-nn and D-n ids; twelve root-level governance documents; two contradictory drift-script designs (old plan 5.3.1: scan mutation method names against an allowlist; Manus 2.3: scan DAO field accessors) |
| N-26 | HIGH (product) | **v1.0 is knowingly weak at its job.** The roadmap states that real-world detection accuracy "is known to be weak" and is deliberately outside v1.0. The README, store listing and in-app wording must not promise more than "infrastructure-secure screening with FTC/Manual/Contacts rules" |

| N-27 | MED | **Commit `0a7ee9f` also removed `AppLogCapture.install()` and its import from `MainApplication.kt`** and went back to plain `Timber.plant(Timber.DebugTree())` in debug builds. The commit message and the 10-28 ledger entry mention only the database timeout. In branch 40 nothing calls `AppLogCapture.install()` (it is defined at `AppDiagnosticsTree.kt:142` and never called), so the debug Logcat viewer's live app-buffer panel (ledger 2026-10-06) is dead; the second panel (`logcat -d`, last 500 lines) still works. Likely an accidental revert when the file was edited by hand. The same commit also moved `DATABASE_INIT_END` outside the `try`, so that marker now fires on timeout and on failure, not only on success. **Confirmed on the owner's device 2026-11-01:** the viewer's "In-app buffer" panel was empty in two captures |

Closed by reading branch 40 (old plan items now done): 4.0.3, 4.0.4, 4.1 `PermissionSettingsScreen` and `TelemetryViewModel`, 4.3 contacts boundary, 4.4 `ShieldStatusGlow` (now uses `toArgb()`), 4.5 legacy layouts (`res/layout` gone), (4.8.2/4.8.3 were wrongly listed here as closed; see §8) 5.6 `verify-launch-and-capture.sh` exists, Bloom pre-invalidation (`bloomReady = false` before the write), 6.2 signing fails closed.
Still open from the old plan: 4.0.5 (EULA coherent record), 4.0.6, 4.0.7, orphan classes `BenchmarkResult`/`PermissionStatus`/`ThreatSource` (still unreferenced), 4.6 splash on a real device, 5.3.1 mutation-site scan, 6.1 R8 validation, 6.3 SBOM/checksum, 6.5 permissions.

---

## 8. Review of the TRUTH-1/2, Contract V2 and Development Programme package (2026-11-23)

Package: `README-INDEX`, `TRUTH-1` (uploaded twice, byte-identical), `TRUTH-2`, `ARCHITECTURE-CONTRACT-V2`, `SIGNALGATE-PULSE-DEVELOPMENT-PROGRAMME`. `TRUTH-3` is listed in the index but was not uploaded, so its invariants, test inventory, 14 discrepancies and 16 baseline problems are unreviewed. The package was built from a **shallow clone (depth 1)** at the same commit `27dc736`, with no build, test or device run.

**Checked against branch 40 and found correct:** file counts (87/36/10/133), 47 dependencies, 9 workflows, 10 routes, manifest, Koin counts (37), Room (v4, 3 migrations), the 16-step screening pipeline, response mapping, the stale `continue-on-error` comment, no CODEOWNERS, and these claims I had missed or got wrong:

| ID | Sev | Finding (from the package, verified by me) |
|---|---|---|
| N-28 | HIGH | **Production sync does not use the streaming/batched activation.** `DataSyncEngine.replaceCsvSnapshot`/`replaceXlsxSnapshot` → `replaceSourceSnapshotBatched` are called only from `SourceActivationTransactionTest` (androidTest). Production `ReliableSourceManager` buffers the whole file in `mutableListOf<String>()` (lines 394, 439) and activates single-shot via `replaceSourceSnapshot` (line 305). My §7 closure of old plan items 4.8.2/4.8.3 was **wrong**; they are open (Plan T-306) |
| N-29 | HIGH (launch) | **16 KB page-size support for the SQLCipher native libraries is unverified.** The app targets SDK 35 (`useLegacyPackaging = false` is set, which helps). Play requires 16 KB support for apps targeting Android 15+, and `sqlcipher-android 4.5.5` is the declared version. Cheap to check, expensive to discover late (Plan T-414) |
| N-30 | MED | `versionCode 1` / `versionName "1.0.0"` are literals; every upload would collide (Plan T-415) |
| N-31 | LOW | `permission_settings` has no ViewModel of its own (it reads `OnboardingViewModel`); `syncAllSources()` exists in both `SourcesViewModel:111` and `DashboardViewModel:203` (V2 DEV-01, DEV-02) |
| N-32 | MED | `SECURITY_FAILURE` is rendered nowhere in the UI (only a comment in `PulseHapticsController.kt:26`). This is the approved-policy follow-up in the SECURITY_FAILURE clause §7 and in my decision D16 |
| N-33 | LOW | Two notification channels (`sync_status`, `security_alert`) are registered but unused; `manual_source_id`/`contacts_source_id` are string literals outside `SettingKeys` |
| N-34 | MED | `SecurityRuleRepository.manualSourceId()` throws `IllegalStateException` ("seedRequiredSources() must run before SecurityRuleRepository is used") when the row is missing. This makes the N-17 hazard concrete: after a seeding timeout, every manual allow/block operation fails |
| N-35 | LOW | No crash or error reporting, accessibility pass, threat-model document, coverage measurement, baseline profile or static-analysis tooling exist (package §1.2) |

**Where I do not agree, or the package could not know:**

| ID | Point |
|---|---|
| A-1 | **Shallow clone.** The package cannot see the 189-line v4 contract, the 1,473-line ledger, the old security plan, or the owner's device evidence. It treats the 356-line rewrite as "v1" and calls three superseded plans "stale" without knowing what was cut |
| A-2 | **Startup.** V2 and the Programme have no invariant for seed-before-screening or for bootstrap, and S1.2 offers "make setup non-blocking for the screening path" without the recorded rule (ledger 2026-08-22, 09-10, 09-26; old plan non-goals; Next Architectural Plan §1.3). They also do not note that `27dc736` cannot interrupt the blocking Keystore call or that readiness is set on timeout (N-17, N-34) |
| A-3 | **Debug number log.** V2 DEV-05 and Programme S1.5 say to remove the number at `CallScreeningEngine.kt:76`. The owner authorized verbatim messages in the debug viewer on 2026-10-06 (old ledger). Treat as an owner decision (D18), not a defect |
| A-4 | **V2 states requirements the code does not meet, with no DEV entry.** §4.4 requires detached-signature verification for remote artifacts; FCC and the FTC fallback are unsigned (N-03). No invariant covers permission minimality (five unused sensitive permissions, N-04), release identity (applicationId, EULA placeholder), or governance history |
| A-5 | **INV id collision (resolved in `Architecture-Contract.md (v2.1)`, pending owner approval).** V2 defines INV-016 (layer assignment total and exclusive) and INV-017 (every change cites the contract and is ledgered). My Contract v2.1 used INV-018..021 for different rules. The two documents cannot both be adopted as written |
| A-6 | **Two competing "single authoritative" contracts and two plans (contracts merged into R2; plans still to be mapped, see Plan §16)** (R1 + Build Plan vs V2 + Programme). This repeats finding X-01 unless one set is chosen |
| A-7 | **Scope for v1.0.** Programme S3 (ktlint, detekt, 90% layer coverage, nightly mutation testing, fuzzing) and parts of S4 (i18n with a second locale, RTL audit, data export UI) are not release requirements for a solo maintainer building through CI only. Keep accessibility, honest listing, failure states and the two policy decisions |
| A-8 | **S6.5 telemetry.** Counters-only is compatible with the product promise only if off by default or disclosed and documented in the privacy policy; it is a product decision, not a task |
| A-9 | **My own correction:** the package does not flag unknown-type deletion, and it was right not to: the code documents it as deliberate (see N-07 correction). Its INV-008 "verified" is accurate for the three types that exist |
| A-10 | **Ring-through approval.** The Programme (§15.3) notes that the clause's "POLICY APPROVED" has no in-repo approval record. The old ledger does contain "user-approved Phase 1.2 consequence matrix" entries and an earlier entry preserving the ring-through policy, but no entry approving the clause itself. I treated it as approved on the clause's own header; the owner should confirm in one line |

---

## 9. Update 2026-11-24: full-history pass (`TRUTH-4`) and the merged contract

The other package was re-issued with full Git history (1,033 commits) and a new `TRUTH-4 Commit Provenance`. It reached the same governance conclusions I did, independently and with commit ids:

| My finding | TRUTH-4 result |
|---|---|
| X-06 ledger cut | **Confirmed**: 145 entries to 4, 1,473 to 98 lines, at `efb5c64` (2026-10-25) |
| X-07 / N-02 gate | **Confirmed by running the repo's own script**: `check-ledger-updated.sh efb5c64^` exits 1, "Ledger preamble changed"; the gate was added 35 days earlier (`25b96a7`). Whether CI ran or was overridden is unknown without the GitHub API |
| X-03/X-04 contract | **Confirmed and dated**: v4 adopted `38dad3d` (2026-08-28), removed in place by `c9b5b86` (2026-10-25); the release roadmap's 17 `§` citations are orphaned, not sloppy |
| N-30 version | **Strengthened**: `versionCode`/`versionName` never changed in 49 edits; all 18 `release-*` tags point at May 2026 |
| N-28 streaming | **Dated**: batched activation complete 2026-09-01, no production caller since (F-09) |
| X-15 stale comment | **Dated**: `continue-on-error` removed 2026-08-16 (`60e808f`); the comment has been false since |

New from history, adopted into the contract (§0.6, DEV-15, DEV-18):

| ID | Sev | Finding |
|---|---|---|
| N-36 | MED | **Commit subjects do not describe diffs.** 37 commits have upload-style subjects; the v4 contract entered under "Update fmt.Println message from 'Hello' to 'Goodbye'" and the ledger reformat under another unrelated subject, each touching only a governance file. The 10-28 startup commit also removed `AppLogCapture.install()` without saying so (N-27). A subject-versus-`git diff --stat` check belongs in review |
| N-37 | LOW | `-d` duplicate-name cycles (`pulse-ci-d.yml`, `proguard-rules-d.pro`, `crash-diagnostic-d.yml`) show how files were renamed and re-uploaded; `git log --follow` has gaps on some paths |

**Contract merge.** `Architecture-Contract.md (v2.1)` replaces both V2 and my R1: V2's structure and INV-001..015 are kept; R1's rules become INV-016..021; DEV-10..DEV-21 register the deviations V2 did not know about; the v4 text is archived. The approval of the ring-through clause (INV-003 amended, INV-011..013) remains an owner confirmation (§8.3 D-RT).

**Still not covered by the other package:** the 27dc736 startup rule and the seed-before-screening history, unsigned FCC/FTC-fallback, unused sensitive permissions, EULA placeholder, `applicationId`, the owner's 2026-10-06 debug-log authorization, and real-device evidence.

---

## 10. Re-baseline: the 1b38a22 snapshot and the final D18 decision (2026-11)

**What the snapshot is.** A zip of commit `1b38a22` (repository folder `SignalGate-Pulse`, 2026-11-24) turned out to be already present in the owner's working tree as uncommitted changes on `27dc736` (HEAD and `origin/consumer-v1` both still `27dc736`). The numbers in the owner's `git diff --no-index` matched the snapshot-versus-branch-40 differences line for line (for example ledger +61, `CODEOWNERS` 34, `SettingsScreens.kt` +120, `version-identity.sh` 94). My earlier suggestion that it lived in a different repository was wrong.

**What it changed (all from its own 2026-11-24 ledger entries; I checked each against the files, not line by line):** contract v2.0 adopted in place with a version marker and change log; `CODEOWNERS`, PR template, `.editorconfig`, `DEPENDENCIES.md`; `check-ledger-continuity.sh`; drift Rule 9 and removal of the caller number from the log; plain-language "Could not screen this call" row (D16); `replaceSourceSnapshot` delegating to the batched path (memory still unbounded, in its own words); derived version identity; pinned actions; `PermissionSettingsViewModel`; local export and delete of the user's own data; a virtual build harness. JVM tests 138 to 147. In a simulated history the ledger, continuity and drift gates passed; no CI run has been seen.

**Conflict with the owner's decision.** The snapshot's S1.5 removed the debug caller-number log and made Rule 9 forbid it everywhere. The owner decided (D18, final) to keep it for live-device testing and remove it before release. Resolution: one `BuildConfig.DEBUG`-guarded line marked `// EX-06`, Rule 9 allows exactly that line in `logic/CallScreeningEngine.kt`, the pre-Play tripwire blocks a Play bundle while the marker exists, and the checklist lists the removal. Tested with seeded misuse (marker in another file: 2 violations; number logged without the marker: 1 violation).

**Findings now closed or reduced:** N-12 (CODEOWNERS), N-30 (version literals), N-32 (SECURITY_FAILURE invisible), N-31 (permission ViewModel, partly), N-08/N-23 (decided), N-28 (partly). **Unchanged:** N-01/N-17/N-34 (startup), N-03/N-18 (FTC fallback and FCC; decisions made, code pending), N-04 (permissions), N-05 (EULA), N-29 (16 KB).

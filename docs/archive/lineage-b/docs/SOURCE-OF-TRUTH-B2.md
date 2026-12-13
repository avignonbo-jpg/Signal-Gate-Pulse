# SignalGate Pulse — Source of Truth, Rev B2

Status: adopted with the 2026-11 owner sign-off (rev B2 re-baselines B1 on the working tree below). Derived document: it describes the code, it never overrides it.
Prepared: 2026-10-31 from the branch-40 zip of `consumer-v1`.
Replaces: `SignalGatePulseAudit_20261025_SOURCE_OF_TRUTH (1).md` as the *active* statement of facts.
The old file stays as an archived inventory (Kotlin file table, dependency table) valid only for its own SHA.

## 1. Precedence (the rule this repo has been missing)

When two things disagree, the higher one wins and the lower one is corrected:

1. Live code and build configuration at the pinned SHA
2. CI run results that carry a run ID
3. `Architecture-Contract.md` (normative: what must be true)
4. `PULSE-BUILD-PLAN.md` (intent: what we will do, in what order)
5. This document (descriptive: what is true now; never normative)
6. `PROJECT_LEDGER.md` (history: what was done and signed)

A disagreement is a defect to record, not a choice to make silently.
No document may declare itself "the single authoritative" anything except in its own row above.

## 2. Baseline identity

| Field | Value |
|---|---|
| Branch | `consumer-v1`, download "40" |
| Pinned SHA | `27dc7364a9e161a038f93323091cf023bb671fe6` (`27dc736`, "Implement timeout for DB initialization in MainApplication", 2026-10-28). Source: the zip archive comment, confirmed as `origin/consumer-v1` head by the owner's `git fetch` on 2026-10-31 |
| Working tree (rev B2) | `27dc736` plus (1) the programme work from snapshot `1b38a22` (48 files, 2026-11-24, ledger entries S0.1 to S4.8), (2) the D18 exception (`// EX-06` debug log, drift Rule 9 narrowed), (3) the pre-Play tripwire and `PRE-PLAY-CHECKLIST.md`, (4) the governance files of the Phase R installer. Facts below marked "27dc736" are unchanged from the original B1 baseline; counts are regenerated on this tree |
| Facts below verified from | zip extracted 2026-10-31; static reading only |
| Prior snapshot | audited SHA `fda4c83…` (2026-10-25); differs from this tree in at least `MainApplication.kt`, contract, ledger, README, `Source-Of-Truth.md` |

## 3. Evidence tags (stricter than the old set)

- `[CODE]` read in source/config at the baseline
- `[RUN:<id>]` a specific CI or device run; no run ID, no tag
- `[DOC]` stated by a document; not evidence about code
- `[UNVERIFIED]` not checked, or not checkable statically

"CI" is never claimed from reading a workflow file.

## 4. Facts (branch 40)

### 4.1 Inventory `[CODE]`
| Item | Value |
|---|---|
| Kotlin files | 139 = 91 main + 38 JVM test + 10 instrumented (27dc736: 133 = 87 + 36 + 10) |
| `@Test` annotations | 147 JVM, 46 instrumented (27dc736: 138 / 46). `wp-2-build-gates.yml` and `check-test-integrity.sh` were updated to 147 by the snapshot |
| Gradle deps (`dependencies{}` lines) | 47 |
| Room | `version = 4`; schemas 1–4 committed; migrations 1→2→3→4 |
| Toolchain | AGP 8.7.0, Kotlin 1.9.24, KSP 1.9.24-1.0.20, Compose compiler 1.5.14, Compose BOM 2024.09.00, Gradle 8.9 |
| SDK | min 29, target/compile 35 |
| Identity | namespace `com.signalgate.pulse`; default `applicationId com.signalgate.multipoint`; flavor `pulse` = `com.signalgate.multipoint.pulse` (enforced by drift Rule 0) |
| Signing | release reads `RELEASE_KEYSTORE_*` env vars; no fallback to debug signing; `debug.keystore` is committed |
| R8 | release `minifyEnabled true`, `shrinkResources true`; rules cover Room, WorkManager workers, coroutines, SQLCipher JNI; no blanket package keep |

### 4.2 Manifest `[CODE]`
- Components: `MainActivity` (exported, single task, `signalgate://digest` deep link), `SignalGateCallScreeningService` (exported, `BIND_SCREENING_SERVICE`), `PhoneStateReceiver` (exported, intentionally inert), `CallActionReceiver` (not exported), `SyncBootReceiver` (exported; BOOT_COMPLETED, MY_PACKAGE_REPLACED). One declaration each.
- `allowBackup=true`, but `backup_rules.xml` and `data_extraction_rules.xml` exclude the `database` domain and `signalgate_secure_prefs.xml`.
- Cleartext traffic disabled; system trust anchors only; no certificate pinning.

### 4.3 Permissions `[CODE]` — declared vs used
| Permission | Requested at runtime | Functional use found |
|---|---|---|
| `READ_CONTACTS` | yes (onboarding) | yes — `ContactsRepository` |
| `POST_NOTIFICATIONS`, `VIBRATE` | yes / n/a | yes — review notifications, haptics |
| `INTERNET`, `RECEIVE_BOOT_COMPLETED` | n/a | yes — source sync, reschedule |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | via settings screen | yes — `PermissionSettingsScreen` |
| `READ_PHONE_STATE` | yes | no — only the inert receiver and the request UI |
| `READ_PHONE_NUMBERS` | yes | none found |
| `ANSWER_PHONE_CALLS` | yes | none found |
| `READ_CALL_LOG`, `WRITE_CALL_LOG` | yes | none found (no `CallLog.Calls`, no `TelecomManager`) |

### 4.4 Screening path `[CODE]`
1. Telecom → `onScreenCall`; null/blank handle → explicit SECURITY_FAILURE response.
2. Work runs on `Dispatchers.Default.limitedParallelism(4)`. Dependency resolution (Koin `by inject()`) happens **before** and **outside** the timed block.
3. `withTimeout(3_500)` wraps only `engine.screenCall()`. Timeout or exception → SECURITY_FAILURE.
4. Response is sent before persistence and UX.
5. Persistence: `NonCancellable` + `withTimeoutOrNull(2_000)`; failure logged, never a second response.
6. Response policy: ALLOW, SCREEN, SECURITY_FAILURE → ring normally. BLOCK → `silenceCall=true`, `disallowCall=false`, `skipCallLog=true`, `skipNotification=true`.
7. Decision order: exact entries by enabled-source priority DESC then entry id ASC (first ALLOW/BLOCK wins); then patterns the same way; else ALLOW. Manual 100, FTC 90, FCC 85. Bloom is a read-skip only.

### 4.5 Startup `[CODE]`
- `MainApplication.onCreate()` runs `runBlocking { withTimeoutOrNull(2000) { initializeDatabase() } }` on the main thread.
- `initializeDatabase()`: resolve DAOs from Koin (this opens the secure DB and derives the Keystore passphrase), seed MANUAL and CONTACTS rows (separate writes, no single transaction), then `ensureFederalRows()` on IO.
- On timeout or exception: log and continue. `AppReadiness.isReady` is set true in every case, and it is read only by the splash screen (`MainActivity.kt:28`); no screening or DB consumer waits on it.
- This differs from the recorded rule (ledger 2026-08-22/09-10/09-26, old plan non-goals, Next Architectural Plan §1.3) that `onCreate` must not return before required rows exist. Commit `27dc736` introduced the difference.
- Bloom rehydration runs in the background after.
- 2,000 ms setup + 3,500 ms decision = 5,500 ms > Telecom 5,000 ms. Acknowledged in code; undecided.
- The `withTimeoutOrNull` cannot interrupt the blocking Keystore/open call `[UNVERIFIED on device]`.
- Device evidence 2026-11-01 (owner's phone, Adreno GPU, debug build; exact build id not confirmed). Warm start, from `STARTUP_CHECKPOINT` lines: `activity_on_create_begin` 1,087 ms, `activity_content_set` 1,135 ms, `bloom_ready` 1,210 ms, `activity_first_frame` 1,722 ms after the diagnostics clock starts. The Keystore passphrase work (StrictMode traces, `SecurityUtils.getDatabasePassphrase`) ran on the main thread before Activity creation. So the whole pre-Activity path, DB init included, took about 1.1 s on a warm start: roughly half the 2,000 ms placeholder. **Fresh-install first-run timing was not captured** (its lines had left the log window; the in-app buffer was empty, N-27). No `SECURITY:` or `FATAL:` line appeared in the lines supplied, which is not proof of absence. A `bloom_rehydration_begin`/`bloom_ready` pair 67 ms apart during onboarding is a later rehydration (it also runs after rule changes and syncs), not the startup one.

### 4.6 Sources and trust `[CODE]`
| Source | Fetch | Authenticity |
|---|---|---|
| FTC primary | signed mirror JSON on `raw.githubusercontent.com` + detached manifest | ECDSA P-256 verified by `ArtifactAuthenticityVerifier` against one hard-coded key |
| FTC fallback | ftc.gov CSV via `fetchCsvSnapshot` | **none**; likely dead (header mismatch, DIR-003) |
| FCC primary/fallback | opendata.fcc.gov CSV (full-dataset download; fallback `$limit=50000`) | none; HTTPS + sanity validator only. Validator `maxBytes` is 25 MiB; ledger 2026-09-26 recorded the device sync being rejected at that limit and no later entry closes it |
| Manual, Contacts | local | n/a |

Activation: `SecurityRuleRepository.replaceSourceSnapshot()` — single transaction, rejects empty candidate, records attempt and accept separately, rebuilds Bloom after commit.
Deletion: protected types MANUAL/FTC/FCC; a persisted type outside the enum is deletable **by documented design** (KDoc: future user-created source types). Owner decision G-07.

### 4.7 Quality gates `[CODE]` (what the workflows *define*, not what has run)
| Gate | Where | Note |
|---|---|---|
| Architecture drift (Rules 0–9) | `scripts/check-architecture-drift.sh` | grep-based; Rule 9 (no PII in log statements) allows exactly one `// EX-06` line; no DAO field-accessor pass |
| Ledger append-only | `scripts/check-ledger-updated.sh` | preamble and old entries frozen byte-for-byte; production Kotlin change requires a new entry |
| Test integrity | `scripts/check-test-integrity.sh` | no deleted tests, no lower `@Test` count, no new `@Ignore`; requires literal `"tests": 138` in the WP-2 workflow |
| JVM tests | `pulse-ci.yml`, `wp-2-build-gates.yml` | exact total 138, 0 skipped |
| Instrumented tests | `pulse-instrumented-tests.yml` | API 33 emulator; no `continue-on-error` |
| Release build | `pulse-ci.yml` `build-release` | push to `consumer-v1` only, never on PRs |
| Ledger continuity | `scripts/check-ledger-continuity.sh` | S0: fails when a previously written ledger entry is removed anywhere in history; the Phase R installer adds support for `Accepted-reset: <commit>` ledger lines (owner decision D3-LEDGER names `efb5c64`) |
| Version identity | `scripts/version-identity.sh` | S2.1: writes/checks `android/version.properties` from the commit count and `release-X.Y.Z` tag; the release job runs `--check` |
| Pre-Play tripwire | end of `android/app/build.gradle` | a Play bundle (`bundle…Release`) fails while `PRE-PLAY-CHECKLIST.md` has an unticked box or an `// EX-06` marker exists; release APKs only warn. **Not yet built by CI** |
| Dependency scan, secret scan | `dependency-scan.yml`, `secret-scan.yml` | action tags pinned by S2.6; no gate keeps them pinned yet |

### 4.8 Governance documents `[CODE]`
| File | State |
|---|---|
| `Architecture-Contract.md` | Contract **v2.1** (v2.0 adopted 2026-11-24 from the other package's V2, plus the additions in section 0.5). The 356-line text and the v4 text are archived under `docs/archive/` |
| `PROJECT_LEDGER.md` | append-only; entries up to 2026-11 including six from the snapshot (S0 to S4.8) and the owner sign-off and decisions; the pre-cut ledger (1,473 lines, 145 entries at `fda4c83`) is archived in `docs/archive/` (decision D3-LEDGER: accepted as a reset) |
| `SECURITY-DEVOPS-BUILD-PLAN.md` | 22 lines, Phase 0 only. At `fda4c83` it had 582 lines covering Phases 0–7, the §4.0.7 pre-release gate and the Phase 7 release checklist; cut by `20748ce` |
| `README.md` | points at the contract, plan, source of truth, ledger and the pre-Play checklist |
| `Source-Of-Truth.md` | this file (rev B2) |
| Rev6 "Consolidated Build Plan" | exists only on branch `docs/authoritative-source-of-truth-rev6` (commit `8128754`, forked from `fda4c83`). Its text is the 2026-10-25 audit snapshot renamed (one header line differs); it contains no task list. The task list exists only in the Manus JSON |
| `.github/CODEOWNERS`, `.github/pull_request_template.md` | present (S0) |

## 5. Open gap register

| ID | Sev | Gap | Source finding |
|---|---|---|---|
| G-01 | HIGH | Governance docs were cut by three commits (history recoverable from `fda4c83`); live ledger structure conflicts with its own gate | X-06, X-07 |
| G-02 | HIGH | Startup: ineffective timeout, readiness true on failure, non-atomic seed, 5.5 s budget | N-01 |
| G-03 | HIGH | Unauthenticated FTC fallback (decision D17: remove it, Plan T-302a), FCC unsigned (deferred from v1.0, T-302b), single key, mirror repo out of scope | N-03 |
| G-04 | HIGH | Unused sensitive permissions requested | N-04 |
| G-05 | HIGH | Placeholder EULA, no privacy policy | N-05 |
| G-06 | MED | Release applicationId deferred to `PRE-PLAY-CHECKLIST.md` (D12); build guard blocks a Play bundle until done | N-06 |
| G-07 | LOW | Unknown source type deletable by documented design; default-deny is an owner decision | N-07 |
| G-08 | LOW | Debug caller-number log: sanctioned exception EX-06 (D18), must be removed before release; drift Rule 9 and the tripwire enforce it | N-08, N-23 |
| G-09 | MED | R8 not exercised on PRs | N-10 |
| G-10 | MED | BLOCK = silence; wording and call-log skipping undecided | N-14 |
| G-11 | MED | No real-device evidence (D4, D10) | Manus D4/D10 |
| G-12 | LOW | Debug keystore committed, toolchain drift (CODEOWNERS added by S0; floating actions pinned by S2.6) | N-11, N-12 |
| G-13 | HIGH | `27dc736` startup change violates the recorded seed-before-screening rule | N-17 |
| G-14 | MED | FCC download exceeds the size limit on device; deferred from v1.0 by D17 | N-18 |
| G-15 | LOW | WP-7..11 undefined; guardrail spec scope enforcement not implemented (CODEOWNERS and a PR template exist now) | N-20, N-22 |
| G-17 | MED | Production sync now goes through the batched activation (S1.6) but still buffers the fetched list in memory | N-28 |
| G-18 | HIGH (launch) | 16 KB page-size support for native libraries unverified (script: `scripts/check-16kb-alignment.sh`). Version identity is derived now (S2.1) | N-29 |
| G-16 | HIGH (product) | v1.0 detection quality is known-weak; wording must match | N-26 |

Owner decisions that remain open are tracked in the Build Plan (D1–D15), not here.

## 6. How to regenerate the numeric facts

Run from the repo root; every count above must match or this file is stale.

```
find android/app/src/main -name '*.kt' | wc -l
find android/app/src/test -name '*.kt' | wc -l
find android/app/src/androidTest -name '*.kt' | wc -l
grep -r '@Test' android/app/src/test --include=*.kt | wc -l
grep -r '@Test' android/app/src/androidTest --include=*.kt | wc -l
sed -n '/^dependencies/,$p' android/app/build.gradle | grep -cE '^\s*(implementation|ksp|testImplementation|androidTestImplementation|debugImplementation)\b'
grep -c 'android:exported' android/app/src/main/AndroidManifest.xml
git rev-parse HEAD
```

Any change to a number in §4 must come from one of these commands or a cited run ID.

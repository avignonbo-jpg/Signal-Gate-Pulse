# SignalGate Pulse — Final Target Architecture Contract (v2.1)

**Status:** **Binding contract — version 2.1.** It is version 2.0 (adopted 2026-11-24 at the owner's instruction to build the S0 governance files) plus the additions listed in §0.5, adopted by the owner's sign-off recorded in `PROJECT_LEDGER.md` (2026-11). Where §2.6, INV-016…021 and the new deviations below conflict with older text, they apply as written. It supersedes the in-place v4-era text of this file, which carried no version marker. Version history and the reason this marker now exists are in §0.5.
**Basis:** `consumer-v1` @ `27dc7364a9e161a038f93323091cf023bb671fe6` (2026-10-28), as recorded in `TRUTH-1`, `TRUTH-2`, `TRUTH-3`.
**Scope:** every production Kotlin source under `android/app/src/main`, every Gradle/CI/Manifest decision that affects architecture, and every security-affecting behaviour.
**Rule of the document:** a change that cannot cite a section of this contract is not ready to be made.

---

## 0. Document control

### 0.1 Authority

This contract is the single authoritative architecture reference for `consumer-v1`. It consolidates and extends v1 rather than replacing its reasoning: the layer model, class ownership and invariant numbering are preserved; the class map is completed, the security boundaries are made per-layer testable, and the change-citation rule is made mandatory.

Where this contract and the code disagree, the code/configuration must be inspected directly. The contract is corrected **only with evidence**, and the correction is recorded in `PROJECT_LEDGER.md` and in this file. The project must not silently choose whichever document is more convenient (carried forward from v1 §1).

### 0.2 Relation to v1 and to the audit

| Document | Role after adoption |
|---|---|
| `Architecture-Contract.md` v1→v4 lineage | Historical, absorbed here on 2026-11-24. The v4-era text this file replaced carried no version marker, so nothing outside Git could tell it had changed; see §0.5 and TRUTH-4 §2. |
| `CONTRACT-CLAUSE-SECURITY-FAILURE.md` | Source of INV-003 (as amended) and INV-011…013, promoted to binding here (§5). The owner confirmed the ring-through policy in the 2026-11 sign-off entry; the clause's own §7 follow-ups (visible failure state, counter) are separate and were delivered by S1.4. |
| `PULSE-BUILD-PLAN.md` | What will be done and in what order (intent; mutable). Never normative. |
| `PRE-PLAY-CHECKLIST.md` | Items that must be finished before anything is sent to Google Play; enforced by a build guard (see §6.1 G-11). |
| `TRUTH-1/2/3` | Evidence base at the basis commit; not normative. |
| `PROJECT_LEDGER.md` | Append-only record of every change and every amendment. Remains authoritative for *history*, not for *design*. |

### 0.3 Amendment procedure

1. Open a change that states the proposed amendment, the section, and the evidence.
2. Run the architecture gate (`scripts/check-architecture-drift.sh`) and the relevant tests/CI.
3. Append a `PROJECT_LEDGER.md` entry citing the amended section IDs.
4. Only an owner-approved amendment may change §2 (non-negotiables), §4 (security boundaries) or §5 (invariants).
5. **Traceability.** A contract revision may not land under a commit subject that describes something else. The subject must name this file and the sections affected.
6. **No silent renumbering.** If a revision renumbers or removes a section that another document cites, every dependent document is re-pointed in the same commit (`grep -rn '§' --include='*.md' .`), or the numbering is preserved. Two governance rewrites on this branch landed under unrelated subjects and orphaned the documents citing them (TRUTH-4 F-01/F-02).

### 0.4 Citation grammar (required in every change)

Every commit message, PR description and ledger entry must contain a citation of the form:

```
CONTRACT-v2 §<section> / SEC-L<layer> / INV-<number>
```

Examples: `CONTRACT-v2 §3.5 / SEC-L5 / INV-002` (snapshot activation change); `CONTRACT-v2 §2.5 / INV-014` (new screen). A change touching several concerns cites each. **A change with no citation is a defect**, and the reviewer's first action is to reject it.

---

### 0.5 Version history

| Version | Date | Change | Evidence |
|---|---|---|---|
| 2.1 | 2026-11 | Adds §0.6 (precedence), §2.6 (bootstrap and readiness), boundary B0, INV-016…021, gates G-5…G-11, deviations DEV-10…DEV-19, exception EX-06, §8.3 (owner decisions), §8.4 (items closed since the basis commit), §10–§12 (non-goals, reference map, signature). Amends the status text of INV-003, INV-007, INV-008, INV-010. Records owner decisions D-RT (ring-through confirmed), D3-LEDGER (ledger cut accepted as a reset, archived), D12 (applicationId deferred), D17 (defer FCC, remove FTC fallback), D18 (debug exception EX-06). | owner sign-off and decisions entries in `PROJECT_LEDGER.md` (2026-11); `PULSE-BRANCH40-FINDINGS.md` |
| 2.0 | 2026-11-24 | Adopted as the binding contract. Adds the version marker, this change log, amendment traceability (§0.3 rules 5–6), and the completed class map, boundary inventory and invariant set from the audit. | this commit; `PROJECT_LEDGER.md` 2026-11-24 |
| v4 era | 2026-08-28 → 2026-10-25 | Adopted under `38dad3d` (subject: a Go `fmt.Println` change; contract only, +122/−224). Replaced 2026-10-25 by `c9b5b86`, which dropped §10.1–§10.13/§11–§13 without a version marker. | TRUTH-4 §2 |
| v3 | 2026-08-16 | `e8fc066` "docs: adopt reconciled architecture contract v3". | `git log -- Architecture-Contract.md` |
| v1 | ≤ 2026-08-15 | Pre-versioned lineage; deleted and re-uploaded twice (2026-06-25, 2026-08-12). | `git log --diff-filter=AD -- Architecture-Contract.md` |

Nothing in this table may be edited retroactively; a correction is a new row.

### 0.6 Precedence when documents disagree

1. Live code and build configuration at the pinned SHA.
2. CI runs that carry a run id (reading a workflow file is not a run).
3. This contract.
4. `PULSE-BUILD-PLAN.md` (intent).
5. Source-of-truth and TRUTH documents (descriptive; never normative).
6. `PROJECT_LEDGER.md` (history).

A disagreement is a defect to record, never a choice to make silently. §0.1's "single authoritative architecture reference" is a statement about architecture within this order, not about documents in general.

## 1. Governing rule

SignalGate Pulse is a **call-screening security product**. Its architecture exists to guarantee three properties in that order:

1. **A decision is never wrong because a subsystem failed.** Failure is explicit, typed and rings through; it is never silently converted into "allow".
2. **Authoritative state never diverges from what is displayed, indexed or acted upon.** Room/SQLCipher decides; everything else is derived.
3. **No untrusted input reaches a security-affecting decision or write without a named boundary crossing.**

Feature velocity, UI convenience and code brevity are subordinate to those three properties.

---

## 2. Non-negotiable architectural decisions

Each decision below is binding. "Compliance at basis commit" is factual status from the audit, not a promise.

### 2.1 Single Activity

- **Decision.** `MainActivity` is the only `Activity`. It hosts the Compose tree, the drawer and the `NavHost`.
- **Rationale.** One composition root, one process-entry surface, one place where startup ordering and database-reset signalling are observed.
- **Forbidden.** A second `Activity`; `Activity` subclasses in any package other than the root; launching screens via `Intent` instead of routes.
- **Enforced by.** Manifest review + architecture gate Rule 0 (`check-architecture-drift.sh` asserts `.MainActivity` presence).
- **Compliance at basis commit:** COMPLIANT — one `<activity>` in `AndroidManifest.xml:74-95`.

### 2.2 Compose-only navigation

- **Decision.** All navigation is Compose Navigation owned by `ui/navigation/NavGraph.kt`; routes are declared once in `Screen.kt`; deep links exist only when declared in both the graph and the manifest.
- **Rationale.** Route declarations are the only way to reach a screen; an undeclared path is a security-relevant bypass of whatever guards that screen.
- **Forbidden.** Fragment navigation; `Intent`-based screen routing; a deep link present in the manifest but absent from the graph (or vice versa); a screen composable referenced outside the graph except for embedded sub-steps.
- **Enforced by.** `NavGraphRoutePolicyTest`, `DrawerNavigationBackStackTest`, review.
- **Compliance at basis commit:** COMPLIANT — 10 routes (9 screens + `startup`), one deep link (`signalgate://digest`), manifest `:86-92` matches `NavGraph.kt:116-119`.

### 2.3 Koin as sole dependency-injection mechanism

- **Decision.** `di/AppModule.kt` is the composition root. Every production collaborator is resolved through Koin. Constructor injection is the only wiring style.
- **Rationale.** One graph means one place to audit what can reach a security-relevant class; `KoinModuleTest` can then prove the graph resolves.
- **Forbidden.** A second DI framework; service-locator calls (`GlobalContext.get()`) outside the composition root's documented startup helpers; manual `new`-style wiring of repositories or engines in production code; ViewModels constructing repositories.
- **Enforced by.** `KoinModuleTest` (graph resolves), dependency review (no Hilt/Dagger/Kodein among the 47 declared dependencies), review.
- **Sanctioned exception:** `di/AppModule.kt`'s `initializeDatabase()` and `rehydrateBloomFiltersInBackground()` use `GlobalContext.get()` because they run in `MainApplication.onCreate` before/around graph use. Registered as **EX-01** (§8.2).
- **Compliance at basis commit:** COMPLIANT, with EX-01.

### 2.4 Room over SQLCipher as the only persistence

- **Decision.** `SignalGateDatabase` is the only database. It is constructed exclusively through `SecureDatabase.getDatabase(context)`, which owns the SQLCipher passphrase path. Room is the authoritative store of security policy.
- **Rationale.** INV-001 depends on there being exactly one authoritative store and exactly one way to open it.
- **Forbidden.** `Room.databaseBuilder` outside `SecureDatabase`; a second `@Database`; SharedPreferences for any key that belongs in `SettingEntry`; direct SQL outside DAOs and migrations; schema changes without a migration + exported schema JSON.
- **Enforced by.** `MigrationTest` (4 tests), `DatabaseInitializerTest`, `KoinModuleTest`, review; `room.schemaLocation` + committed schemas.
- **Compliance at basis commit:** COMPLIANT — exactly one `Room.databaseBuilder` call (`SecureDatabase.kt:89`) and exactly one `@Database` annotation (`SignalGateDatabase.kt:42`) exist in the tree; the only binding path is `AppModule.kt:84` → `SecureDatabase.getDatabase`.

### 2.5 One ViewModel per screen

- **Decision.** Every route has **exactly one screen-state owner** (its primary ViewModel). The mapping is normative and closed: adding a route without a ViewModel is a contract violation.
- **Rationale.** Screen state must have one owner, or two screens can disagree about the same security-relevant state (e.g. two sources of "is protection active").
- **Forbidden.** Sharing one ViewModel between two routes; a composable owning persisted security state; a ViewModel importing a DAO; a ViewModel fabricating status (`HEALTHY`, "protected") that the application layer did not produce.
- **Permitted by exception.** A **step-scoped secondary ViewModel** that owns only transient state for an embedded sub-step of one screen, registered in §8.2. It may not own screen-level state.
- **Enforced by.** the route→ViewModel table (§3.6.1), `KoinModuleTest`, review.
- **Compliance at basis commit:** PARTIAL — see DEV-01 (`permission_settings` is backed by `OnboardingViewModel`) and EX-02 (onboarding hosts a step-scoped `ContactsViewModel`).

### 2.5.1 Route → screen-state owner (normative)

| Route (`Screen.kt`) | Primary ViewModel | Evidence at basis commit | Status |
|---|---|---|---|
| `dashboard` | `DashboardViewModel` | `ConsumerDashboardScreen.kt:65` | compliant |
| `sources` | `SourcesViewModel` | `SourcesScreen.kt:33` | compliant |
| `call_log` | `RecentCallsViewModel` | `CallLogScreen.kt:22` | compliant |
| `block_list` | `BlockedNumbersViewModel` | `BlockAllowListScreen.kt:35` | compliant |
| `settings` | `SettingsViewModel` | `SettingsScreens.kt:45` | compliant |
| `logcat` | `LogcatViewModel` | `LogcatViewerScreen.kt:50` | compliant |
| `onboarding` | `OnboardingViewModel` | `OnboardingWizardScreen.kt:76` | compliant (EX-02 for the contacts step) |
| `permission_settings` | `PermissionSettingsViewModel` | `PermissionSettingsScreen.kt:54`; catalogue shared via `PermissionCatalog` | compliant (DEV-01 closed 2026-11-24) |
| `digest` | `PendingCardViewModel` | `DigestScreen.kt:49` | compliant |
| `startup` (transient) | `DashboardViewModel` | `NavGraph.kt:128` | compliant (reads onboarding state only) |

### 2.6 Bootstrap and readiness (adopted by the owner's 2026-11 sign-off; INV-016, INV-017)

**Recorded rule, in force until the redesign below lands.** `Application.onCreate` must not return before the required source rows exist, because Telecom can cold-start the process straight into the screening service with no Activity, and screening must never run against a half-seeded database (ledger 2026-08-22, 2026-09-10, 2026-09-26; the pre-rollover security plan's non-goals; Next Architectural Plan §1.3). "Do not move seeding to an unawaited background coroutine" was allowed to be redesigned, never dropped.

**Adopted redesign (not yet implemented; Build Plan T-204).** The guarantee moves from "the main thread is blocked" to "nothing DB-backed runs until a single bootstrap coordinator reports Ready": states NotStarted, Initializing, Ready, Failed; secure-DB open, migration, Keystore work and the required seed are owned by the coordinator; the seed and its verification are one Room transaction; Ready is never set in a catch, timeout or default path; Failed is visible and retryable; a generic failure never regenerates keys or wipes data (only `KeystoreInvalidatedException` may reset). The deadline numbers (decision D15) are not set by this adoption.

**Why this matters now (DEV-10).** Commit `27dc736` wraps the blocking init in `withTimeoutOrNull(2000)` and sets `AppReadiness.isReady` on timeout. The timeout cannot interrupt the blocking Keystore call, can cancel seeding on a slow first launch, and `AppReadiness` is read only by the splash screen, so nothing else waits on it. `SecurityRuleRepository.manualSourceId()` throws `IllegalStateException` when the seeded row is missing. Warm-start device evidence (owner phone, 2026-11-01) shows about 1.1 s before Activity creation; first-run timing is unmeasured.

---

## 3. Layer model (OSI-style)

Lower numbers sit closer to untrusted input and the platform; higher numbers sit closer to the user.

### 3.0 Dependency direction

- A layer may depend only on **lower-numbered layers** and on Cross-Cutting.
- A lower layer **must never** reference a higher layer.
- Two layers may not form a cycle.
- The only bidirectional pair in the design is the documented Layer 1 ↔ Layer 6 notification-consequence boundary (EX-03): Layer 1 dispatches UX consequences from an immutable decision, Layer 6 may observe the same policies; neither may reinterpret them.
- Names in a class's package do not determine its layer; the tables below do. `logic/` deliberately spans Layer 4 and Layer 5.

### 3.1 Layer 1 — Platform / Edge

**Owns** (15 classes, all under `android/app/src/main/java/com/signalgate/pulse`):

| Class | Path | Responsibility |
|---|---|---|
| `MainActivity` | `MainActivity.kt` | Single host: splash gate, drawer, NavHost, database-reset dialog |
| `MainApplication` | `MainApplication.kt` | Process entry, binding startup ordering, channel registration, worker scheduling |
| `SignalGateCallScreeningService` | `SignalGateCallScreeningService.kt` | Telecom edge: one response, then persistence, then UX |
| `CallActionReceiver` | `CallActionReceiver.kt` | Notification action ("Not Spam") broadcast |
| `PhoneStateReceiver` | `PhoneStateReceiver.kt` | Inert phone-state receiver (documented as intentionally inert) |
| `CommunitySyncWorker` | `workers/CommunitySyncWorker.kt` | Constrained periodic federal sync |
| `SyncBootReceiver` | `workers/SyncBootReceiver.kt` | Boot/update rescheduling |
| `KoinWorkerFactory` | `di/KoinWorkerFactory.kt` | WorkManager construction |
| `NotificationChannelManager` | `ui/notifications/NotificationChannelManager.kt` | Channel registry |
| `StartupDiagnostics` | `StartupDiagnostics.kt` | Fixed-name startup markers |
| `TelecomRoleDiagnostics` | `TelecomRoleDiagnostics.kt` | Read-only role diagnostics |
| `AppDiagnosticsTree` | `diagnostics/AppDiagnosticsTree.kt` | Debug-only in-process log buffer |
| `PulseHapticsController`, `PulseTriggerLimiter`, `PulseVibration` | `ui/notifications/` | Consequence dispatch (haptics, throttling, patterns) — EX-03 |

**May depend on:** L2 (parsing/security utilities), L3 (repositories only), L4 (engines and decision types), L5 (application services), L6 (to read screen state only where a composable is hosted, i.e. `MainActivity`).
**Must not:** import `com.signalgate.pulse.database.daos.*`; decide allow/block; mutate authoritative state directly; reinterpret a `ScreeningDecision`.

### 3.2 Layer 2 — Security / Parsing

**Owns** (11 classes):

| Class | Path | Responsibility |
|---|---|---|
| `SecureDatabase` | `database/SecureDatabase.kt` | The only Room construction path (SQLCipher) |
| `SecurityUtils` | `security/SecurityUtils.kt` | Keystore passphrase wrapping, StrictMode |
| `DatabaseInitializer` | `database/DatabaseInitializer.kt` | Idempotent seeding of protected sources and their ids |
| `KeystoreInvalidatedException` | `security/KeystoreInvalidatedException.kt` | Typed KeyStore invalidation |
| `DatabaseResetEvent` | `security/DatabaseResetEvent.kt` | Reset signal to the UI |
| `SanitizationEngine` | `data/security/SanitizationEngine.kt` | Canonical phone/text sanitizers |
| `SecureCsvParser` | `data/security/SecureCsvParser.kt` | Bounded streaming CSV parsing |
| `SourceRecordValidator` | `data/security/SourceRecordValidator.kt` | Single-record validation/canonicalization |
| `SnapshotSanityValidator` | `data/security/SnapshotSanityValidator.kt` | Whole-candidate acceptance/rejection |
| `ArtifactAuthenticityVerifier` | `data/security/ArtifactAuthenticityVerifier.kt` | Detached-signature verification |
| `SourceAuthenticityTrustAnchor` | `data/security/SourceAuthenticityTrustAnchor.kt` | Public key anchor |

**May depend on:** Cross-Cutting. `SecureDatabase` may use the Room API (see §4.3, EX-04).
**Must not:** import `androidx.room` from `data/security/**` (gate Rule 3); make a policy decision; emit UI; recover quietly from a malformed payload.

### 3.3 Layer 3 — Persistence

**Owns** (26 declarations):

- Database: `SignalGateDatabase`, `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`.
- Entities: `SourceEntity`, `UnifiedEntryEntity`, `CallLogEntry`, `SettingEntry`, `SyncHistoryEntry`, `PendingCardEntity`, `SourceType`.
- DAOs: `SourceDao`, `UnifiedEntryDao`, `CallLogDao`, `SettingDao`, `SyncHistoryDao`, `PendingCardDao`, `PhoneNumberPatternProjection`.
- Repositories: `DataSourceRepository`, `CallLogRepository`, `PendingCardRepository`, `SettingRepository`, `SyncHistoryRepository`, `ContactsRepository`, `BlocklistRepository` (facade).
- Vocabulary: `SettingKeys` (object only — see DEV-07).

**May depend on:** L2 (`SecureDatabase`, sanitizers), Cross-Cutting, Room.
**Must not:** decide policy or interpret domain outcomes; build a second database; write a rule outside the sanctioned mutation path (§4.6); delete a protected source.

### 3.4 Layer 4 — Domain

**Owns** (14 declarations):

| Class | Path | Responsibility |
|---|---|---|
| `CallTier` | `CallInfo.kt` | The five tiers plus `SECURITY_FAILURE` |
| `CallInfo` | `CallInfo.kt` | Decision carrier |
| `ScreeningAction` | `logic/ScreeningAction.kt` | Domain action, framework-free |
| `ScreeningDecision`, `NotificationPolicy`, `HapticPolicy` | `logic/ScreeningDecision.kt` | Immutable consequence contract |
| `CallScreeningEngine` | `logic/CallScreeningEngine.kt` | Tier assignment, failure typing |
| `CallRiskEvaluator`, `RiskEvaluation` | `logic/CallRiskEvaluator.kt` | Advisory gray-zone score |
| `BloomFilterEngine` | `data/security/BloomFilterEngine.kt` | Derived read-skip index |
| `PrecedenceEngine` | `data/security/PrecedenceEngine.kt` | Legacy precedence evaluator (see DEV-03) |
| `SourceLifecycleState`, `SnapshotMetadata` | `logic/SourceLifecycleState.kt` | Lifecycle vocabulary |
| `HeuristicsMode` | `database/repositories/SettingKeys.kt` | Threshold policy (see DEV-07) |

**May depend on:** L3 repositories, L2 sanitizers, Cross-Cutting.
**Must not:** import `android.app.Notification*` (gate Rule 2); import Room or a DAO; read UI state; take a decision from a framework-only signal without a typed input.

### 3.5 Layer 5 — Application

**Owns** (5 declarations):

| Class | Path | Responsibility |
|---|---|---|
| `ReliableSourceManager` | `logic/ReliableSourceManager.kt` | Transport, fetch/fallback, validation orchestration |
| `DataSyncEngine` | `logic/DataSyncEngine.kt` | CSV/XLSX streaming into snapshot activation |
| `SecurityRuleRepository` | `logic/SecurityRuleRepository.kt` | **The** mutation boundary for decision-affecting state |
| `SourceSyncUseCase` | `logic/SourceSyncUseCase.kt` | UI-facing sync bridge |
| `SnapshotActivationResult` | `logic/SecurityRuleRepository.kt` | Typed activation outcome |

**May depend on:** L3 repositories, L4 domain types, L2 validators, Cross-Cutting.
**Must not:** import a DAO **except** `SecurityRuleRepository`'s sanctioned `UnifiedEntryDao` use for `removeRule()` (EX-05); import Room **except** `SecurityRuleRepository`'s transaction API use (EX-04); render UI; invent `HEALTHY` status.

### 3.6 Layer 6 — Presentation

**Owns** (9 classes now + 1 required):

`DashboardViewModel`, `SourcesViewModel`, `RecentCallsViewModel`, `BlockedNumbersViewModel`, `SettingsViewModel`, `LogcatViewModel`, `OnboardingViewModel`, `PendingCardViewModel`, `ContactsViewModel` (step-scoped, EX-02), and **`PermissionSettingsViewModel` — required by this contract, not yet present (DEV-01)**.

**May depend on:** L5 use cases, L3 repositories (read models only), L4 decision types for display, Cross-Cutting.
**Must not:** import a DAO; write authoritative state except via an application service; reinterpret `ScreeningDecision`; own a second screen's state.

### 3.7 Layer 7 — UI

**Owns:** the Compose surface — `SignalGateNavGraph`, `Screen`, `ConsumerDashboardScreen`, `SourcesScreen`, `SourceRowControls` (+ `SourceRowControlsState`), `CallLogScreen`, `BlockAllowListScreen`, `SettingsScreen`, `LogcatViewerScreen`, `OnboardingWizardScreen`, `PermissionSettingsScreen`, `DigestScreen`, `Pulse*` components (`GlassCard`, `GlassmorphicCard`, `AdvancedGlassCard`, `NeonButton`, `ShieldStatusGlow`, `SourceIcon`, `GlassmorphicDrawerContent`), and the theme (`SignalGateTheme`, `Color`, `Effects` — cross-cutting purity applies).

**May depend on:** L6 ViewModels, Cross-Cutting.
**Must not:** decide allow/block/escalate; persist security records; import a DAO (gate Rule 1); compute a security-relevant truth that a ViewModel should own.

### 3.8 Cross-Cutting

**Owns:** `data/models/*` (`BenchmarkResult`, `CallType`, `CallLogItem`, `PermissionStatus`, `SourceStatus`, `ThreatSource`), `utils/*` (`DateUtils`, `PhoneNumberUtils`), `ui/theme/*`.

**Rules:** no Room, no DAO, no `android.content.Context` (gate Rule 6); no business logic; no side effects; importable by any layer.

### 3.9 Composition root (not a layer)

`di/AppModule.kt` owns module declarations (`databaseModule`, `repositoryModule`, `engineModule`, `viewModelModule`, `notificationModule`, `workerModule`), the `appModule` list, and two startup functions. It is exempt from layer dependency rules because its purpose is to know every layer; it must contain **no** decision logic.

### 3.10 Dependency matrix

| Layer | May import | Must not import | Automated gate |
|---|---|---|---|
| L1 Edge | L2–L6, CC | DAOs | Rule 8 (8 named files) |
| L2 Security | CC, Room **only in `SecureDatabase`** | Room in `data/security/**` | Rule 3 |
| L3 Persistence | L2, CC, Room | L4+, decision semantics | review |
| L4 Domain | L3, L2, CC | Notification APIs, Room/DAOs | Rule 2 |
| L5 Application | L3, L4, L2, CC | DAOs (EX-05), Room (EX-04) | Rule 4 (scoped) + review |
| L6 Presentation | L5, L3 reads, L4 types, CC | DAOs, direct persistence | Rule 1 |
| L7 UI | L6, CC | DAOs, security decisions | Rule 1 / Rule 6 |
| CC | platform types only | Room, DAOs, Context | Rule 6 |

---

## 4. Security boundary model ("security first")

### 4.1 Definition (normative)

A **security boundary** is any point where one of four things happens:

1. data **crosses a trust level** (untrusted → validated → authoritative → displayed), or
2. **irreversible state** is written or emitted (database commit, Telecom response, notification, deletion), or
3. **a secret** is unwrapped, used, or persisted, or
4. **a decision** is converted into an action.

Every security boundary has **exactly one authorized crossing point** in code. Anything that reaches the far side of a boundary without passing through that point is a **boundary violation**, regardless of whether it produces the correct result today.

### 4.2 Boundary inventory

| ID | Boundary | Authorized crossing point | Owner layer |
|---|---|---|---|
| B0 | Process start → database ready (bootstrap) | Current: `MainApplication.initializeDatabase` under `runBlocking`. Target: the bootstrap coordinator (§2.6, INV-016) | L1/L2 |
| B1 | Android framework → app | `SignalGateCallScreeningService.handleScreeningRequest`, `CallActionReceiver`, `SyncBootReceiver`, `MainActivity` deep-link entry | L1 |
| B2 | Untrusted bytes/records → trusted records | `SecureCsvParser` → `SourceRecordValidator` → `SnapshotSanityValidator` → `ArtifactAuthenticityVerifier` | L2 |
| B3 | Caller input → normalized number | `SanitizationEngine.sanitizePhoneNumber` (engine + repository) | L2 → L4 |
| B4 | Records → authoritative store | `DataSourceRepository.insertEntriesAuthoritative` inside a `SecurityRuleRepository` transaction | L3 (called by L5) |
| B5 | Authoritative store → derived index | `DataSourceRepository.rehydrateBloomFilters` **after** commit | L3 |
| B6 | Secret store → database open | `SecurityUtils` → `SecureDatabase` | L2 |
| B7 | Authoritative state + rules → decision | `DataSourceRepository.getCallDecision` → `CallScreeningEngine.screenCall` | L3 → L4 |
| B8 | Decision → Telecom response | `SignalGateCallScreeningService.responsePolicy` / `toCallResponse` | L1 |
| B9 | Decision → persistence/UX | `executeDecisionConsequences`, `dispatchDecisionUx` | L1 |
| B10 | App state → user-visible surface | notification builders (`VISIBILITY_PRIVATE` + redacted public version), `DigestScreen` | L1 / L7 |
| B11 | User intent → application request | ViewModel methods | L6 |

### 4.3 Layer 1 — Platform / Edge boundary

- **Boundary statement.** Everything arriving from Android is untrusted: `Call.Details`, caller-ID strings, intent extras, broadcast actions, deep links, WorkManager parameters, boot broadcasts.
- **Entry conditions.** Shape-check first; never dereference a nullable handle; every path ends in exactly one observable outcome.
- **Authorized crossings.** Ingress: the four named entry points (B1). Egress: exactly one `CallResponse` per screened call (B8) and one notification per permitted decision (B10).
- **Forbidden.** Deciding allow/block; writing rules; a bare `return` on a malformed call (an absent response is treated by Telecom as an implicit allow); a second response; leaking a number into notification text; using a DAO.
- **Enforcement.** Gate Rule 8; `ScreeningServiceDeadlineTest`, `ScreeningServiceCallResponseMappingTest`, `ScreeningServiceEdgeExecutionTest`, `CallActionReceiverBehaviorTest`, `NotificationPrivacyTest`.
- **Failure mode.** A malformed handle or engine exception must produce `SECURITY_FAILURE` (ring-through, audit required, no notification/haptic) — never an implicit allow and never a second response.

### 4.4 Layer 2 — Security / Parsing boundary

- **Boundary statement.** This layer converts untrusted bytes into data the app is allowed to act on. It is the **first trusted normalization zone**.
- **Entry conditions.** Bounded by hard limits (rows, bytes per field, expanded shared-string bytes); canonicalization before retention; detached-signature verification for remote artifacts; encoding must be UTF-8.
- **Authorized crossings.** B2, B6.
- **Forbidden.** Recovering from a malformed or over-limit payload; partial acceptance of a candidate; embedding a credential in the APK; importing Room from `data/security/**`; making a policy decision.
- **Enforcement.** Gate Rule 3; `SecureCsvParserLimitTest`, `DataSyncEngineXlsxLimitTest`, `SnapshotSanityValidatorTest`, `SourceRecordValidatorTest`, `ArtifactAuthenticityVerifierTest`, `SecurityUtilsTest`, `SecurityUtilsInstrumentedTest`.
- **Failure mode.** Fail closed with a typed rejection (`Rejected`/`Failed`), never a truncated success. A rejected candidate leaves the previous snapshot authoritative.

### 4.5 Layer 3 — Persistence boundary

- **Boundary statement.** Room is the authoritative source of active security policy. Repositories expose operations; they do not decide trust.
- **Entry conditions.** Only validated records; sanitized at the write chokepoint; protected source types cannot be deleted; snapshot replacement is transactional.
- **Authorized crossings.** B4 (write chokepoint), B5 (derived index), and the sole open path `SourceDao` reads used by decision queries.
- **Forbidden.** Bloom mutation inside a transaction; deleting a protected source; a second database or builder; treating Bloom absence as proof of absence while `bloomReady` is false; reinterpreting policy in a repository.
- **Enforcement.** Gate (review); `BloomAuthoritativeDecisionTest`, `BloomPostCommitOrderingTest`, `SourceActivationTransactionTest`, `DecisionMatrixRepositoryTest`, `SourceDeletionCascadeTest`, `MigrationTest`, `DataSourceRepositoryDeletionTest`, `DataSourceRepositoryPersistedDeletionTest`.
- **Failure mode.** `bloomReady = false` before any Room work; on rebuild failure the DB stays authoritative and reads fall back to Room.

### 4.6 Layer 4 — Domain boundary

- **Boundary statement.** The domain is the sole authority for *what a call is*: tier, risk, precedence, explicit failure.
- **Entry conditions.** A normalized number and authoritative repository results; nothing from UI or framework state.
- **Authorized crossings.** B7 (in), the typed consequence contract (out).
- **Forbidden.** Framework callbacks as decision inputs; notification construction; Room/DAO access; a non-deterministic branch (time, randomness, iteration order that is not fully ordered by SQL); representing a subsystem failure as `CLEAN_UNKNOWN`.
- **Enforcement.** Gate Rule 2; `CallScreeningEngineDecisionMatrixTest`, `CallScreeningEngineSecurityFailureTest`, `ScreeningDecisionConsequencesTest`.
- **Failure mode.** Any exception becomes `SECURITY_FAILURE` with `auditRequired = true`, `reviewCardRequired = false`, `NotificationPolicy.NONE`, `HapticPolicy.NONE`.

### 4.7 Layer 5 — Application boundary

- **Boundary statement.** The only place where cross-repository and cross-source mutations are orchestrated, and therefore the only place allowed to make a *sequence* of writes atomic.
- **Entry conditions.** A validated candidate, an enabled source, an attempt timestamp recorded before any replacement.
- **Authorized crossings.** `SecurityRuleRepository` for every decision-affecting mutation; snapshot activation only through it.
- **Forbidden.** Partial activation; activating a candidate that failed validation; rebuilding Bloom before commit; inventing lifecycle state; logging raw numbers.
- **Enforcement.** Gate Rule 4 + review; `SecurityRuleRepositoryMutationBoundaryTest`, `SecurityRuleRepositoryContactImportBoundaryTest`, `SourceActivationTransactionTest`, `ReliableSourceManager*Test`.
- **Failure mode.** Roll back the whole candidate, record `REJECTED`/`FAILED`/`STALE`, preserve last-known-good.

### 4.8 Layer 6 — Presentation boundary

- **Boundary statement.** Converts application results into screen state and user intent into application requests. One screen, one owner.
- **Entry conditions.** Values come from use cases/repositories; status is never fabricated.
- **Authorized crossings.** B11.
- **Forbidden.** DAO access; direct persistence; re-deriving a decision; two ViewModels owning one route's state; showing protection as active when the role/permission state is unknown.
- **Enforcement.** Gate Rule 1; `SourcesViewModelDeletionTest`, `ContactsViewModelTest`, `OnboardingViewModelEulaTest`, `KoinModuleTest`, `NavGraphRoutePolicyTest`.
- **Failure mode.** Show an error state; never present optimistic security status.

### 4.9 Layer 7 — UI boundary

- **Boundary statement.** Rendering and interaction capture only — the last boundary between security state and the person relying on it.
- **Entry conditions.** State arrives already resolved; the UI may format but not reinterpret.
- **Authorized crossings.** B10 (display), user gestures into B11.
- **Forbidden.** Decisions, persistence, DAO imports, disabling a control whose guard is a security decision, hiding a failure state.
- **Enforcement.** Gate Rules 1 and 6; `SourceRowControlsTest`, `DrawerNavigationBackStackTest`, `GrayZoneReviewabilityTest`.
- **Failure mode.** Render the uncertainty (`SECURITY_FAILURE`, unknown role) rather than a reassuring default.

### 4.10 Trust zones (one line each)

`UNTRUSTED` (Android/network/user) → `VALIDATED` (L2 output) → `AUTHORITATIVE` (Room) → `DERIVED` (Bloom) → `DECIDED` (L4) → `ACTED` (L1/L5) → `DISPLAYED` (L6/L7). A datum may only move rightward, and only through the crossing point named in §4.2. `DERIVED` may never move back into `AUTHORITATIVE`.

---

## 5. Invariants

Binding. Every change that can affect one must cite it.

| ID | Invariant | Owner | Enforcement point | Status at basis commit |
|---|---|---|---|---|
| INV-001 | Room is authoritative; Bloom, caches and in-memory state are not | L3/L4 | `insertEntriesAuthoritative` invalidates before write; `bloomReady` gates reads | verified in code + tests |
| INV-002 | A failed activation preserves last-known-good and records the attempt | L5 | `replaceSourceSnapshot` / `…Batched` | verified in code + tests |
| INV-003 | Security failure is a distinct typed outcome, never a silent allow | L4/L1 | `buildSecurityFailureInfo`, `responsePolicy` | verified in code + tests; ring-through policy confirmed by the owner (2026-11) |
| INV-004 | Untrusted input is shape-validated and normalized before security use | L2 | sanitizers, validators, bounded parsers | verified in code + tests |
| INV-005 | Same normalized input + state ⇒ same decision | L4 | ordered SQL, exhaustive `when`, no nondeterminism | verified in code + tests |
| INV-006 | Every decision carries explicit consequences | L4 | `ScreeningDecision.forTier` + `init` requires | verified in code + tests |
| INV-007 | No raw PII in operational logs or user-visible surfaces | L1/L2 | redacted notifications; PII-free log lines; drift Rule 9 | **SATISFIED WITH EXCEPTION EX-06.** S1.5 removed the caller number from the log line and added Rule 9. The owner then decided (D18, 2026-11) to keep one debug-only, `BuildConfig.DEBUG`-guarded line for live-device testing, marked `// EX-06`; Rule 9 allows exactly one such line in `logic/CallScreeningEngine.kt`, and the build refuses a Play bundle while it exists |
| INV-008 | Protected sources cannot be deleted | L3 | `PROTECTED_SOURCE_TYPES` + conditional SQL | verified in code + tests for the three existing types. A persisted type outside the enum is deletable **by documented design** (KDoc: future user-created sources); default-deny is an owner decision, not a defect (DEV-16) |
| INV-009 | Edge routes through the application boundary; no DAO from edge | L1 | gate Rule 8 | verified (gate run, exit 0) |
| INV-010 | Required CI gates are mandatory and may not be weakened: no deleted tests, no lower test count, no new `@Ignore`, no new `continue-on-error`, no floating action tags (S2.6 pinned them) | process | 9 workflows; `check-test-integrity.sh` | scripts present; execution not verified here |
| **INV-011** | Every screening failure produces exactly one Telecom response, before any audit/notification/haptic work, and that response rings through | L1 | `respond` before `persist` | promoted from proposal |
| **INV-012** | A screening failure always requests an audit record | L4/L1 | `auditRequired = true`; failure audit path | promoted from proposal |
| **INV-013** | A screening failure produces no review card, notification or haptic | L4 | `NotificationPolicy.NONE`, `HapticPolicy.NONE` | promoted from proposal |
| **INV-014** | Layer assignment is total and exclusive: every production class has exactly one owning layer, and no owning class is unreferenced | process | §3 tables; review | **new** — currently violated (DEV-03, DEV-06) |
| **INV-015** | Every change cites this contract and is ledgered | process | §0.4 citation grammar; `check-ledger-updated.sh` | **new** — ledger gate exists, citation rule does not |
| **INV-016** | **Single bootstrap.** One process-wide coordinator owns secure-DB open, migration, Keystore work and the required seed (one Room transaction). No DB-backed component runs before Ready. Ready is never set in a catch, timeout or default path. A generic failure never regenerates keys or wipes data. | L1/L2 | target: coordinator; current: `MainApplication.initializeDatabase` | **adopted as principle (2026-11)**; currently deviates (DEV-10) |
| **INV-017** | **Screening deadline.** One monotonic, owner-approved deadline (D15) covers everything from service creation to the first Telecom response: bootstrap wait, dependency resolution, decision. The total with measured service overhead stays under 5,000 ms with documented margin. Exactly one response per call; persistence and UX sit outside the cancellation region. | L1 | `SignalGateCallScreeningService` | **adopted as principle (2026-11)**; numbers not set; currently deviates (DEV-11) |
| **INV-018** | **External source trust.** Every source that can activate BLOCK/ALLOW policy is either authenticated by a detached signature over the artifact verified against a pinned key, or classified lower-trust here with its permitted downstream effect stated and tested. Fallback URLs share their primary's class or are removed. TLS is never a substitute for authenticity. Key rotation, revocation and the controls on the mirror repository that holds the signing key are documented. | L2/L5 | `ArtifactAuthenticityVerifier`, `ReliableSourceManager` | **new**; currently deviates (DEV-12, DEV-13); decision D17: remove the FTC fallback, defer FCC |
| **INV-019** | **Permission minimality.** Every `uses-permission` maps to a named shipped feature in the permission register; a permission with no functional use is removed before release. | L1/process | manifest vs register gate (to build, G-6) | **new**; currently deviates (DEV-14) |
| **INV-020** | **Governance integrity.** (a) The ledger is append-only and nothing mutable sits before its first dated entry. (b) Every "Contract §N", "INV-NNN" or task id cited in code or docs resolves to something that exists. (c) A governance document may not lose more than 20% of its lines in one change without a ledger entry naming what was removed. (d) The ledger gate is run across the whole branch before any release decision. | process | `check-ledger-updated.sh`, `check-ledger-continuity.sh`, `check-governance-refs.sh` | **new**; (a) and (d) have gates, (b) and (c) have a script not yet wired into CI (DEV-15) |
| **INV-021** | **Release identity and legal.** `applicationId`, final EULA text and version, a privacy policy, a version identity tied to the build, and 16 KB page-size support for native libraries are final and recorded in the ledger before any store submission. | process | `PRE-PLAY-CHECKLIST.md` plus the build tripwire (G-11) | **new**; currently deviates (DEV-18, DEV-20); applicationId deferred by D12 |

---

## 6. Enforcement

### 6.1 Automated gates

| Gate | Blocks | Status |
|---|---|---|
| `check-architecture-drift.sh` | Layer import violations (Rules 0–8), identity drift, orphan XML layouts | executed at basis commit: exit 0 |
| `check-ledger-updated.sh` | Production Kotlin change without an append-only ledger entry | in tree; needs two refs |
| `check-test-integrity.sh` | Deleted tests, reduced `@Test` counts, new `@Ignore`, workflow weakening, WP-2 gate damage | in tree; needs two refs |
| `pulse-ci.yml` | Build, unit tests, lint, three guard scripts above | 9 workflows total |
| `pulse-instrumented-tests.yml` | Bloom/migration/cascade/Keystore/startup instrumentation on an emulator | mandatory, no `continue-on-error` |
| `wp-2-build-gates.yml` | Exact JVM total (138), architecture/ledger/test-integrity, `git diff --check` | present |

**Required additions to make this contract enforceable (not yet implemented):**

- **G-1** A gate that fails when a production class is not listed in §3 (INV-014). Mechanism: class-name allowlist generated from this contract's tables and diffed against `grep` of `src/main`.
- **G-2** A gate that fails when a workflow weakens any of the above (already partially covered by `check-test-integrity.sh`).
- **G-3** A PR-template field that requires the §0.4 citation (INV-015).
- **G-4** Extend architecture-gate Rule 8 beyond its current 8 named files to **every** Layer 1 class. At basis commit, `StartupDiagnostics`, `TelecomRoleDiagnostics`, `AppDiagnosticsTree` and the `Pulse*` classes are Layer 1 but not covered by the DAO-import rule.
- **G-5** (INV-020) `scripts/check-governance-refs.sh`: fail when a cited `INV-` id does not resolve, or a governance file loses more than 20% of its lines without a ledger entry. Script exists; **not yet wired into CI**.
- **G-6** (INV-019) Manifest-vs-register gate: fail when the manifest permission set differs from the owner-approved register file. Not built.
- **G-7** (INV-010) Action-pin gate: every `uses:` is a 40-hex SHA or a local path. Pins landed in S2.6; the gate that keeps them is not built.
- **G-8** (INV-021) Version identity: `scripts/version-identity.sh --check` (landed in S2.1) must run in the release job.
- **G-9** (INV-021) Verify `LOAD` segment alignment of every 64-bit native library (`scripts/check-16kb-alignment.sh`; run it by hand until it is in CI).
- **G-10** (INV-010) Build an unsigned minified release variant on pull requests, because R8 is exercised only after merge today. Not built.
- **G-11** (INV-021, INV-007) Pre-Play tripwire in `android/app/build.gradle`: a Play bundle (`bundle…Release`) fails while `PRE-PLAY-CHECKLIST.md` has an unticked box or the EX-06 marker still exists in source; release APKs only print a reminder. Delivered with the 2026-11 pre-Play change.

### 6.2 Human review gates

Owner sign-off is required for: §2 changes, §4 changes, §5 invariant changes, a new source type, a new permission, a new exported component, any new third-party dependency, and any change to release signing.

### 6.3 What "done" means for a change

1. Cited (§0.4) and ledgered.
2. Layer-correct (§3.10) and gate-clean.
3. Tests: added where behaviour changed; no test deleted or skipped.
4. Invariants touched are named and argued.
5. If it closes a DEV item, the register in §8 is updated.

---

## 7. Conformance checklist (copy into every PR)

```
Contract: CONTRACT-v2 §__ / SEC-L__ / INV-___
Layer(s) touched:
Owning layer of each new class:
Boundary crossed (B__):
Invariants affected:
Gate output: check-architecture-drift.sh = PASS
Tests: added __ / modified __ / deleted 0
Ledger entry: yes
New dependency: none | <name + justification + owner approval>
New permission/component: none | <name + justification>
```

---

## 8. Current deviations and sanctioned exceptions

Facts from the audit at `27dc736`. A deviation is not permission; it is a debt with a named disposition.

### 8.1 Deviation register

| ID | Deviation | Evidence | Required disposition |
|---|---|---|---|
| **DEV-01** | `permission_settings` route is backed by `OnboardingViewModel`, not its own ViewModel | `PermissionSettingsScreen.kt:54` | Introduce `PermissionSettingsViewModel`; register it in `viewModelModule`; update §2.5.1 |
| **DEV-02** | Bulk-sync orchestration exists in two ViewModels | `SourcesViewModel.kt:111`, `DashboardViewModel.kt:203` | Keep one owner (Sources), delete the dashboard copy; if the dashboard keeps a trigger, it must call `SourceSyncUseCase` once, not duplicate the loop |
| **DEV-03** | `PrecedenceEngine` is a Koin singleton with no caller | `AppModule.kt:179`; only 3 references repo-wide | Wire it into the decision path or delete it before release (INV-014) |
| **DEV-04** | `BlocklistRepository`'s KDoc says "DEPRECATED, PENDING MIGRATION" but the class is live and load-bearing: 3 ViewModels inject it, 2 test classes assert it, and it carries no `@Deprecated` annotation | `BlocklistRepository.kt:26`; `BlockedNumbersViewModel.kt:29`, `PendingCardViewModel.kt:33`, `ContactsViewModel.kt:23`; `KoinModuleTest.kt:137`, `GrayZoneReviewabilityTest.kt:79` | Correct the KDoc — the label is stale, not the class. Do **not** add `@Deprecated` (it would warn across three live call sites for working code). Migrating those callers onto `SecurityRuleRepository` is a separate, owner-approved task already carried in the ledger |
| **DEV-05** | A debug log line includes the caller number | `CallScreeningEngine.kt` | **Resolved by decision D18 (2026-11): sanctioned as EX-06** (§8.2). S1.5 had removed the number; the owner restored one marked, debug-only line for live-device testing, to be removed before release |
| **DEV-06** | Ten production declarations have no reference outside their declaring file; three (`BenchmarkResult`, `PermissionStatus`, `ThreatSource`) have none at all | `TRUTH-3` §12.1 | Delete or wire each; INV-014 |
| **DEV-07** | `SettingKeys.kt` straddles L3 (key constants) and L4 (`HeuristicsMode` thresholds) | `SettingKeys.kt:28-86` | Split when next touched; until then the file is owned by L3 with an L4 dependency, which is the allowed direction |
| **DEV-08** | Contacts-source enablement has no defined policy: `skipContactImport()` marks onboarding saved without touching the source row | `ContactsViewModel.kt:150-153` | Decide the policy, then encode it in L5; L6/L7 must not invent one |
| **DEV-09** | Manual-rule retention (14 days / 250 entries) is documented but absent from code | no match for retention logic in `src/main` | Implement or delete the claim |
| **DEV-10** | Startup: `27dc736` wraps the blocking DB/Keystore/seed block in `withTimeoutOrNull(2000)`; readiness is set on timeout; only the splash reads readiness; the timeout cannot interrupt the blocking call; seeding is three separate writes, not one transaction | `MainApplication.kt` (DB-init block); `AppModule.kt` `initializeDatabase`; `SecurityRuleRepository.manualSourceId()`; ledger 2026-08-22/09-26 | Interim: remove the timeout wrapper, keep the documentation (Plan T-111). Then the coordinator (T-204) |
| **DEV-11** | Screening deadline: dependency resolution runs before and outside the 3,500 ms clock; 2,000 + 3,500 = 5,500 ms exceeds Telecom's 5,000 ms | `SignalGateCallScreeningService.kt` | One shared deadline from D15 measurements (T-203, T-206) |
| **DEV-12** | The FTC fallback URL is fetched without signature verification; FCC data is unsigned; one pinned key, no rotation or revocation; the mirror repository and its signing secret are outside any threat model | `ReliableSourceManager.kt:355-358`; `SourceAuthenticityTrustAnchor` | **Decision D17 (2026-11): remove the FTC fallback** (T-302a) and **defer FCC out of v1.0** (T-302b). Rotation, revocation and the mirror threat model remain (T-303, D13) |
| **DEV-13** | FCC sync was rejected at the 25 MiB validator limit on a device (ledger 2026-09-26); no later entry closes it | `SnapshotSanityValidator.kt`, `ReliableSourceManager.kt` | Decision D17: FCC deferred from v1.0. The size measurement (T-305a) informs a later release |
| **DEV-14** | Five permissions with no functional use found: `READ_PHONE_STATE`, `READ_PHONE_NUMBERS`, `ANSWER_PHONE_CALLS`, `READ_CALL_LOG`, `WRITE_CALL_LOG` (requested in onboarding) | `AndroidManifest.xml`; onboarding | Register, device check, remove (T-401, T-402) |
| **DEV-15** | Governance history cut at `efb5c64`, `c9b5b86`, `20748ce` (2026-10-25); the ledger went from 145 entries to 4 and the repo's own gate fails on that pair; mutable "Open Items" sit in the frozen ledger preamble; the release roadmap cites orphaned v4 numbering | git history; `PROJECT_LEDGER.md` | Decision D3-LEDGER (2026-11): accepted as a reset; the pre-cut files are archived under `docs/archive/`; Appendix A maps the orphaned numbers; the ledger continuity gate now prevents a repeat |
| **DEV-16** | A persisted source type outside MANUAL/FTC/FCC is deletable | `DataSourceRepository.kt` KDoc ("future user-created sources") | Owner decision: keep the documented design or default-deny (T-103) |
| **DEV-17** | Release identity: `applicationId` is `com.signalgate.multipoint.pulse`; the EULA text is a placeholder and `EULA_CURRENT_VERSION` is `placeholder-v0`; no privacy-policy reference | `app/build.gradle`; `SettingKeys.kt`; onboarding | D12 deferred (applicationId); T-403 (EULA, privacy policy). Version identity is done (S2.1) |
| **DEV-18** | Production sync still buffers the whole fetched list in memory before the (now batched) activation; S1.6's own ledger entry states bounded memory is not achieved | `ReliableSourceManager.kt` | T-306; pressure drops while FCC is deferred (D17) |
| **DEV-19** | 16 KB page-size support of the SQLCipher native libraries is unverified | `app/build.gradle` (`sqlcipher-android 4.5.5`, targetSdk 35) | T-414 first: run `scripts/check-16kb-alignment.sh` |

### 8.2 Sanctioned exceptions (each expires when its condition is met)

| ID | Exception | Why it is allowed | Expiry condition |
|---|---|---|---|
| **EX-01** | `di/AppModule.kt` startup helpers use `GlobalContext.get()` | They run before the graph is usable, and the graph is the app's own | Graph access is available at those call sites |
| **EX-02** | `onboarding` hosts a step-scoped `ContactsViewModel` | The contacts step owns transient selection state only; the screen-level owner stays `OnboardingViewModel` | The step gains screen-level state |
| **EX-03** | L1 `Pulse*` classes dispatch UX consequences | Consequence dispatch is a platform side effect; the policy itself is L4-owned and immutable | Not planned |
| **EX-04** | `SecurityRuleRepository` (L5) uses the Room transaction API, and `SecureDatabase` (L2) constructs Room | Atomicity is an application concern; construction is a security concern | Not planned |
| **EX-05** | `SecurityRuleRepository.removeRule()` calls `UnifiedEntryDao` directly | A Bloom filter cannot delete; a lingering false positive is safe, a stale DB rule is not | A derived-index API gains deletion |
| **EX-06** | `CallScreeningEngine.kt` logs the raw and normalized caller number at debug level, in one line marked `// EX-06` | Owner decision D18 (2026-11): needed for live-device call-flow testing; guarded by `BuildConfig.DEBUG`; release builds drop it. The owner had already authorized debug-viewer logs on 2026-10-06 | **Must be removed before release.** Enforced three ways: Rule 9 allows exactly one marked line in this file only; the pre-Play tripwire refuses a Play bundle while the marker exists; `PRE-PLAY-CHECKLIST.md` lists the removal. Also expires if the Logcat viewer leaves debug builds |

### 8.3 Owner decisions (status at version 2.1)

| ID | Decision | Status |
|---|---|---|
| D-RT | Ring-through policy for `SECURITY_FAILURE` (INV-003, INV-011..013) | **Confirmed by the owner** (2026-11 ledger entry) |
| D3-LEDGER | The 2026-10-25 ledger cut (145 entries to 4) | **Decided: accepted as a reset; old files archived** in `docs/archive/` |
| D12 | Release `applicationId` | **Decided: deferred** to `PRE-PLAY-CHECKLIST.md` (applicationId only; the Kotlin package and `namespace` stay `com.signalgate.pulse`) |
| D17 | FCC and the FTC fallback for v1.0 | **Decided: defer FCC; remove the FTC fallback** |
| D18 | Caller number in the debug log | **Decided: sanctioned exception EX-06, removed before release** |
| D15 | Startup and decision deadline budgets | Open; from device measurements (Build Plan T-202) |
| D16 | Show screening failures to the user | Implemented by S1.4 (plain-language Recent Calls row); owner to confirm the wording |

### 8.4 Closed since the basis commit (evidence: the 2026-11-24 ledger entries)

| Item | Closed by |
|---|---|
| DEV-01 `permission_settings` backed by `OnboardingViewModel` | S4.3: `ui/permissions/PermissionSettingsViewModel.kt` exists |
| DEV-04 stale `BlocklistRepository` comment | S0 comment correction (the class is still live; migration is Build Plan T-101) |
| `SECURITY_FAILURE` invisible to the user | S1.4: `CallLogStatus`, "Could not screen this call" |
| Floating action tags | S2.6 pinned them |
| Version literals | S2.1: `scripts/version-identity.sh`, `android/version.properties` |
| No CODEOWNERS / PR template / ledger continuity gate | S0: `.github/CODEOWNERS`, `.github/pull_request_template.md`, `scripts/check-ledger-continuity.sh` |

Still open from the register: DEV-02 (two `syncAllSources`; their ledger does not claim it closed), DEV-03, DEV-06 to DEV-09.

---

## 9. Quick reference

| Question | Answer |
|---|---|
| Where do I add a decision? | L4, `CallScreeningEngine` + `ScreeningDecision` — and cite INV-003/INV-006 |
| Where do I add a write? | L5 `SecurityRuleRepository`; never a DAO from UI/edge |
| Where do I add a screen? | `Screen.kt` route + one ViewModel (§2.5) + gate G-1 list |
| Where do I parse external data? | L2, bounded, validated, rejecting |
| Where do I log? | Never with a raw number (INV-007) |
| What do I cite? | `CONTRACT-v2 §x / SEC-Lx / INV-xxx` |
| What if the code disagrees with this document? | Inspect the code, then amend with evidence + ledger entry |
| Where does startup/seeding live? | §2.6, INV-016, B0; until the redesign lands, `onCreate` must not return before the required rows exist |
| Can I add a permission? | Only with a register entry and owner sign-off (INV-019) |
| Can I log a caller number? | No, except the single marked debug line EX-06 (INV-007) |
| What is the precedence of documents? | §0.6 |

---

## 10. Non-goals carried forward (from the pre-rollover plan)

- No Apache POI. TLS pinning is not a substitute for artifact authenticity. The Bloom filter is never authoritative. Notification and rate-limit code never decides disposition. UI and edge components are never a persistence path.
- No new detection intelligence before v1.1; v1.0 detection quality is knowingly weak and wording must say so (roadmap).
- The onboarding guard in `MainActivity.navigateToDrawerDestination` is a security control (consent cannot be bypassed) and is never relaxed to make diagnostics easier to reach.

## 11. Appendix A — reference map for orphaned citations

Numbers cited elsewhere that no longer resolve. The release roadmap's 17 `§` references (`§1`, `§3`, `§4.2`, `§4.3`, `§8`–`§13`) refer to v4 numbering (adopted `38dad3d`, 2026-08-28; removed `c9b5b86`, 2026-10-25; archived at `docs/archive/fda4c83_Architecture-Contract-v4.md`).

| Citation found | Where | What it actually refers to / resolution |
|---|---|---|
| "Contract §9.1 … §9.6" | old ledger open items | v3 numbering of the known-violations list; v4 renumbered it §10.1…§10.15. Map: §9.1→10.1, §9.2→10.2, §9.3→10.3, §9.4→10.4, §9.6→10.6 |
| "Contract §10.2, §10.3" in ledger open items | ledger | five-tier tests and the CVE-scan gate came from v3 Phase 5/10 text; now Plan T-903, T-904 |
| "Contract §2 — BINDING startup ordering" | `MainApplication.kt`, `AppModule.kt`, `build.gradle`, ledger 10-28 | never present in v4 text; originated in code comments and ledger. Now INV-016 (Plan T-208 rewrites the comments) |
| "§11", "§13" | inside v4 | v4's own phase plan and single-lineage rule (Part I) |
| "§3.4" | Manus D6 | v4 §4.0.6 SecurityRuleRepository scope review → decision D6 |
| "Contract §4 L7", "§5.5" | code comments | v4 class ownership map / SecurityRuleRepository entries |
| `Architecture-Contract-v3-DRAFT.md` | workflow comment, Bloom test | v3 is superseded; cite INV-001, INV-010 |
| "Architecture Contract v5" | manifest comment | cite INV-019 (no overlay permission) |

### Appendix B — status of v4 items

| v4 statement | Status at branch 40 | Evidence |
|---|---|---|
| §10.1 PermissionSettingsScreen unreachable [STILL OPEN] | RESOLVED | `NavGraph.kt:100` routes it; dashboard navigates there (fixed in `c9b5b86`) |
| §10.2 TelemetryViewModel orphaned [STILL OPEN] | RESOLVED | class no longer exists; only comments mention it (fixed in `c9b5b86`) |
| §10.13 AppModule OSI comment conflict | UNVERIFIED | recheck in Plan T-905 |
| §10.14 Contacts enablement | OPEN | owner decision D7 |
| §10.15 14-day/250 retention | OPEN, requirement unproven | owner decision D8 |
| INV-004, INV-005, INV-010 "unchanged from v3, not re-audited" | still unaudited | Plan T-903 |
| INV-007 "SATISFIED" | NOT satisfied in debug builds | `CallScreeningEngine.kt:76` logs the number |
| INV-008 "SATISFIED" | NOT satisfied for unknown types | `DataSourceRepository.deleteSource()` |
| Phase 0.8 PARTIAL | closed by ledger on paper; no run evidence | Plan T-208 |
| "BlocklistRepository retained for existing callers" | still true | removal is Plan T-101 |
| §4 ownership map count "8 routes" | stale (more routes now) | regenerate from `NavGraph.kt` |
| Phase plan (Phase 0–7) statuses | superseded by the Build Plan; the Phase 7 checklist is carried as RC gates | Plan §12 |

## 12. Adoption and signature

- Version 2.1 is adopted by the owner's sign-off recorded in `PROJECT_LEDGER.md` (2026-11): ring-through confirmed, §2.6 and INV-016/INV-017 as principles, the Build Plan, and the Manus file for ready tasks. The deadline numbers (D15) and the decisions marked Open in §8.3 are not decided by it.
- A signatory attests to a stated scope, not to the whole project. Humans approve; AI entities attest that they checked the stated scope against the stated SHA and report what they could not check.
- Record signatures in a ledger entry, not by editing this file (§0.5 rows are never edited).

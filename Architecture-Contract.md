# SignalGate Pulse Architectural Contract

**Baseline:** `test/sqlcipher-4.6.1-candidate` @ `afaa165a20bdcf12f17cfea16ba3fdb9613967ad` (SoT inspection date 2026-12-09). **Fact sources:** the SignalGate Pulse SoT (cited by row ID) and the Source-of-truth verification document. Rules use RFC 2119 keywords. Status values: COMPLIANT, NON-COMPLIANT, BLOCKED-ON-VERIFICATION.

> **SNAPSHOT NOTICE.** The rules, gap register and compliance statuses below were
> written against commit `afaa165a20bdcf12f17cfea16ba3fdb9613967ad` on
> `test/sqlcipher-4.6.1-candidate` and are not updated automatically. The rules (AC-xxx)
> are binding; the statuses (COMPLIANT / NON-COMPLIANT) are a snapshot. Current status
> is recorded by `PROJECT_LEDGER.md` entries and the "Changes since snapshot" section of
> `Source-Of-Truth.md`. The approved screening-failure policy is merged here as
> AC-PRN-006..008; `CONTRACT-CLAUSE-SECURITY-FAILURE.md` remains its source record.

## Document control

- **Corrections applied from the verification document:** S2 K-060 package is `com.signalgate.pulse.ui` and K-102 package is `com.signalgate.pulse` (the SoT says ABSENT); K-039 table row is malformed in the SoT.
- **Evidence caveat:** S1-001, S1-005 and S1-015 are audit observations, not proof from repository code, despite the `VERIFIED-BY-CODE` label. Declared code is treated as implementation evidence, not runtime proof; CI run 46930190184 covers debug build, JVM unit tests and lint only (S4, S12). Instrumented results (NV-003), merged manifests (NV-002), device behavior (NV-004) and root-level files (NV-008) are unverified.
- **Test-name evidence rule:** a rule is marked COMPLIANT on a test only when the test is a JVM unit test run by CI, or when the behavior is also shown in code rows; instrumented tests are listed but their results are BLOCKED (NV-003).

## 1. Principles

Security-first, least privilege, secure by default, fail closed, privacy by design, deterministic and testable, offline-first. Each principle is made binding by the PRN rules below. SoT fact: on screening failure the service emits SECURITY_FAILURE and the call rings through (SCR-011), so "fail closed" in this contract means *fail explicit and audited*, not *block the call*.

### Rules

**AC-PRN-001** — MUST: Any failure inside the screening decision path MUST produce an explicit SECURITY_FAILURE response and an audit record; it MUST NOT be swallowed silently.
- Rationale: A silent failure hides a broken control.
- Verification: Unit test (CallScreeningEngineSecurityFailureTest, ScreeningServiceEdgeExecutionTest)
- Owner layer: Domain/Platform
- Severity: Blocker

**AC-PRN-002** — MUST: Call decisions MUST be computed from on-device data only; no network call MAY occur on the decision path.
- Rationale: Offline-first; latency budget; privacy.
- Verification: Unit test + manual review of CallScreeningEngine imports (no OkHttp)
- Owner layer: Domain
- Severity: Blocker

**AC-PRN-003** — MUST: The decision matrix MUST be deterministic: identical inputs, source state and settings yield identical actions.
- Rationale: Reproducible audits.
- Verification: Unit test (CallScreeningEngineDecisionMatrixTest)
- Owner layer: Domain
- Severity: High

**AC-PRN-004** — MUST: Features MUST default to the most restrictive state (cleartext denied, backups excluded, exports off unless required).
- Rationale: Secure by default.
- Verification: Manifest lint + manual review
- Owner layer: Platform
- Severity: High

**AC-PRN-005** — MUST NOT: Personal data (phone numbers, contacts) MUST NOT be written to logs, analytics or clipboard in release builds.
- Rationale: Privacy by design.
- Verification: Custom lint/Konsist rule + log-capture instrumented test
- Owner layer: All layers
- Severity: Blocker

**AC-PRN-006** — MUST: Every screening failure MUST produce exactly one Telecom response before any audit, notification or haptic work, and that response MUST ring through.
- Rationale: A failure is unverified evidence; blocking on it could silence a legitimate call with no recourse.
- Verification: Unit tests (ScreeningServiceDeadlineTest, ScreeningServiceCallResponseMappingTest)
- Owner layer: Platform
- Severity: Blocker

**AC-PRN-007** — MUST: A screening failure MUST request an audit record and MUST NOT be reported as ALLOW or CLEAN_UNKNOWN.
- Rationale: A silent failure hides a broken control.
- Verification: Unit tests (CallScreeningEngineSecurityFailureTest, ScreeningServiceDeadlineTest, ScreeningDecisionConsequencesTest)
- Owner layer: Domain/Platform
- Severity: Blocker

**AC-PRN-008** — MUST NOT: A screening failure MUST NOT produce a review card, notification or haptic.
- Rationale: Failure is not a verdict on the caller and needs no user alert.
- Verification: Unit test (ScreeningDecisionConsequencesTest)
- Owner layer: Domain
- Severity: High

## 2. Threat model

### 2.1 Assets
- A1 Block/allow rules and source rows (`sources`, `unified_entries`: DBE-001, DBE-002).
- A2 Call log, pending review cards, sync history (DBE-003, DBE-005, DBE-006).
- A3 Database passphrase and Keystore key `SignalGateDatabaseKey` (SEC-003, SEC-016).
- A4 Contacts-derived allow list (SRC-002, M-010).
- A5 Decision integrity and Telecom response timing (SCR-005, SCR-012).
- A6 Release signing material (SEC-001, W-006).

### 2.2 Actors
Malicious caller; hostile or compromised upstream source (FTC mirror, FCC endpoint); on-path network attacker; malicious co-installed app; physical-access/ADB attacker; repository or CI attacker; curious user (shoulder-surf/screenshot).

### 2.3 Trust boundaries
- TB1 Telecom framework → `SignalGateCallScreeningService` (CMP-002, SCR-001).
- TB2 Internet → ReliableSourceManager (SEC-005, SEC-006).
- TB3 ContactsProvider → ContactsRepository (K-024).
- TB4 Other apps → exported MainActivity, receivers (CMP-001, CMP-003, CMP-005, N-010).
- TB5 App process → on-disk storage and backups (SEC-016).
- TB6 Developer/CI → release artifact (S4, SEC-001).

### 2.4 STRIDE
| Threat | Asset/boundary | Scenario | Current control (SoT) | Rules |
|---|---|---|---|---|
| Spoofing | TB2 | Fake FCC feed | HTTPS only; no artifact signature (SEC-005) | NET-005 |
| Spoofing | TB4 | App fires `signalgate://digest` | Single deep link (N-010) | CMP-004, UI-002 |
| Tampering | A1 | Poisoned FTC snapshot | ECDSA P-256 detached signature + trust anchor (SEC-005) | NET-005..007 |
| Tampering | A1 | Half-activated snapshot | Activation use case (K-056), test K-010 | SRC-006 |
| Repudiation | A5 | Decision with no trace | Audit persist, bounded (SCR-013) | SRC-008 |
| Information disclosure | A2 | Numbers in logcat | Debug/info logs include numbers (SEC-010) | PRN-005, OBS-001 |
| Information disclosure | A2 | Screenshot/recents | No FLAG_SECURE (SEC-012) | UI-003 |
| Information disclosure | A3 | Backup extraction | Backup exclusions (SEC-016) | DAT-007, DAT-008 |
| Denial of service | A5 | Oversized feed | Parser limits (K-109, K-121) | NET-008 |
| Denial of service | A5 | Slow decision | 3,500 ms deadline (SCR-005) | STC-003 |
| Elevation of privilege | TB4 | Exported receiver abuse | Permission-guarded, inert receiver (CMP-003, K-016) | CMP-002, CMP-003 |
| Elevation of privilege | TB6 | Unpinned action runs with secrets | Mixed pinning (W-002) | BLD-007, BLD-008 |

### 2.5 Abuse cases
| ID | Target | Abuse case | Rules |
|---|---|---|---|
| AB-01 | Screening pipeline | Malformed or blank handle forces a crash or silent allow | PRN-001, SRC-008 |
| AB-02 | Screening pipeline | Attacker times out the decision to bypass blocking | STC-003 |
| AB-03 | Screening pipeline | Stale Bloom filter hides a blocked number | SRC-002 |
| AB-04 | Manual rules | Injection through number string | NET-007 (SanitizationEngine K-028) |
| AB-05 | Contacts allow list | Mass import overrides blocks | THR-003 (K-128) |
| AB-06 | FTC | Rolled-back or replayed manifest | NET-006 |
| AB-07 | FCC | MITM or compromised mirror serves crafted CSV | NET-005, NET-008 |
| AB-08 | Any source | Disable-then-sync to re-enable activation | SRC-001, SRC-005 |
| AB-09 | Any source | Delete protected source to drop coverage | SRC-003 |

### 2.6 MASVS v2 / MASTG alignment
Controls are mapped per rule in Appendix B. MASTG alignment is stated at test-category level (local storage and logs, backups, Keystore use, network config, exported components and deep links, WebView absence, build hardening). Individual MASTG test IDs are BLOCKED-ON-VERIFICATION until pinned against the MASTG release the team adopts.

### Threat-model rules

**AC-THR-001** — MUST: A versioned threat model (assets, actors, trust boundaries, STRIDE, abuse cases) MUST live in the repository and be updated with every new trust boundary.
- Rationale: Threat model drives control selection.
- Verification: Manual review in PR template; CI check that the file changed when manifest/network config changed
- Owner layer: Architecture
- Severity: High

**AC-THR-002** — MUST: Every remotely fetched source MUST have a documented abuse case and a malformed-input test.
- Rationale: Remote data is the main injection path.
- Verification: Unit tests (SecureCsvParserLimitTest, SourceRecordValidatorTest, SourceSnapshotLimitTest)
- Owner layer: Data
- Severity: High

**AC-THR-003** — MUST: Each of the four sources (Manual, Contacts, FTC, FCC) MUST have a mutation-boundary or authenticity test.
- Rationale: Source poisoning/tampering.
- Verification: Unit tests
- Owner layer: Domain
- Severity: High

## 3. Layering and module boundaries

**AC-LAY-001** — MUST: Dependencies MUST point inward only: ui → logic → database/data → platform; ui MUST NOT reference DAOs or SQLCipher classes.
- Rationale: Keeps the control plane testable.
- Verification: Konsist/ArchUnit-style test + CI architecture-drift script
- Owner layer: All
- Severity: High

**AC-LAY-002** — SHOULD: Security-critical code (data.security, database, logic) SHOULD be split into separate Gradle modules with api/implementation boundaries.
- Rationale: Module boundaries are compiler-enforced.
- Verification: Gradle check: settings.gradle module list + dependency-analysis plugin
- Owner layer: Build
- Severity: Medium

**AC-LAY-003** — MUST: Declared package MUST equal the source-set directory path for every Kotlin file.
- Rationale: Tooling and visibility rules depend on it.
- Verification: detekt InvalidPackageDeclaration / ktlint package-name
- Owner layer: All
- Severity: Medium

**AC-LAY-004** — MUST: ktlint and detekt MUST run in CI with zero new findings.
- Rationale: Style and bug-pattern enforcement.
- Verification: CI gate: ktlintCheck, detekt
- Owner layer: Build
- Severity: High

**AC-LAY-005** — SHOULD: Types not used outside their package SHOULD be declared internal or private; public API SHOULD be explicit.
- Rationale: Smaller attack surface.
- Verification: Kotlin explicitApi/detekt rule; Konsist test
- Owner layer: All
- Severity: Medium

**AC-LAY-006** — MUST NOT: Code with zero production references MUST NOT remain in the main source set without a documented reason.
- Rationale: Dead code hides drift.
- Verification: Manual review of S13 list each release; compiler unused-symbol check
- Owner layer: All
- Severity: Medium

## 4. State and concurrency

**AC-STC-001** — MUST: UI state MUST be exposed by ViewModels as immutable data and mutated only through ViewModel functions.
- Rationale: Unidirectional data flow.
- Verification: Konsist test (state classes are val-only) + review
- Owner layer: UI
- Severity: Medium

**AC-STC-002** — MUST: Dispatchers MUST be injected, not hard-coded, in classes with background work.
- Rationale: Deterministic tests.
- Verification: detekt InjectDispatcher
- Owner layer: All
- Severity: Medium

**AC-STC-003** — MUST: The screening decision MUST run under a hard deadline and respond to Telecom before persistence.
- Rationale: Telecom timeout.
- Verification: Unit tests (ScreeningServiceDeadlineTest, TimingBudgetTest)
- Owner layer: Platform
- Severity: Blocker

**AC-STC-004** — MUST: Audit persistence MUST run NonCancellable with its own bound.
- Rationale: No lost audit rows.
- Verification: Unit test
- Owner layer: Platform
- Severity: High

**AC-STC-005** — MUST: CancellationException MUST be rethrown by workers and suspend wrappers.
- Rationale: Structured concurrency.
- Verification: Unit test + detekt
- Owner layer: Platform
- Severity: High

**AC-STC-006** — MUST NOT: Application.onCreate MUST NOT block the main thread on database initialization.
- Rationale: Startup budget and ANR risk.
- Verification: Instrumented StartupTimingTest + detekt RunBlocking rule
- Owner layer: Platform
- Severity: High

## 5. Data

**AC-DAT-001** — MUST: Room MUST export schemas for every version and commit them.
- Rationale: Migration review.
- Verification: Gradle check (schema dir diff) 
- Owner layer: Data
- Severity: High

**AC-DAT-002** — MUST NOT: Room MUST NOT use fallbackToDestructiveMigration.
- Rationale: Silent loss of the blocklist/audit data.
- Verification: detekt/grep Gradle check; MigrationTest
- Owner layer: Data
- Severity: Blocker

**AC-DAT-003** — MUST: Every migration MUST have a MigrationTestHelper test.
- Rationale: Upgrade safety.
- Verification: Instrumented test (MigrationTest)
- Owner layer: Data
- Severity: High

**AC-DAT-004** — MUST: The Room database MUST be encrypted with SQLCipher via SupportOpenHelperFactory.
- Rationale: Encryption at rest.
- Verification: Instrumented test (SqlCipherInstrumentedTest)
- Owner layer: Data
- Severity: Blocker

**AC-DAT-005** — MUST: The passphrase MUST be random, wrapped by an AndroidKeyStore AES-GCM key, and never stored in plaintext.
- Rationale: Key management.
- Verification: Unit/instrumented test (SecurityUtilsTest)
- Owner layer: Platform
- Severity: Blocker

**AC-DAT-006** — SHOULD: The Keystore key SHOULD be hardware-backed where available and its security level checked.
- Rationale: Key extraction resistance.
- Verification: Instrumented key-info test on device
- Owner layer: Platform
- Severity: Medium

**AC-DAT-007** — MUST: The database and secure prefs MUST be excluded from cloud backup and device transfer.
- Rationale: Prevents key/data leakage.
- Verification: Lint + XML config review
- Owner layer: Platform
- Severity: High

**AC-DAT-008** — SHOULD: android:allowBackup SHOULD be false.
- Rationale: Removes adb/other backup paths.
- Verification: Manifest lint
- Owner layer: Platform
- Severity: Medium

**AC-DAT-009** — MUST: User settings MUST be stored via SettingRepository keys declared in SettingKeys; no secrets outside the wrapped passphrase MAY use SharedPreferences.
- Rationale: Single audited store.
- Verification: Konsist test
- Owner layer: Data
- Severity: Medium

**AC-DAT-010** — MUST: Call log and sync history MUST have enforced retention windows.
- Rationale: Data minimization.
- Verification: Unit test on retention DAO usage
- Owner layer: Data
- Severity: Medium

## 6. Network

**AC-NET-001** — MUST NOT: Cleartext traffic MUST NOT be permitted.
- Rationale: TLS only.
- Verification: Lint + network_security_config review
- Owner layer: Platform
- Severity: Blocker

**AC-NET-002** — SHOULD: Connections to the owned FTC mirror SHOULD use certificate pinning or a documented decision not to.
- Rationale: Rogue-CA resistance.
- Verification: Manual review of network_security_config; unit test with MockWebServer
- Owner layer: Platform
- Severity: Medium

**AC-NET-003** — MUST: All OkHttp clients MUST set connect, read and call timeouts.
- Rationale: Availability.
- Verification: detekt/Konsist test
- Owner layer: Data
- Severity: Medium

**AC-NET-004** — MUST: Sync retries MUST use bounded exponential backoff.
- Rationale: Avoids hammering endpoints.
- Verification: Unit test (CommunitySyncWorkerTest)
- Owner layer: Platform
- Severity: Medium

**AC-NET-005** — MUST: Every remote artifact MUST be authenticated at application level (signature or equivalent) before activation.
- Rationale: TLS alone does not prove origin integrity.
- Verification: Unit test per source
- Owner layer: Data
- Severity: Blocker

**AC-NET-006** — MUST: Manifest age and future clock skew MUST be bounded.
- Rationale: Replay/rollback.
- Verification: Unit test (ArtifactAuthenticityVerifierTest)
- Owner layer: Data
- Severity: High

**AC-NET-007** — MUST: Every external record MUST pass SourceRecordValidator and every snapshot SnapshotSanityValidator before write.
- Rationale: Input validation at the boundary.
- Verification: Unit tests
- Owner layer: Data
- Severity: Blocker

**AC-NET-008** — SHOULD: JSON/CSV/XLSX parsers SHOULD enforce size, row and depth limits.
- Rationale: Decompression/parse bombs.
- Verification: Unit tests with oversize fixtures
- Owner layer: Data
- Severity: High

**AC-NET-009** — MUST: Endpoint availability and freshness behavior MUST be verified against live endpoints before release.
- Rationale: Fallback logic is untested against reality.
- Verification: Manual/controlled network run
- Owner layer: Release
- Severity: Medium

## 7. Components and manifest

**AC-CMP-001** — MUST: Components MUST be exported only when the platform requires it, and each exported component MUST be permission- or filter-guarded.
- Rationale: Reduces attack surface.
- Verification: Manifest lint + manual manifest review
- Owner layer: Platform
- Severity: Blocker

**AC-CMP-002** — MUST NOT: Components documented as intentionally inert MUST NOT stay registered and exported.
- Rationale: Unused entry points.
- Verification: Manual review; lint
- Owner layer: Platform
- Severity: Medium

**AC-CMP-003** — SHOULD: Receivers that only handle system broadcasts SHOULD be android:exported="false".
- Rationale: Smaller surface.
- Verification: Manifest review
- Owner layer: Platform
- Severity: Medium

**AC-CMP-004** — MUST: Deep links MUST be allowlisted, argument-free or validated, and tested.
- Rationale: Intent injection.
- Verification: Unit test (NavGraphRoutePolicyTest); instrumented intent test
- Owner layer: UI
- Severity: High

**AC-CMP-005** — MUST: Each requested permission MUST have a recorded purpose, and runtime requests MUST show rationale before the system dialog.
- Rationale: Least privilege.
- Verification: Manual review of permission register; instrumented UI test
- Owner layer: Platform/UI
- Severity: High

**AC-CMP-006** — MUST: PendingIntents MUST set FLAG_IMMUTABLE unless mutability is justified and explicit intents are used.
- Rationale: Intent hijack.
- Verification: Lint (PendingIntentMutability) + review
- Owner layer: Platform
- Severity: High

**AC-CMP-007** — MUST: Background sync MUST use WorkManager unique work with network constraints. Periodic sync MUST also keep the not-low-battery constraint unless the user turns on the low-battery sync setting; the one-time startup catch-up may use the network constraint only.
- Rationale: Platform fit.
- Verification: Unit test; manifest review
- Owner layer: Platform
- Severity: Medium

**AC-CMP-008** — MUST NOT: Foreground services MUST NOT be used without a declared type and rationale.
- Rationale: Android 14+ rules.
- Verification: Manifest lint
- Owner layer: Platform
- Severity: Medium

**AC-CMP-009** — MUST: Notification channels MUST be created through NotificationChannelManager, and notifications MUST NOT reveal the number on the lock screen.
- Rationale: Privacy.
- Verification: Unit test (NotificationPrivacyTest)
- Owner layer: UI
- Severity: High

**AC-CMP-010** — MUST: The release variant MUST resolve to debuggable=false in the merged manifest.
- Rationale: Prevents debugger attach.
- Verification: Gradle check on merged release manifest
- Owner layer: Build
- Severity: Blocker

## 8. Source lifecycle and screening

**AC-SRC-001** — MUST: isEnabled MUST be applied in the SQL predicate of every lookup that can produce a decision.
- Rationale: Disabled source must not decide.
- Verification: Instrumented/unit test (ReliableSourceManagerDisabledSourceTest, DecisionMatrixRepositoryTest)
- Owner layer: Data
- Severity: Blocker

**AC-SRC-002** — MUST: Room MUST be authoritative; Bloom MAY only skip Room on a negative result.
- Rationale: No false negatives from stale Bloom.
- Verification: Instrumented tests (BloomAuthoritativeDecisionTest, BloomPostCommitOrderingTest)
- Owner layer: Data
- Severity: Blocker

**AC-SRC-003** — MUST: Federal and seeded source rows MUST be protected from deletion; deletion MUST use a conditional DAO delete.
- Rationale: Control-plane integrity.
- Verification: Unit test (DataSourceRepositoryDeletionTest)
- Owner layer: Data
- Severity: High

**AC-SRC-004** — MUST: Deleting a source MUST cascade to its entries and sync history.
- Rationale: No orphans.
- Verification: Instrumented test (SourceDeletionCascadeTest)
- Owner layer: Data
- Severity: High

**AC-SRC-005** — MUST: Sync of a disabled source MUST fail before any fetch.
- Rationale: Disabled means inert.
- Verification: Unit test (ReliableSourceManagerSyncStateTest)
- Owner layer: Domain
- Severity: High

**AC-SRC-006** — MUST: Activating a source snapshot MUST be one atomic transaction.
- Rationale: No half-loaded sources.
- Verification: Instrumented test (SourceActivationTransactionTest)
- Owner layer: Data
- Severity: Blocker

**AC-SRC-007** — MUST: Match ordering MUST be deterministic: priority descending, entry ID ascending.
- Rationale: Auditability.
- Verification: Instrumented/unit test
- Owner layer: Data
- Severity: Medium

**AC-SRC-008** — MUST: Each decision MUST be audit-persisted or a failure logged; persistence failure MUST NOT trigger a second Telecom response.
- Rationale: Single response contract.
- Verification: Unit test (ScreeningServiceEdgeExecutionTest)
- Owner layer: Platform
- Severity: High

**AC-SRC-009** — MUST NOT: The codebase MUST NOT contain a second decision engine that is not on the live path.
- Rationale: Divergent logic.
- Verification: Manual review; unused-code check
- Owner layer: Domain
- Severity: Medium

**AC-SRC-010** — MUST NOT: Deprecated repositories MUST NOT remain bound in DI once a replacement exists.
- Rationale: Two write paths.
- Verification: Manual review
- Owner layer: Data
- Severity: Medium

**AC-SRC-011** — MUST: Startup MUST NOT treat required-source seeding as complete when it timed out.
- Rationale: Missing rows change decisions.
- Verification: Instrumented test + unit test of timeout path
- Owner layer: Platform/Data
- Severity: High

**AC-SRC-012** — MUST: Gray-zone heuristics MUST fall back to a documented default mode when the setting cannot be read.
- Rationale: Deterministic fallback.
- Verification: Unit test
- Owner layer: Domain
- Severity: Medium

## 9. Dependency injection (Koin)

**AC-DI-001** — MUST: A Koin module-verification test MUST cover every module and run in CI.
- Rationale: Missing bindings crash at runtime.
- Verification: Unit test (KoinModuleTest)
- Owner layer: DI
- Severity: High

**AC-DI-002** — MUST NOT: Service-locator calls (get/inject/KoinComponent) MUST NOT appear outside the composition root and platform entry points.
- Rationale: Hidden dependencies.
- Verification: Konsist/detekt rule
- Owner layer: DI
- Severity: Medium

## 10. UI

**AC-UI-001** — SHOULD: Routes SHOULD be typed objects rather than string constants.
- Rationale: Compile-time route safety.
- Verification: Unit test (NavGraphRoutePolicyTest)
- Owner layer: UI
- Severity: Medium

**AC-UI-002** — MUST: Only the routes registered in NavGraph MAY be reachable; the only deep link is signalgate://digest.
- Rationale: Closed navigation set.
- Verification: Unit test
- Owner layer: UI
- Severity: High

**AC-UI-003** — MUST: Screens that show phone numbers, call log or digest MUST set FLAG_SECURE (or document an exception).
- Rationale: Screenshots/recents leakage.
- Verification: Instrumented UI test + grep gate
- Approved exception: debug builds may omit FLAG_SECURE for design screenshots and recordings only when using synthetic/non-production data; release and release-like builds MUST retain FLAG_SECURE.
- Owner layer: UI
- Severity: High

**AC-UI-004** — MUST: Interactive elements MUST have content descriptions and 48 dp targets.
- Rationale: Accessibility.
- Verification: Android Lint + Compose accessibility tests
- Owner layer: UI
- Severity: Medium

**AC-UI-005** — MUST: UI state needed after process death MUST be restored from persistent state.
- Rationale: Onboarding/EULA integrity.
- Verification: Instrumented test
- Owner layer: UI
- Severity: Medium

**AC-UI-006** — MUST: Debug-only screens (log viewer) MUST be unreachable in release builds.
- Rationale: Log disclosure.
- Verification: Instrumented release-variant test
- Owner layer: UI
- Severity: High

**AC-UI-007** — SHOULD: Compose stability/metrics gate SHOULD stay in CI.
- Rationale: Recomposition cost.
- Verification: CI gate: compose metrics
- Owner layer: Build
- Severity: Medium

## 11. Build and supply chain

**AC-BLD-001** — MUST: Dependency versions MUST come from a version catalog.
- Rationale: Single source.
- Verification: Gradle check (libs.versions.toml exists, no literals)
- Owner layer: Build
- Severity: Medium

**AC-BLD-002** — MUST: Dependency locking and verification-metadata.xml MUST be committed and enforced.
- Rationale: Supply-chain integrity.
- Verification: Gradle --write-verification-metadata check; CI gate
- Owner layer: Build
- Severity: High

**AC-BLD-003** — MUST: CI MUST publish the resolved dependency graph for each build.
- Rationale: Visibility into transitive risk.
- Verification: CI gate: :app:dependencies artifact
- Owner layer: Build
- Severity: Medium

**AC-BLD-004** — MUST: Release MUST be minified with R8 (full mode) and resource shrinking.
- Rationale: Obfuscation/size.
- Verification: Gradle check on gradle.properties and release build type
- Owner layer: Build
- Severity: Medium

**AC-BLD-005** — MUST NOT: Release signing MUST NOT fall back to debug keys.
- Rationale: Key hygiene.
- Verification: Gradle check + CI review
- Owner layer: Build
- Severity: Blocker

**AC-BLD-006** — MUST NOT: Keystores MUST NOT be committed to the repository.
- Rationale: Key hygiene.
- Verification: Gitleaks + file-pattern gate
- Owner layer: Build
- Severity: High

**AC-BLD-007** — MUST: All third-party actions MUST be pinned to a full commit SHA.
- Rationale: Action hijack.
- Verification: CI gate (pinact or equivalent)
- Owner layer: Build
- Severity: High

**AC-BLD-008** — MUST: Workflows MUST declare least-privilege GITHUB_TOKEN permissions.
- Rationale: Token abuse.
- Verification: Manual review + CI lint (zizmor/actionlint)
- Owner layer: Build
- Severity: High

**AC-BLD-009** — MUST: Protected branches MUST require reviews and the required checks.
- Rationale: Prevents unreviewed code.
- Verification: GitHub ruleset audit
- Owner layer: Build
- Severity: High

**AC-BLD-010** — MUST: Dependency vulnerability scanning and secret scanning MUST run on every PR.
- Rationale: Known CVEs and leaks.
- Verification: CI gates (OWASP Dependency-Check, Gitleaks)
- Owner layer: Build
- Severity: High

**AC-BLD-011** — SHOULD: Dependabot or Renovate SHOULD be enabled.
- Rationale: Patch cadence.
- Verification: Config file present
- Owner layer: Build
- Severity: Medium

**AC-BLD-012** — SHOULD: An SBOM SHOULD be produced per release.
- Rationale: Inventory.
- Verification: CI artifact check
- Owner layer: Build
- Severity: Medium

**AC-BLD-013** — SHOULD: Release builds SHOULD be reproducible.
- Rationale: Provenance.
- Verification: Two-build hash comparison
- Owner layer: Build
- Severity: Medium

**AC-BLD-014** — MUST NOT: Unmanaged binary dependencies MUST NOT be pulled from local jar trees.
- Rationale: Unaudited code.
- Verification: Gradle check on fileTree usage
- Owner layer: Build
- Severity: Medium

## 12. Quality gates

**AC-QG-001** — MUST: Debug build, JVM unit tests and Android Lint MUST pass on every PR.
- Rationale: Baseline gate.
- Verification: CI gate
- Owner layer: Build
- Severity: Blocker

**AC-QG-002** — MUST: Lint warnings MUST be treated as errors with a baseline reviewed per release.
- Rationale: Prevents warning drift.
- Verification: Gradle lint config check
- Owner layer: Build
- Severity: Medium

**AC-QG-003** — MUST: Instrumented and migration tests MUST run in CI on every PR to protected branches with results retained.
- Rationale: Runtime proof.
- Verification: CI gate: connectedPulseDebugAndroidTest
- Owner layer: Build
- Severity: High

**AC-QG-004** — MUST: Line/branch coverage thresholds MUST be enforced for data.security, logic and database.
- Rationale: Regression safety.
- Verification: CI gate (JaCoCo verification)
- Owner layer: Build
- Severity: Medium

**AC-QG-005** — SHOULD: Mutation testing SHOULD cover the screening pipeline.
- Rationale: Test strength.
- Verification: CI gate (PIT)
- Owner layer: Build
- Severity: Medium

**AC-QG-006** — MUST: A dependency-analysis check MUST fail on unused/misdeclared dependencies.
- Rationale: Surface reduction.
- Verification: Gradle plugin check
- Owner layer: Build
- Severity: Medium

**AC-QG-007** — SHOULD: Macrobenchmark baselines and startup budgets SHOULD gate PRs.
- Rationale: Performance regressions.
- Verification: CI gate
- Owner layer: Build
- Severity: Medium

**AC-QG-008** — MUST: Architecture-drift, ledger and test-integrity scripts MUST run on every PR.
- Rationale: Existing control.
- Verification: CI gate
- Owner layer: Build
- Severity: Medium

## 13. Observability and privacy

**AC-OBS-001** — MUST: Release logging MUST forward WARN and above only.
- Rationale: Log hygiene.
- Verification: Unit test (AppDiagnosticsTreeTest)
- Owner layer: Platform
- Severity: High

**AC-OBS-002** — MUST NOT: The in-app diagnostics buffer MUST NOT exist in release builds.
- Rationale: Log disclosure.
- Verification: Gradle/source-set check
- Owner layer: Platform
- Severity: Medium

**AC-OBS-003** — MUST: Crash reporting or telemetry MUST be opt-in, PII-redacted and documented.
- Rationale: Privacy.
- Verification: Dependency allowlist gate + review
- Owner layer: Platform
- Severity: High

**AC-OBS-004** — MUST: Retention periods for logs, call log and sync history MUST be documented and enforced.
- Rationale: Data minimization.
- Verification: Unit test
- Owner layer: Data
- Severity: Medium

## 14. Release and incident readiness

**AC-REL-001** — SHOULD: Play Integrity SHOULD be evaluated for server-side or sensitive paths.
- Rationale: Tamper signal.
- Verification: Design review
- Owner layer: Release
- Severity: Medium

**AC-REL-002** — MUST: Releases MUST use staged rollout with a halt criterion.
- Rationale: Limit blast radius.
- Verification: Release checklist review
- Owner layer: Release
- Severity: High

**AC-REL-003** — MUST: A kill-switch MUST exist to disable remote sources and heuristics without a release.
- Rationale: Incident response.
- Verification: Manual test + review
- Owner layer: Release
- Severity: High

**AC-REL-004** — MUST: A vulnerability-disclosure policy MUST be published.
- Rationale: Reporting channel.
- Verification: File-exists CI check
- Owner layer: Release
- Severity: Medium

**AC-REL-005** — MUST: A documented rollback path MUST exist for app and schema versions.
- Rationale: Recovery.
- Verification: Manual review; migration test
- Owner layer: Release
- Severity: High

## Appendix A. Gap register

Totals: 104 rules; 45 COMPLIANT, 27 NON-COMPLIANT, 32 BLOCKED-ON-VERIFICATION. Statements are factual; no remediation is given here.

| Rule | Status | Evidence IDs |
|---|---|---|
| AC-PRN-001 | COMPLIANT | SCR-002, SCR-004, K-120, K-103 |
| AC-PRN-002 | COMPLIANT | SCR-006..SCR-010, DEP-008 scope (ReliableSourceManager only) |
| AC-PRN-003 | COMPLIANT | K-119, K-009, SCR-008 |
| AC-PRN-004 | COMPLIANT | S6 application attributes, SEC-007 |
| AC-PRN-005 | NON-COMPLIANT | SEC-010, SEC-011 |
| AC-PRN-006 | COMPLIANT | SCR-002, SCR-004, SCR-005 |
| AC-PRN-007 | COMPLIANT | SCR-002, SCR-004, SCR-005 |
| AC-PRN-008 | COMPLIANT | SCR-002, SCR-004, K-120 |
| AC-THR-001 | BLOCKED-ON-VERIFICATION | S15 (nested docs only); NV-008, NV-012 |
| AC-THR-002 | COMPLIANT | K-109, K-111, K-121, K-032 |
| AC-THR-003 | COMPLIANT | K-105, K-128, K-129, K-114, K-123 |
| AC-LAY-001 | BLOCKED-ON-VERIFICATION | S2 layer column; W-006 (script content not inspected); no Konsist/ArchUnit in DEP-001..047 |
| AC-LAY-002 | NON-COMPLIANT | S1-008 (single :app module) |
| AC-LAY-003 | COMPLIANT | S2 K-060, K-102 (corrected per verification doc to com.signalgate.pulse.ui / com.signalgate.pulse) |
| AC-LAY-004 | NON-COMPLIANT | S3.1 P-001..P-004; S4 W-006 steps |
| AC-LAY-005 | BLOCKED-ON-VERIFICATION | No visibility inventory in S2 |
| AC-LAY-006 | NON-COMPLIANT | DC-001..DC-005 |
| AC-STC-001 | BLOCKED-ON-VERIFICATION | K-069, K-071, K-089 exist; immutability not inventoried |
| AC-STC-002 | BLOCKED-ON-VERIFICATION | No dispatcher inventory in SoT |
| AC-STC-003 | COMPLIANT | SCR-005 (3,500 ms), SCR-012, K-102, K-104 |
| AC-STC-004 | COMPLIANT | SCR-013 (2,000 ms) |
| AC-STC-005 | COMPLIANT | WK-007, K-139; service catch-all SCR-004 not shown to rethrow |
| AC-STC-006 | NON-COMPLIANT | K-003, D-004, MainApplication.kt:163-198 |
| AC-DAT-001 | COMPLIANT | S7.2 (exportSchema=true; 1–4.json) |
| AC-DAT-002 | BLOCKED-ON-VERIFICATION | No grep result recorded; MIGRATION_1_2..3_4 declared (S7.2) |
| AC-DAT-003 | BLOCKED-ON-VERIFICATION | K-004; NV-003 |
| AC-DAT-004 | COMPLIANT | SEC-004, DBE-001..006, K-006, DEP-013 (runtime: NV-005) |
| AC-DAT-005 | COMPLIANT | SEC-003, K-131, K-011 |
| AC-DAT-006 | BLOCKED-ON-VERIFICATION | NV-005 |
| AC-DAT-007 | COMPLIANT | SEC-016, S6 backup/data-extraction rules |
| AC-DAT-008 | NON-COMPLIANT | S6 (allowBackup=true) |
| AC-DAT-009 | COMPLIANT | K-042, K-043, S10.3 SET-001..011, SEC-003 |
| AC-DAT-010 | BLOCKED-ON-VERIFICATION | DAO-003, DAO-005 provide retention ops; policy values not recorded |
| AC-NET-001 | COMPLIANT | S6 network config, SEC-007 |
| AC-NET-002 | NON-COMPLIANT | SEC-007 (no CertificatePinner; system CAs) |
| AC-NET-003 | COMPLIANT | SEC-006 (10 s connect, 60 s read) |
| AC-NET-004 | COMPLIANT | WK-005, K-139 |
| AC-NET-005 | NON-COMPLIANT | SEC-005 (FTC signed; FCC HTTPS only) |
| AC-NET-006 | COMPLIANT | SEC-005, K-105 |
| AC-NET-007 | COMPLIANT | K-030, K-032, K-110, K-111, K-109 |
| AC-NET-008 | COMPLIANT | K-029, K-109, K-121 (FTC JSON limits not itemized) |
| AC-NET-009 | BLOCKED-ON-VERIFICATION | NV-006 |
| AC-CMP-001 | COMPLIANT | CMP-001, CMP-002 (BIND_SCREENING_SERVICE), CMP-004 |
| AC-CMP-002 | NON-COMPLIANT | K-016, CMP-003 |
| AC-CMP-003 | NON-COMPLIANT | CMP-005 (exported=true) |
| AC-CMP-004 | BLOCKED-ON-VERIFICATION | N-010, K-132; MainActivity intent handling not inventoried |
| AC-CMP-005 | BLOCKED-ON-VERIFICATION | M-001..M-011; SEC-015; NV-010 |
| AC-CMP-006 | BLOCKED-ON-VERIFICATION | K-012/K-017 not inventoried for flags |
| AC-CMP-007 | COMPLIANT | WK-001..WK-006, WK-008 |
| AC-CMP-008 | COMPLIANT | WK-009 (none used) |
| AC-CMP-009 | BLOCKED-ON-VERIFICATION | NTF-001..003 (channels present); K-100 content not recorded |
| AC-CMP-010 | BLOCKED-ON-VERIFICATION | S6 (release does not set it); NV-011, NV-002 |
| AC-SRC-001 | COMPLIANT | SCR-008, SCR-009, K-122, K-009 |
| AC-SRC-002 | COMPLIANT | SCR-007, K-007, K-008 (run results: NV-003) |
| AC-SRC-003 | COMPLIANT | SRC-001..SRC-004, K-114, K-115, K-136 |
| AC-SRC-004 | COMPLIANT | DBE-002, DBE-005, K-005 (run results: NV-003) |
| AC-SRC-005 | COMPLIANT | SCR-015, K-126 |
| AC-SRC-006 | BLOCKED-ON-VERIFICATION | K-010, K-056; NV-003 |
| AC-SRC-007 | COMPLIANT | SCR-008, K-009 |
| AC-SRC-008 | COMPLIANT | SCR-013, K-103 |
| AC-SRC-009 | NON-COMPLIANT | DC-005 (PrecedenceEngine.evaluateIncomingCall unreferenced) |
| AC-SRC-010 | NON-COMPLIANT | K-038, DI-002 |
| AC-SRC-011 | NON-COMPLIANT | D-004, K-033, K-112, MainApplication.kt:163-198 |
| AC-SRC-012 | COMPLIANT | SCR-010 (BALANCED), SET-009 |
| AC-DI-001 | COMPLIANT | K-117, DI-001..DI-006 |
| AC-DI-002 | BLOCKED-ON-VERIFICATION | SCR-003 resolves dependencies in service; K-046; no grep recorded |
| AC-UI-001 | NON-COMPLIANT | N-001..N-010, DEP-030 (navigation-compose 2.7.7, string routes) |
| AC-UI-002 | COMPLIANT | N-010, S5 reachability, K-132 |
| AC-UI-003 | NON-COMPLIANT | SEC-012 |
| AC-UI-004 | BLOCKED-ON-VERIFICATION | No accessibility evidence in SoT |
| AC-UI-005 | BLOCKED-ON-VERIFICATION | K-072 persists onboarding; no process-death test (K-001 covers back stack only) |
| AC-UI-006 | BLOCKED-ON-VERIFICATION | N-007, K-083, SEC-011; K-047 is debug-only |
| AC-UI-007 | COMPLIANT | W-005, W-006 |
| AC-BLD-001 | NON-COMPLIANT | S3.2, DEP-R-003 |
| AC-BLD-002 | NON-COMPLIANT | DEP-R-003, DEP-R-004 (under android/) |
| AC-BLD-003 | NON-COMPLIANT | DEP-R-001, DEP-R-005, NV-001 |
| AC-BLD-004 | BLOCKED-ON-VERIFICATION | S1-027, S1-028 (full-mode flag not recorded) |
| AC-BLD-005 | COMPLIANT | SEC-001 |
| AC-BLD-006 | NON-COMPLIANT | SEC-002 (debug.keystore in tree) |
| AC-BLD-007 | NON-COMPLIANT | W-002 (tags: checkout@v4, upload-sarif@v3, upload-artifact@v4); others SHA-pinned |
| AC-BLD-008 | BLOCKED-ON-VERIFICATION | S4 does not record permissions blocks |
| AC-BLD-009 | BLOCKED-ON-VERIFICATION | NV-007 |
| AC-BLD-010 | COMPLIANT | W-002, W-008 (branch filter: consumer-v1) |
| AC-BLD-011 | BLOCKED-ON-VERIFICATION | No config recorded in S4/S15 |
| AC-BLD-012 | NON-COMPLIANT | No SBOM step in W-001..W-011 |
| AC-BLD-013 | BLOCKED-ON-VERIFICATION | NV-001 |
| AC-BLD-014 | NON-COMPLIANT | DEP-003 (fileTree libs/*.jar declared; contents not recorded) |
| AC-QG-001 | COMPLIANT | S4 run 46930190184; W-006, W-011 |
| AC-QG-002 | BLOCKED-ON-VERIFICATION | lint options not recorded |
| AC-QG-003 | BLOCKED-ON-VERIFICATION | W-007 (consumer-v1 only), NV-003 |
| AC-QG-004 | NON-COMPLIANT | No coverage step in S4 |
| AC-QG-005 | NON-COMPLIANT | No mutation step in S4; no PIT in S3 |
| AC-QG-006 | NON-COMPLIANT | S3.1 (no plugin) |
| AC-QG-007 | NON-COMPLIANT | S3.2 (no macrobenchmark); K-003 is a guard test only |
| AC-QG-008 | COMPLIANT | W-006, W-011 |
| AC-OBS-001 | COMPLIANT | SEC-010, K-118 |
| AC-OBS-002 | COMPLIANT | K-047 (debug-only buffer); S6 UI route risk covered by UI-006 |
| AC-OBS-003 | COMPLIANT | S3.2 (no crash/analytics SDK declared) |
| AC-OBS-004 | BLOCKED-ON-VERIFICATION | DAO-003, DAO-005; values not recorded |
| AC-REL-001 | NON-COMPLIANT | SEC-014 |
| AC-REL-002 | BLOCKED-ON-VERIFICATION | W-006 release job only assembles |
| AC-REL-003 | BLOCKED-ON-VERIFICATION | Per-source enable toggles only (SRC-003, SRC-004) |
| AC-REL-004 | BLOCKED-ON-VERIFICATION | NV-008, NV-012 |
| AC-REL-005 | BLOCKED-ON-VERIFICATION | No downgrade evidence; S7.2 forward migrations only |

## Appendix B. Traceability matrix

| Rule | MASVS v2 control | Verification | CI gate |
|---|---|---|---|
| AC-PRN-001 | MASVS-CODE-4 | Unit test (CallScreeningEngineSecurityFailureTest, ScreeningServiceEdgeExecutionTest) | pulse-ci: testPulseDebugUnitTest |
| AC-PRN-002 | MASVS-PRIVACY-1 | Unit test + manual review of CallScreeningEngine imports (no OkHttp) | pulse-ci: unit tests |
| AC-PRN-003 | MASVS-CODE-4 | Unit test (CallScreeningEngineDecisionMatrixTest) | pulse-ci: unit tests |
| AC-PRN-004 | MASVS-PLATFORM-1 | Manifest lint + manual review | pulse-ci: lintPulseDebug |
| AC-PRN-005 | MASVS-STORAGE-2 / MASVS-PRIVACY-1 | Custom lint/Konsist rule + log-capture instrumented test | none today |
| AC-PRN-006 | MASVS-CODE-4 | Unit tests (ScreeningServiceDeadlineTest, ScreeningServiceCallResponseMappingTest) | pulse-ci: unit tests |
| AC-PRN-007 | MASVS-CODE-4 | Unit tests (CallScreeningEngineSecurityFailureTest, ScreeningServiceDeadlineTest, ScreeningDecisionConsequencesTest) | pulse-ci: unit tests |
| AC-PRN-008 | MASVS-CODE-4 | Unit test (ScreeningDecisionConsequencesTest) | pulse-ci: unit tests |
| AC-THR-001 | MASVS-ARCH (informative) | Manual review in PR template; CI check that the file changed when manifest/network config changed | none today |
| AC-THR-002 | MASVS-CODE-4 | Unit tests (SecureCsvParserLimitTest, SourceRecordValidatorTest, SourceSnapshotLimitTest) | pulse-ci: unit tests |
| AC-THR-003 | MASVS-CODE-4 | Unit tests | pulse-ci: unit tests |
| AC-LAY-001 | MASVS-CODE-4 | Konsist/ArchUnit-style test + CI architecture-drift script | pulse-ci: architecture drift |
| AC-LAY-002 | MASVS-CODE-4 | Gradle check: settings.gradle module list + dependency-analysis plugin | none today |
| AC-LAY-003 | MASVS-CODE-4 | detekt InvalidPackageDeclaration / ktlint package-name | none today |
| AC-LAY-004 | MASVS-CODE-4 | CI gate: ktlintCheck, detekt | none today |
| AC-LAY-005 | MASVS-CODE-4 | Kotlin explicitApi/detekt rule; Konsist test | none today |
| AC-LAY-006 | MASVS-CODE-4 | Manual review of S13 list each release; compiler unused-symbol check | none today |
| AC-STC-001 | MASVS-CODE-4 | Konsist test (state classes are val-only) + review | none today |
| AC-STC-002 | MASVS-CODE-4 | detekt InjectDispatcher | none today |
| AC-STC-003 | MASVS-CODE-4 | Unit tests (ScreeningServiceDeadlineTest, TimingBudgetTest) | pulse-ci: unit tests |
| AC-STC-004 | MASVS-CODE-4 | Unit test | pulse-ci: unit tests |
| AC-STC-005 | MASVS-CODE-4 | Unit test + detekt | pulse-ci: unit tests |
| AC-STC-006 | MASVS-CODE-4 | Instrumented StartupTimingTest + detekt RunBlocking rule | pulse-instrumented-tests |
| AC-DAT-001 | MASVS-STORAGE-1 | Gradle check (schema dir diff)  | generate-room-schema / pulse-ci |
| AC-DAT-002 | MASVS-STORAGE-1 | detekt/grep Gradle check; MigrationTest | none today |
| AC-DAT-003 | MASVS-STORAGE-1 | Instrumented test (MigrationTest) | pulse-instrumented-tests |
| AC-DAT-004 | MASVS-STORAGE-1 / CRYPTO-1 | Instrumented test (SqlCipherInstrumentedTest) | sqlcipher-461-instrumented |
| AC-DAT-005 | MASVS-CRYPTO-2 | Unit/instrumented test (SecurityUtilsTest) | pulse-ci: unit tests |
| AC-DAT-006 | MASVS-CRYPTO-2 | Instrumented key-info test on device | none today |
| AC-DAT-007 | MASVS-STORAGE-1 | Lint + XML config review | pulse-ci: lintPulseDebug |
| AC-DAT-008 | MASVS-STORAGE-1 | Manifest lint | pulse-ci: lintPulseDebug |
| AC-DAT-009 | MASVS-STORAGE-1 | Konsist test | none today |
| AC-DAT-010 | MASVS-PRIVACY-3 | Unit test on retention DAO usage | pulse-ci: unit tests |
| AC-NET-001 | MASVS-NETWORK-1 | Lint + network_security_config review | pulse-ci: lintPulseDebug |
| AC-NET-002 | MASVS-NETWORK-2 | Manual review of network_security_config; unit test with MockWebServer | none today |
| AC-NET-003 | MASVS-NETWORK-1 | detekt/Konsist test | none today |
| AC-NET-004 | MASVS-NETWORK-1 | Unit test (CommunitySyncWorkerTest) | pulse-ci: unit tests |
| AC-NET-005 | MASVS-NETWORK-1 / CODE-4 | Unit test per source | pulse-ci: unit tests |
| AC-NET-006 | MASVS-NETWORK-1 | Unit test (ArtifactAuthenticityVerifierTest) | pulse-ci: unit tests |
| AC-NET-007 | MASVS-CODE-4 | Unit tests | pulse-ci: unit tests |
| AC-NET-008 | MASVS-CODE-4 | Unit tests with oversize fixtures | pulse-ci: unit tests |
| AC-NET-009 | MASVS-NETWORK-1 | Manual/controlled network run | none today |
| AC-CMP-001 | MASVS-PLATFORM-1 | Manifest lint + manual manifest review | pulse-ci: lintPulseDebug |
| AC-CMP-002 | MASVS-PLATFORM-1 | Manual review; lint | none today |
| AC-CMP-003 | MASVS-PLATFORM-1 | Manifest review | none today |
| AC-CMP-004 | MASVS-PLATFORM-1 | Unit test (NavGraphRoutePolicyTest); instrumented intent test | pulse-ci: unit tests |
| AC-CMP-005 | MASVS-PLATFORM-1 / PRIVACY-1 | Manual review of permission register; instrumented UI test | none today |
| AC-CMP-006 | MASVS-PLATFORM-1 | Lint (PendingIntentMutability) + review | pulse-ci: lintPulseDebug |
| AC-CMP-007 | MASVS-PLATFORM-2 | Unit test; manifest review | pulse-ci: unit tests |
| AC-CMP-008 | MASVS-PLATFORM-1 | Manifest lint | pulse-ci: lintPulseDebug |
| AC-CMP-009 | MASVS-PRIVACY-1 | Unit test (NotificationPrivacyTest) | pulse-ci: unit tests |
| AC-CMP-010 | MASVS-RESILIENCE-2 | Gradle check on merged release manifest | none today |
| AC-SRC-001 | MASVS-CODE-4 | Instrumented/unit test (ReliableSourceManagerDisabledSourceTest, DecisionMatrixRepositoryTest) | pulse-ci: unit tests |
| AC-SRC-002 | MASVS-CODE-4 | Instrumented tests (BloomAuthoritativeDecisionTest, BloomPostCommitOrderingTest) | pulse-instrumented-tests |
| AC-SRC-003 | MASVS-CODE-4 | Unit test (DataSourceRepositoryDeletionTest) | pulse-ci: unit tests |
| AC-SRC-004 | MASVS-CODE-4 | Instrumented test (SourceDeletionCascadeTest) | pulse-instrumented-tests |
| AC-SRC-005 | MASVS-CODE-4 | Unit test (ReliableSourceManagerSyncStateTest) | pulse-ci: unit tests |
| AC-SRC-006 | MASVS-CODE-4 | Instrumented test (SourceActivationTransactionTest) | pulse-instrumented-tests |
| AC-SRC-007 | MASVS-CODE-4 | Instrumented/unit test | pulse-ci: unit tests |
| AC-SRC-008 | MASVS-CODE-4 | Unit test (ScreeningServiceEdgeExecutionTest) | pulse-ci: unit tests |
| AC-SRC-009 | MASVS-CODE-4 | Manual review; unused-code check | none today |
| AC-SRC-010 | MASVS-CODE-4 | Manual review | none today |
| AC-SRC-011 | MASVS-CODE-4 | Instrumented test + unit test of timeout path | pulse-instrumented-tests |
| AC-SRC-012 | MASVS-CODE-4 | Unit test | pulse-ci: unit tests |
| AC-DI-001 | MASVS-CODE-4 | Unit test (KoinModuleTest) | pulse-ci: unit tests |
| AC-DI-002 | MASVS-CODE-4 | Konsist/detekt rule | none today |
| AC-UI-001 | MASVS-CODE-4 | Unit test (NavGraphRoutePolicyTest) | pulse-ci: unit tests |
| AC-UI-002 | MASVS-PLATFORM-1 | Unit test | pulse-ci: unit tests |
| AC-UI-003 | MASVS-PLATFORM-3 | Instrumented UI test + grep gate | none today |
| AC-UI-004 | MASVS-PLATFORM-3 | Android Lint + Compose accessibility tests | none today |
| AC-UI-005 | MASVS-PLATFORM-3 | Instrumented test | pulse-instrumented-tests |
| AC-UI-006 | MASVS-STORAGE-2 | Instrumented release-variant test | none today |
| AC-UI-007 | MASVS-CODE-4 | CI gate: compose metrics | pulse-ci: compose metrics |
| AC-BLD-001 | MASVS-CODE-3 | Gradle check (libs.versions.toml exists, no literals) | none today |
| AC-BLD-002 | MASVS-CODE-3 | Gradle --write-verification-metadata check; CI gate | none today |
| AC-BLD-003 | MASVS-CODE-3 | CI gate: :app:dependencies artifact | none today |
| AC-BLD-004 | MASVS-RESILIENCE-3 | Gradle check on gradle.properties and release build type | pulse-ci: release job |
| AC-BLD-005 | MASVS-CODE-1 | Gradle check + CI review | pulse-ci: release job |
| AC-BLD-006 | MASVS-CODE-1 | Gitleaks + file-pattern gate | secret-scan |
| AC-BLD-007 | MASVS-CODE-3 | CI gate (pinact or equivalent) | none today |
| AC-BLD-008 | MASVS-CODE-3 | Manual review + CI lint (zizmor/actionlint) | none today |
| AC-BLD-009 | MASVS-CODE-3 | GitHub ruleset audit | none today |
| AC-BLD-010 | MASVS-CODE-3 | CI gates (OWASP Dependency-Check, Gitleaks) | dependency-scan; secret-scan |
| AC-BLD-011 | MASVS-CODE-3 | Config file present | none today |
| AC-BLD-012 | MASVS-CODE-3 | CI artifact check | none today |
| AC-BLD-013 | MASVS-CODE-3 | Two-build hash comparison | none today |
| AC-BLD-014 | MASVS-CODE-3 | Gradle check on fileTree usage | none today |
| AC-QG-001 | MASVS-CODE-4 | CI gate | pulse-ci |
| AC-QG-002 | MASVS-CODE-4 | Gradle lint config check | pulse-ci: lintPulseDebug |
| AC-QG-003 | MASVS-CODE-4 | CI gate: connectedPulseDebugAndroidTest | pulse-instrumented-tests |
| AC-QG-004 | MASVS-CODE-4 | CI gate (JaCoCo verification) | none today |
| AC-QG-005 | MASVS-CODE-4 | CI gate (PIT) | none today |
| AC-QG-006 | MASVS-CODE-3 | Gradle plugin check | none today |
| AC-QG-007 | MASVS-CODE-4 | CI gate | none today |
| AC-QG-008 | MASVS-CODE-4 | CI gate | pulse-ci |
| AC-OBS-001 | MASVS-STORAGE-2 | Unit test (AppDiagnosticsTreeTest) | pulse-ci: unit tests |
| AC-OBS-002 | MASVS-STORAGE-2 | Gradle/source-set check | none today |
| AC-OBS-003 | MASVS-PRIVACY-2 | Dependency allowlist gate + review | none today |
| AC-OBS-004 | MASVS-PRIVACY-3 | Unit test | pulse-ci: unit tests |
| AC-REL-001 | MASVS-RESILIENCE-1 | Design review | none today |
| AC-REL-002 | MASVS-RESILIENCE-4 | Release checklist review | none today |
| AC-REL-003 | MASVS-RESILIENCE-4 | Manual test + review | none today |
| AC-REL-004 | MASVS-CODE-2 | File-exists CI check | none today |
| AC-REL-005 | MASVS-RESILIENCE-4 | Manual review; migration test | none today |

## Appendix C. Definition of Done (per work item)

- [ ] Every touched rule ID is listed in the PR description with its status before and after.
- [ ] Unit tests added or updated; `testPulseDebugUnitTest` and `lintPulseDebug` pass.
- [ ] Instrumented/migration tests run when Room, SQLCipher, Bloom or source activation changed (QG-003).
- [ ] Manifest diff reviewed: exported flags, permissions, deep links, PendingIntent flags (CMP-001..006).
- [ ] No phone number, contact or key material in logs, notifications or clipboard (PRN-005).
- [ ] New remote input has validator, size limit, authenticity check and abuse-case test (NET-005..008).
- [ ] New source behavior documents create/enable/disable/delete/sync paths and where isEnabled is enforced (SRC-001..008).
- [ ] Room change: schema JSON exported, migration and migration test added, no destructive fallback (DAT-001..003).
- [ ] Dependencies changed: lock/verification metadata updated, scan results reviewed (BLD-001..003, BLD-010).
- [ ] Workflow changed: actions SHA-pinned, token permissions minimal (BLD-007, BLD-008).
- [ ] Threat model and SoT rows updated; items still unverified stay marked BLOCKED-ON-VERIFICATION.

## Appendix D. Glossary and out of scope

**Glossary.** SoT: the SignalGate Pulse source-of-truth document. Bloom: probabilistic pre-filter; Room is authoritative (INV-001). Gray zone: no source match, resolved by heuristics (SCR-010). Source: one of Manual, Contacts, FTC, FCC. MASVS/MASTG: OWASP Mobile Application Security Verification Standard v2 / Testing Guide. BLOCKED-ON-VERIFICATION: SoT marks the fact NOT VERIFIED or has no row for it.

**Out of scope.** Server infrastructure of the FTC mirror and FCC endpoint; Android OS and OEM Telecom behavior (NV-004); repository-root files and root documentation (NV-008, NV-012); legal/EULA wording (SET-004 is a placeholder constant); UI visual design (glass/neon components, K-062..K-067); store listing and Play Console policy; physical-device certification.

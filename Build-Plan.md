# SignalGate Pulse Build Plan


> **Revision note.** Steps SG-0.1 to SG-9.3 were written against commit `afaa165` (see below).
> Phase 10 was added after checking the Development Programme documents against this branch's source.
> Task status is not tracked in this file; the ledger is the record of what was done.
>
> **2026-12-14 — stale phase-10 and R-6 statements, superseded but kept.** Three places below
> describe the state at commit `afaa165` and no longer match the branch. They are left in place as
> history; the ledger and the "Changes since snapshot" rows in `Source-Of-Truth.md` are the newer
> record. (1) AP-10.2 cites `pulse-ci.yml:164` and `pulse-ci.yml:115` and says the release job is
> "conditioned on a push to `consumer-v1`". The release job now runs on
> `github.event_name == 'push'`, which on this workflow means the test bed. (2) AP-10.3 says
> "`build.gradle` declares 4.5.5; 4.6.1 is forced only by an init script". `android/app/build.gradle:183`
> now declares `net.zetetic:sqlcipher-android:4.6.1`, and `scripts/check-16kb-alignment.sh` runs on
> the packaged APK in `pulse-ci.yml`. (3) The owner decision recorded under AP-10.3 and repeated as
> open in R-6, "keep 4.5.5 or adopt 4.6.1", was resolved on 2026-12-13: 4.6.1 was adopted (commit
> `48224f8`), so R-6 no longer carries an open SQLCipher decision.
>

## Baseline and planning rules

This plan targets repository `avignonbo-jpg/Signal-Gate-Pulse`, branch `test/sqlcipher-4.6.1-candidate`, commit `afaa165a20bdcf12f17cfea16ba3fdb9613967ad`. The Android project is `android/` with one included Gradle module, `:app`, namespace `com.signalgate.pulse`, Pulse application ID `com.signalgate.multipoint.pulse`, minSdk 29, targetSdk 35, AGP 8.7.0, Kotlin 1.9.24, and Gradle wrapper declaration 8.9. The plan preserves this commit as historical evidence and treats source declarations, test inventories, CI records, documentation, and runtime observations as different evidence classes. [S1-003, S1-007–S1-029, AC-BLD-013, AC-QG-008]

The live-code verification used a clean clone checked out at the pinned commit. It inspected only nested project paths under `android/` and `.github/`; branch-root file contents were not opened or used. The live tree confirmed `android/settings.gradle` includes only `:app`, 139 Kotlin source/test files are present under `android/app/src`, 52 files are named as tests, the source manifest contains five components and eleven permissions, and the source XML declares backup exclusions and cleartext denial. These checks confirm the snapshot identity and nested implementation paths; they do not replace Gradle execution, merged-manifest inspection, instrumented execution, device testing, endpoint retrieval, or repository-settings inspection. [S1-003, S1-007–S1-008, S2 coverage, S6 coverage, S16 NV-001–NV-012, AC-QG-008, AC-DAT-006, AC-CMP-005, AC-BLD-013]

Every step below is intended to be one independently mergeable change or one independently mergeable evidence change. A step is not complete because its source file exists. A test inventory is not a test result. A declared dependency, source manifest, or workflow definition is not runtime or repository-settings evidence. [AC-QG-008, AC-BLD-013, AC-LAY-006]

## Phase 0 — Baseline freeze and reproducible build

### SG-0.1 Freeze the audited baseline and evidence boundary

- **Goal:** Make the pinned snapshot reproducible and prevent root-document contents from entering the evidence set.
- **Preconditions:** The repository is checked out at `afaa165a20bdcf12f17cfea16ba3fdb9613967ad`; the working tree is available for read-only inspection.
- **Exact tasks:** Record commit SHA, branch label, repository URL, Android project path, included module graph, Java/Gradle declarations, and the exact commands used for nested inspection. Add an evidence manifest that lists source, test-source, CI, documentation, and runtime evidence separately. Do not read or cite branch-root files. Preserve the original snapshot hash and do not rewrite historical evidence.
- **Files/modules touched:** Evidence bundle outside the application source; `android/settings.gradle`; nested `android/build.gradle`; nested `android/gradle/wrapper/gradle-wrapper.properties`; `.github/workflows/*` only for inventory.
- **Contract rules satisfied:** AC-BLD-013, AC-QG-008.
- **Gap-register items closed:**  Establishes the evidence control needed for NV-008 and NV-012; it does not close either item because root-file inspection remains excluded.
- **Tests to write first (TDD):** A script test that fails if the evidence manifest’s commit differs from `afaa165a20bdcf12f17cfea16ba3fdb9613967ad`; a path-scope test that fails if a branch-root file is read.
- **Verification commands:** `git rev-parse HEAD`; `git ls-tree -r --name-only HEAD | awk '/^(android\\/|\\.github\\/)/'`; `git diff --check`; `find android -type f | sort`.
- **CI gate:** Evidence-scope and exact-SHA checks pass before any implementation branch is opened.
- **Security checks (MASVS refs):** MASVS-CODE evidence provenance; MASVS-RESILIENCE baseline reproducibility; preserve the commit and artifact hashes under AC-BLD-013 and AC-QG-008.
- **Rollback:** Delete the new evidence manifest and restore the working tree to the pinned commit; retain the original baseline hash.
- **Definition of Done:** A reviewer can reproduce the scope and identity without opening a root document, and every later result names its exact commit and evidence class.
- **Estimated size:** S.
- **Source of fact:** S1-003, S1-006–S1-008, S16 NV-008, S16 NV-012. **AC citations:** AC-BLD-013, AC-QG-008.
- **Status 2026-12-16:** baseline manifest, scope check, shell test and Governance Tests step committed as `c38923f` and pushed. Local checks pass (24/24 evidence-scope assertions); Governance Tests run `49691981163` step 7 `Evidence scope and baseline identity` succeeded; Pulse Consumer CI run `49691981239` test-results artifact `16951571137` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). Records follow-up commit `a0b0749` also passed all 7 Actions runs: Governance Tests `49693302022`; Pulse Consumer CI `49693302021` test-results artifact `16952746029` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). **CLOSED PENDING OWNER CONFIRMATION (2026-12-18):** SG-0.1 is marked closed pending owner confirmation and stays so until the owner says otherwise. Earlier closure record: owner confirmed SG-0.1 closure on 2026-12-16. Closure records pushed as `352925a`; Pulse Consumer CI run `49703133717` on head `352925a` failed attempt 1 on Maven Central HTTP 429 (too many requests), then passed attempt 2 on 2026-12-16 at 06:38:32 UTC: jobs Pulse Debug — Build, Test, Lint `153211640716`, Pulse Release — Build `153213703113`, Pulse Release — Verify R8 Mapping Artifact `153215062176`; test-results artifact `16969254511` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). Run URL: https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/49703133717. The records commit `83305f6` also passed all 7 Actions runs, attempt 1, created 2026-12-16 06:42:38 UTC: Governance Tests `49737225306` job `153217119661`; Dependency and CVE Scan `49737225220` job `153217119401`; Secret Scan `49737225232` job `153217119221`; Compose Metrics CI `49737225261` job `153217119402`; Pulse Instrumented Tests `49737225237` job `153217119445`; SQLCipher 4.6.1 — 16 KB Page Runtime `49737225402` job `153217119994`; Pulse Consumer CI `49737225384` jobs `153217119686`, `153219809647`, `153221051048`; test-results artifact `16971281181` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). Run URL: https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/49737225384. The branch-cleanup and ruleset records commit `1958605` also passed all 7 Actions runs, attempt 1, created 2026-12-16 12:00:08 UTC: Secret Scan `49791489540` job `153399975265`; Governance Tests `49791489499` job `153399974556`; Dependency and CVE Scan `49791489900` job `153399975643`; Compose Metrics CI `49791489490` job `153399975247`; Pulse Instrumented Tests `49791489823` job `153399975437`; SQLCipher 4.6.1 — 16 KB Page Runtime `49791490316` job `153399977412`; Pulse Consumer CI `49791489510` jobs `153399975388`, `153403410684`, `153405988784`; test-results artifact `16996288849` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). Run URL: https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/49791489510. The records commit `caf51db` (D-7 policy applied and dnc-mirror-pulse protected) also passed all 11 Actions runs, attempt 1, created 2026-12-17 14:21:47–14:21:52 UTC. Four `pull_request` runs for PR 26: Governance Tests `50074585666` job `154378749520`; Secret Scan `50074585408` job `154378748010`; Dependency and CVE Scan `50074585563` job `154378748589`; Pulse Consumer CI `50074585816` job `154378749238` (Pulse Debug — Build, Test, Lint), with jobs Pulse Release — Build `154382633918` and Pulse Release — Verify R8 Mapping Artifact `154382635137` skipped, as expected for a `pull_request` run. Seven push runs: Secret Scan `50074568774` job `154378688973`; Governance Tests `50074568689` job `154378689889`; Dependency and CVE Scan `50074569152` job `154378691942`; Compose Metrics CI `50074581306` job `154378737517`; Pulse Instrumented Tests `50074568639` job `154378689045`; SQLCipher 4.6.1 — 16 KB Page Runtime `50074568545` job `154378695590`; Pulse Consumer CI `50074568658` jobs `154378690203` (Pulse Debug — Build, Test, Lint), `154382059942` (Pulse Release — Build), `154384791002` (Pulse Release — Verify R8 Mapping Artifact). Push test-results artifact `17126187561` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). Run URL: https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/50074568658. Records commit `03fe3f4` passed all 11 Actions runs attempt 1 on 2026-12-18 02:42:38–02:42:42 UTC: four `pull_request` runs on PR 26 — Governance Tests `50211512876` job `154856944755`; Secret Scan `50211512007` job `154856941872`; Dependency and CVE Scan `50211512232` job `154856941346`; Pulse Consumer CI `50211512147` job `154856941378` (release jobs skipped); seven push runs — Secret Scan `50211503939` job `154856915412`; Governance Tests `50211504205` job `154856915318`; Dependency and CVE Scan `50211503945` job `154856915461`; Compose Metrics CI `50211503954` job `154856915147`; Pulse Instrumented Tests `50211505845` job `154856923490`; SQLCipher 4.6.1 — 16 KB Page Runtime `50211503961` job `154856915250`; Pulse Consumer CI `50211503964` jobs `154856915096` (Pulse Debug — Build, Test, Lint), `154859096465` (Pulse Release — Build), `154860486853` (Pulse Release — Verify R8 Mapping Artifact). Push test-results artifact `17189657447` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). Run URL: https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/50211503964. Records commit `cb64890` passed all 11 Actions runs attempt 1 on 2026-12-18 09:02:26–09:02:28 UTC: four `pull_request` runs on PR 26 — Governance Tests `50262274934` job `155023613909`; Secret Scan `50262274933` job `155023614379`; Dependency and CVE Scan `50262274949` job `155023614040`; Pulse Consumer CI `50262274931` job `155023614569` (release jobs skipped); seven push runs — Secret Scan `50262269651` job `155023597531`; Governance Tests `50262269739` job `155023597343`; Dependency and CVE Scan `50262269592` job `155023597048`; Compose Metrics CI `50262269706` job `155023597188`; Pulse Instrumented Tests `50262269599` job `155023597113`; SQLCipher 4.6.1 — 16 KB Page Runtime `50262269655` job `155023597165`; Pulse Consumer CI `50262269777` jobs `155023597033` (Pulse Debug — Build, Test, Lint), `155026795936` (Pulse Release — Build), `155028950054` (Pulse Release — Verify R8 Mapping Artifact). Push test-results artifact `17210164594` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). Run URL: https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/50262269777. Records commit `446f592` passed all 11 Actions runs attempt 1 on 2026-12-18 09:17:45–09:17:48 UTC: four `pull_request` runs on PR 26 — Governance Tests `50264781599` job `155031974663`; Secret Scan `50264781521` job `155031974391`; Dependency and CVE Scan `50264781508` job `155031974450`; Pulse Consumer CI `50264781544` job `155031974720` (release jobs skipped); seven push runs — Secret Scan `50264771817` job `155031943089`; Governance Tests `50264771632` job `155031942911`; Dependency and CVE Scan `50264771640` job `155031942736`; Compose Metrics CI `50264771619` job `155031942830`; Pulse Instrumented Tests `50264771633` job `155031943034`; SQLCipher 4.6.1 — 16 KB Page Runtime `50264771645` job `155031942862`; Pulse Consumer CI `50264771649` jobs `155031942955` (Pulse Debug — Build, Test, Lint), `155034670255` (Pulse Release — Build), `155036460493` (Pulse Release — Verify R8 Mapping Artifact). Push test-results artifact `17211194051` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). Run URL: https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/50264771649. Records commit `290d414`: 10 of 11 Actions runs passed attempt 1 on 2026-12-18 09:27:01–09:27:05 UTC, and one run FAILED attempt 1. Pulse Consumer CI `pull_request` run `50266289116` on PR 26 failed attempt 1 in job `155037028244` (Pulse Debug — Build, Test, Lint; started 09:27:24 UTC, completed 09:30:03 UTC) at step 9 Build Pulse Debug APK and step 12 Run Lint Check (Pulse); the job log shows Maven Central `repo.maven.apache.org` returned HTTP 429 Too Many Requests for multiple artifacts (for example `kotlin-gradle-plugin:1.9.24`, `com.google.devtools.ksp.gradle.plugin:1.9.24-1.0.20`, `kotlin-stdlib-jdk8:1.9.20`, `httpmime:4.5.6`, `commons-io:2.13.0`, `asm:9.6`), `BUILD FAILED in 1m 10s`. Jobs Pulse Release — Build `155038613179` and Pulse Release — Verify R8 Mapping Artifact `155038614155` skipped; no artifacts. This is an infrastructure gap (HTTP 429) and stays FAIL attempt 1; no rerun was observed. Seven `push` runs passed attempt 1: Secret Scan `50266279611` job `155036995053`; Governance Tests `50266279639` job `155036995355`; Dependency and CVE Scan `50266279566` job `155036994867`; Compose Metrics CI `50266279667` job `155036996031`; Pulse Instrumented Tests `50266279657` job `155036996281`; SQLCipher 4.6.1 — 16 KB Page Runtime `50266279558` job `155036994647`; Pulse Consumer CI `50266279589` jobs `155036994992` (Pulse Debug — Build, Test, Lint), `155039932330` (Pulse Release — Build), `155041681490` (Pulse Release — Verify R8 Mapping Artifact; completed 09:35:45 UTC). The other three `pull_request` runs passed attempt 1 on PR 26: Governance Tests `50266289129` job `155037029115`; Secret Scan `50266289113` job `155037028136`; Dependency and CVE Scan `50266289217` job `155037028998`. Push test-results artifact `17212702708` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). Records commit `7ce138d` passed all 11 Actions runs attempt 1 on 2026-12-18 09:37:37–09:37:40 UTC: four `pull_request` runs on PR 26 — Governance Tests `50267994620` job `155042808865`; Secret Scan `50267994340` job `155042807794`; Dependency and CVE Scan `50267994461` job `155042808599`; Pulse Consumer CI `50267994773` job `155042816458` (Pulse Debug — Build, Test, Lint; release jobs skipped); seven push runs — Secret Scan `50267985746` job `155042778878`; Governance Tests `50267985688` job `155042778826`; Dependency and CVE Scan `50267985711` job `155042779265`; Compose Metrics CI `50267985699` job `155042779008`; Pulse Instrumented Tests `50267985887` job `155042779288`; SQLCipher 4.6.1 — 16 KB Page Runtime `50267985697` job `155042779248`; Pulse Consumer CI `50267985692` jobs `155042778681` (Pulse Debug — Build, Test, Lint), `155045714034` (Pulse Release — Build), `155047330044` (Pulse Release — Verify R8 Mapping Artifact). Push test-results artifact `17214715124` has 41 XML files and 166 tests (0 failures, 0 errors, 0 skipped). Run URL (push): https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/50267985692; Run URL (pull_request): https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/50267994773.

### SG-0.2 Investigate the resolved dependency graph before changing dependencies

- **Goal:** Close the unresolved dependency-resolution blockers before supply-chain changes or runtime claims.
- **Preconditions:** SG-0.1 is complete; a working Gradle 8.9 execution environment is available.
- **Exact tasks:** Run dependency reports for compile, runtime, test, and androidTest configurations. Capture transitive versions, substitutions, local JAR inputs, repositories, and failures. Compare resolved SQLCipher, Room, SQLite, Kotlin, Koin, WorkManager, Compose, and test dependencies with declarations. Do not describe declared versions as resolved versions until reports are retained.
- **Files/modules touched:** Evidence bundle; optionally nested `android/app/build.gradle` only if a reproducible dependency-control change is required.
- **Contract rules satisfied:** AC-BLD-001, AC-BLD-002, AC-BLD-003, AC-BLD-013, AC-BLD-014.
- **Gap-register items closed:**  NV-001, NV-008 remains open.
- **Tests to write first (TDD):** A report-presence test that requires all four configuration reports and rejects an empty or failed configuration report.
- **Verification commands:** `cd android && ./gradlew :app:dependencies --configuration pulseDebugCompileClasspath`; repeat for `pulseDebugRuntimeClasspath`, `testPulseDebugUnitTestCompileClasspath`, and `pulseDebugAndroidTestCompileClasspath`; archive `--scan` output only if approved by repository policy.
- **CI gate:** The dependency-report job passes and uploads immutable reports keyed by commit SHA.
- **Security checks (MASVS refs):** MASVS-CODE dependency integrity and provenance; confirm no unreviewed substitution or unversioned local JAR enters a shipped variant.
- **Rollback:** Revert only dependency-control edits; retain the failed report and its SHA rather than replacing it.
- **Definition of Done:** Four configuration reports are reproducible, archived, and reviewed; the plan records declared versus resolved coordinates separately.
- **Estimated size:** M.
- **Source of fact:** DEP-001–DEP-047, DEP-R-001–DEP-R-005, S16 NV-001. **AC citations:** AC-BLD-001, AC-BLD-002, AC-BLD-003, AC-BLD-013, AC-BLD-014.
- **Status 2026-12-16:** NOT STARTED. SG-0.1 is closed pending owner confirmation (owner confirmation to be restated, 2026-12-18). The remaining precondition is a working Gradle 8.9 execution environment. Before any dependency or `android/app/build.gradle` edit, capture and retain the four configuration reports (`pulseDebugCompileClasspath`, `pulseDebugRuntimeClasspath`, `testPulseDebugUnitTestCompileClasspath`, `pulseDebugAndroidTestCompileClasspath`) for the pinned commit, add the report-presence test first, and record declared versus resolved coordinates separately.
- **Status 2026-12-18:** G2 PASS after 3 gate attempts (gate attempts counted separately; GitHub run_attempt is 1 for each run): attempt 1 push run 50314389189 FAIL, attempt 2 dispatch run 50319553805 FAIL, attempt 3 dispatch run 50320512922 PASS with artifact 17236747851 at commit 5e87663e176e3f4e54b84334da32d134718c2986. The configuration names in the original verification command and the 2026-12-16 status line above were unvalidated and are superseded by the ledger amendment: the four reports are `pulseDebugCompileClasspath`, `pulseDebugRuntimeClasspath`, `pulseDebugUnitTestCompileClasspath` and `pulseDebugAndroidTestCompileClasspath`. The discovery listing also has `pulseDebugUnitTestRuntimeClasspath` and `pulseDebugAndroidTestRuntimeClasspath`; they are resolvable but not captured (owner decision if wanted). Evidence is not committed to `evidence/sg-0.2/` yet. SG-0.1 is closed pending owner confirmation. G3 has not started.
- **Status 2026-12-18 (SG-0.2 whitespace amendment):** root `.gitattributes` sets `evidence/sg-0.2/** -whitespace`. This stops `git diff --check <base> HEAD` from reporting trailing whitespace inside the verbatim archived artifact files only, so the build-gates workflow whitespace step stays active for code and documents without changing archived evidence bytes. Recorded in PROJECT_LEDGER.md. No evidence file was edited.
- **Status 2026-12-19:** G3 CLOSED on owner confirmation. The verified head for G3 is 9c619d4859254bec70b14d6caa822e6265050e39. The archived SG-0.2 evidence remains artifact 17236747851 at 5e87663 under `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/` and is unchanged. Artifact 17280360109 is not SG-0.2 evidence. Later records-only commits trigger Actions runs that are not individually logged. SG-0.1 is CLOSED by owner confirmation on 2026-12-19; this closure includes the documented empty `android/gradle/wrapper/gradle-wrapper.jar` note and its subsequent official Gradle 8.9 replacement. G4 comparison evidence is prepared from the immutable archive; its red-then-green local test sequence passed and owner review is pending. Runtime classpath reports and 429 retry handling remain separate owner decisions; NV-001 remains open until owner confirmation.
- **Status 2026-12-19 (owner closure):** SG-0.2 G4 CLOSED and NV-001 CLOSED on owner confirmation, effective 2026-12-19. NV-008 stays OPEN. Accepted limits: debug variant only, release coverage not-evaluated; eight groups only (19 of 222 coordinates classified); `room-compiler` and `kotlin-gradle-plugin` are not captured by the reports; test runtime classpaths are excluded by owner decision. The SG-0.2 evidence and comparison files are unchanged. SG-0.3 is not started.

### SG-0.3 Investigate merged manifests and release variant behavior

- **Goal:** Establish the shipped debug and release component, permission, backup, debuggability, and application-ID behavior.
- **Preconditions:** SG-0.1 is complete; Gradle can execute the Pulse variants.
- **Exact tasks:** Generate Pulse debug and release manifests. Inspect exported components, intent filters, permissions, providers, backup attributes, network security configuration, application ID, and release debuggability. Compare merged output with the source manifest and record variant differences. Do not infer merged behavior from source XML alone.
- **Files/modules touched:** Evidence bundle; `android/app/src/main/AndroidManifest.xml`; `android/app/src/main/res/xml/backup_rules.xml`; `android/app/src/main/res/xml/data_extraction_rules.xml`; `android/app/src/main/res/xml/network_security_config.xml`; `android/app/build.gradle` only for fixes.
- **Contract rules satisfied:** AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-004, AC-CMP-005, AC-CMP-010, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-PRN-004.
- **Gap-register items closed:**  NV-002 and NV-011.
- **Tests to write first (TDD):** A manifest assertion test for every exported component, required permission, backup exclusion, `cleartextTrafficPermitted=false`, and release debuggability.
- **Verification commands:** `cd android && ./gradlew :app:processPulseDebugMainManifest :app:processPulseReleaseMainManifest :app:assemblePulseDebug :app:assemblePulseRelease`; inspect `app/build/intermediates/merged_manifests/*/AndroidManifest.xml`.
- **CI gate:** Both variant manifest assertions and both variant assembly tasks pass.
- **Security checks (MASVS refs):** MASVS-PLATFORM exported components, permissions, deep links, backups; MASVS-PRIVACY backup/data extraction; MASVS-NETWORK cleartext denial.
- **Rollback:** Revert manifest or Gradle changes; retain generated manifests as evidence of the failed or previous build.
- **Definition of Done:** Debug and release merged manifests are archived and independently reviewed, and release signing/debuggability behavior is explicitly known.
- **Estimated size:** M.
- **Source of fact:** M-001–M-011, CMP-001–CMP-005, S6 application/backup/network evidence, S16 NV-002, S16 NV-011. **AC citations:** AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-004, AC-CMP-005, AC-CMP-010, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-PRN-004.

### SG-0.4 Investigate pinned-commit instrumented execution and device behavior

- **Goal:** Produce the missing runtime evidence before claiming persistence, SQLCipher, timing, Telecom, or Android-platform correctness.
- **Preconditions:** SG-0.1 and SG-0.3 are complete; an API-appropriate emulator and, for final timing evidence, a representative physical device are available.
- **Exact tasks:** Run the connected Pulse debug Android test task at the pinned commit. Capture XML reports, emulator API/configuration, logcat, and skipped/failing tests. Run SQLCipher, migration, Bloom authority, post-commit ordering, startup timing, and permission-flow tests. Separately execute Telecom callback tests on representative Android/OEM environments and record callback timing and behavior.
- **Files/modules touched:** Evidence bundle; existing `androidTest` sources; add only focused tests required by failures.
- **Contract rules satisfied:** AC-QG-001, AC-QG-003, AC-QG-007, AC-STC-003, AC-STC-004, AC-STC-005, AC-DAT-003, AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-SRC-001, AC-SRC-002, AC-SRC-007, AC-SRC-011, AC-CMP-005.
- **Gap-register items closed:**  NV-003, NV-004, NV-005, NV-010.
- **Tests to write first (TDD):** Test-run completeness check requiring nonzero discovered tests, XML result files, exact SHA, device/API identity, and separate skipped/failure counts.
- **Verification commands:** `cd android && ./gradlew :app:connectedPulseDebugAndroidTest`; archive `app/build/outputs/androidTest-results/connected/*`, `app/build/reports/androidTests/connected/*`, and logcat.
- **CI gate:** The emulator job passes with discovered and executed test counts matching the XML reports; device evidence is attached for release readiness.
- **Security checks (MASVS refs):** MASVS-STORAGE, MASVS-CRYPTO, MASVS-RESILIENCE, MASVS-PLATFORM; preserve runtime evidence under AC-DAT-006, AC-BLD-013 and AC-QG-008.
- **Rollback:** No production rollback; quarantine failed evidence and revert only test harness changes.
- **Definition of Done:** Runtime claims are either evidenced on the pinned commit or remain explicitly open with a recorded failure and environment.
- **Estimated size:** L.
- **Source of fact:** T-003–T-011, S16 NV-003–NV-005, S16 NV-010, AC Appendix C. **AC citations:** AC-QG-001, AC-QG-003, AC-QG-007, AC-STC-003, AC-STC-004, AC-STC-005, AC-DAT-003, AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-SRC-001, AC-SRC-002, AC-SRC-007, AC-SRC-011, AC-CMP-005.

### SG-0.5 Investigate remote-source availability and freshness

- **Goal:** Determine whether FTC/FCC endpoints are reachable, secure, current, valid, partial, stale, or unavailable.
- **Preconditions:** The endpoint URLs and retrieval code are identified in nested source; controlled network access and a capture location are available.
- **Exact tasks:** Retrieve the FTC mirror manifest/payload and FCC endpoint through the production client or a controlled equivalent. Record URL, response status, retrieval time, TLS result, content hash, freshness metadata, signature/manifest age, malformed/partial behavior, and failure mapping. Do not equate a successful HTTP response with current source data.
- **Files/modules touched:** Evidence bundle; `ReliableSourceManager.kt`; source-authenticity validators and tests; no endpoint declaration is changed without a separate design review.
- **Contract rules satisfied:** AC-NET-001, AC-NET-003, AC-NET-004, AC-NET-005, AC-NET-006, AC-NET-007, AC-NET-008, AC-NET-009, AC-THR-002.
- **Gap-register items closed:**  NV-006.
- **Tests to write first (TDD):** Mock-server tests for unavailable, stale, malformed, partial, unsigned, invalid-signature, cleartext, and timeout responses.
- **Verification commands:** Run the focused source-manager test suite; run controlled retrieval with captured TLS and response metadata; run `:app:testPulseDebugUnitTest`.
- **CI gate:** Network tests are deterministic against fixtures; live endpoint evidence is attached separately and never substitutes for fixture coverage.
- **Security checks (MASVS refs):** MASVS-NETWORK transport security, endpoint freshness, artifact authenticity, retry behavior; MASVS-RESILIENCE outage and stale-data handling.
- **Rollback:** Revert endpoint or parser changes; keep captured failure fixtures and metadata.
- **Definition of Done:** Endpoint availability and freshness are reported as runtime evidence, and stale or invalid input cannot be presented as a successful current synchronization.
- **Estimated size:** M.
- **Source of fact:** SEC-005–SEC-007, SCR-015, S16 NV-006. **AC citations:** AC-NET-001, AC-NET-003, AC-NET-004, AC-NET-005, AC-NET-006, AC-NET-007, AC-NET-008, AC-NET-009, AC-THR-002.

### SG-0.6 Investigate repository rulesets and required checks

- **Goal:** Verify branch protection independently of workflow definitions.
- **Preconditions:** Repository settings read access is authorized.
- **Exact tasks:** Inspect rulesets, required status checks, direct-push restrictions, review requirements, and branch patterns for the candidate and release branches. Compare required check names with actual workflow/job names. Record settings as repository-governance evidence, not source evidence.
- **Files/modules touched:** Governance evidence bundle; no application source.
- **Contract rules satisfied:** AC-BLD-008, AC-BLD-009, AC-BLD-010, AC-QG-003, AC-QG-008.
- **Gap-register items closed:**  NV-007.
- **Tests to write first (TDD):** A governance consistency check that compares required check names with emitted CI check names.
- **Verification commands:** Use the repository settings API or authorized GitHub CLI; archive ruleset JSON and check-run names with the exact commit.
- **CI gate:** A protected branch cannot merge with a missing required check or a skipped release gate represented as success.
- **Security checks (MASVS refs):** MASVS-CODE supply-chain governance; preserve incident and release evidence under AC-BLD-013 and AC-QG-008.
- **Rollback:** Restore prior ruleset settings if a change was made accidentally; retain before/after JSON.
- **Definition of Done:** Required checks and branch restrictions are recorded and match the release gate names.
- **Estimated size:** S.
- **Source of fact:** W-001–W-011, S16 NV-007. **AC citations:** AC-BLD-008, AC-BLD-009, AC-BLD-010, AC-QG-003, AC-QG-008.

## Phase 1 — Supply chain and CI hardening

### SG-1.1 Make dependency integrity reproducible

- **Goal:** Add explicit, reviewable controls for dependency provenance and resolution.
- **Preconditions:** SG-0.2 has produced the resolved graph; root-level dependency configuration remains out of scope unless separately authorized.
- **Exact tasks:** Choose and document the approved control for the nested Android scope: dependency locking, verification metadata, or an equivalent reproducible mechanism. Eliminate or explicitly attest local unversioned JAR inputs. Add a CI check that fails on unexpected resolution or unreviewed substitutions. Preserve declared and resolved reports together.
- **Files/modules touched:** `android/app/build.gradle`; nested Gradle configuration; CI workflow under `.github/workflows/`; dependency evidence.
- **Contract rules satisfied:** AC-BLD-001, AC-BLD-002, AC-BLD-003, AC-BLD-013, AC-BLD-014, AC-QG-006.
- **Gap-register items closed:**  Converts NV-001 evidence into a maintained control; NV-008 remains open.
- **Tests to write first (TDD):** Dependency-lock/report diff test; forbidden-unreviewed-coordinate test; local-JAR provenance test.
- **Verification commands:** `cd android && ./gradlew :app:dependencies --configuration pulseDebugRuntimeClasspath`; repeat the report after a clean checkout; run the new integrity task.
- **CI gate:** Dependency resolution is reproducible and the integrity task fails on drift.
- **Security checks (MASVS refs):** MASVS-CODE dependency integrity and build configuration.
- **Rollback:** Revert lock/verification metadata and CI changes as one commit if legitimate resolution cannot be reproduced; retain reports.
- **Definition of Done:** A clean checkout produces the same approved graph and CI rejects unreviewed dependency changes.
- **Estimated size:** L.
- **Source of fact:** DEP-R-001–DEP-R-005, S3.2. **AC citations:** AC-BLD-001, AC-BLD-002, AC-BLD-003, AC-BLD-013, AC-BLD-014, AC-QG-006.

### SG-1.2 Make CI provenance and release execution explicit

- **Goal:** Prevent the successful debug job from masking a skipped release job or unexecuted instrumented tests.
- **Preconditions:** SG-0.4 and SG-0.6 have established task names and repository rules.
- **Exact tasks:** Split debug, release, and instrumented outcomes in CI summaries. Make release artifact generation run on the intended release branch or an explicit release workflow. Upload commit SHA, workflow, job, task, test XML, merged manifests, dependency reports, APK/AAB hashes, signing metadata, and skipped-job status. Fail the release gate when any critical verification item is missing.
- **Files/modules touched:** `.github/workflows/pulse-ci.yml`; instrumented and release workflows under `.github/workflows/`; evidence scripts and artifact manifests.
- **Contract rules satisfied:** AC-BLD-003, AC-BLD-004, AC-BLD-005, AC-BLD-010, AC-QG-001, AC-QG-003, AC-QG-008.
- **Gap-register items closed:** AC-BLD-003, AC-BLD-004, AC-BLD-005, AC-QG-001 and AC-QG-003 once execution evidence is attached; current statuses stay as recorded in Appendix A; NV-003 and NV-011 once execution evidence is attached.
- **Tests to write first (TDD):** CI summary test that rejects skipped release as success; artifact-manifest test that requires exact SHA and task outcome.
- **Verification commands:** Validate workflow YAML; run `:app:testPulseDebugUnitTest`, `:app:lintPulseDebug`, `:app:assemblePulseDebug`, `:app:assemblePulseRelease`, and `:app:connectedPulseDebugAndroidTest` in the appropriate jobs.
- **CI gate:** Debug, release, and instrumented results are separate, required, and traceable.
- **Security checks (MASVS refs):** MASVS-CODE release integrity; MASVS-PLATFORM merged-manifest evidence; MASVS-STORAGE/CRYPTO runtime artifact checks.
- **Rollback:** Revert workflow changes while retaining the previous workflow result; do not relabel a skipped job.
- **Definition of Done:** A green required-check set proves exactly which jobs ran, which were skipped, and which artifacts were produced.
- **Estimated size:** M.
- **Source of fact:** W-006–W-011, S4 CI result, S12 execution evidence, AC Appendix C. **AC citations:** AC-BLD-003, AC-BLD-004, AC-BLD-005, AC-BLD-010, AC-QG-001, AC-QG-003, AC-QG-008.

### SG-1.3 Correct audit and documentation evidence labels

- **Goal:** Remove false `VERIFIED-BY-CODE` implications and stale counts from the audit trail.
- **Preconditions:** SG-0.1 evidence classes are defined.
- **Exact tasks:** Correct K-060 and K-102 package values, repair K-039’s malformed row, reclassify S1-001, S1-005, and S1-015 evidence wording, and label the historical test register separately from current source counts and executed results. Update stale Room schema and migration comments and the PrecedenceEngine KDoc after the active path is confirmed.
- **Files/modules touched:** The SoT/audit artifact; nested `android/app/build.gradle` comments; `SignalGateDatabase.kt`; `PrecedenceEngine.kt`; related evidence records.
- **Contract rules satisfied:** AC-LAY-003, AC-LAY-006, AC-SRC-009, AC-DAT-001, AC-DAT-003.
- **Gap-register items closed:** Evidence correction for AC-LAY-003, AC-LAY-006, AC-SRC-009, AC-DAT-001 and AC-DAT-003; statuses follow Appendix A and are not closed by this step.
- **Tests to write first (TDD):** Audit-schema parser test; package/path consistency test; test-count labeling test; comment-to-code version check.
- **Verification commands:** `grep -RIn 'PrecedenceEngine\|evaluateIncomingCall' android/app/src/main`; compare `SignalGateDatabase` version, migration declarations, and `android/app/schemas/*.json`; recalculate source annotations without calling them passes.
- **CI gate:** Audit validation and architecture-drift checks pass.
- **Security checks (MASVS refs):** MASVS-CODE static analysis and evidence integrity; no dead-code or runtime-security claim is made from grep alone.
- **Rollback:** Revert documentation/comment edits while preserving corrected evidence in a separate versioned artifact.
- **Definition of Done:** Every audit claim names its evidence class, package rows are parseable, test counts have a measurement basis, and active screening ownership is accurately documented.
- **Estimated size:** S.
- **Source of fact:** S2 K-039, K-060, K-102; S12; S13; S14 D-001–D-006; verification report corrections. **AC citations:** AC-LAY-003, AC-LAY-006, AC-SRC-009, AC-DAT-001, AC-DAT-003.

## Phase 2 — Architecture skeleton and module boundaries

### SG-2.1 Enforce the actual single-module layered boundaries

- **Goal:** Keep the one-module project layered by package and prevent UI or DAO shortcuts from becoming policy boundaries.
- **Preconditions:** SG-1.3 confirms active production call sites and corrected documentation.
- **Exact tasks:** Define allowed dependencies among `ui`, `logic`, `database`, `data`, `security`, `platform`, and `workers`. Require screening decisions to flow through `CallScreeningEngine`/`DataSourceRepository`; require persistence mutations to flow through repositories/use cases; keep Koin registration consistent with lifecycle semantics. Do not describe the project as multi-module.
- **Files/modules touched:** `android/settings.gradle`; `android/app/src/main/java/com/signalgate/pulse/di/AppModule.kt`; repository/use-case packages; UI call sites; architecture test source.
- **Contract rules satisfied:** AC-LAY-001, AC-LAY-006, AC-DI-001, AC-DI-002, AC-SRC-009, AC-STC-001.
- **Gap-register items closed:** AC-LAY-001, AC-DI-001, AC-DI-002, AC-LAY-006 and AC-SRC-009 after call-site and DI tests pass; AC-LAY-002 is not claimed because the project remains one Gradle module.
- **Tests to write first (TDD):** Architecture dependency test; direct UI-to-DAO search test; DI graph test; actual-entry-point test for the active screening engine.
- **Verification commands:** `:app:testPulseDebugUnitTest`; static dependency scan; `grep`/AST check for UI imports of DAOs and production callers of `evaluateIncomingCall`.
- **CI gate:** Architecture drift and Koin graph tests pass on every change.
- **Security checks (MASVS refs):** MASVS-AUTH mutation boundaries; MASVS-CODE static architecture review.
- **Rollback:** Revert enforcement rules separately from refactors; retain any newly exposed violation as a failing gate.
- **Definition of Done:** Security decisions and database mutations have one enforceable owner layer, and the project remains accurately described as one Gradle module.
- **Estimated size:** M.
- **Source of fact:** S1-008, DI-001–DI-006, K-040, K-049, K-054, K-056, S13 DC-005, S14 D-006. **AC citations:** AC-LAY-001, AC-LAY-006, AC-DI-001, AC-DI-002, AC-SRC-009, AC-STC-001.

### SG-2.2 Make the authoritative decision boundary explicit

- **Goal:** Establish Room as the sole persisted decision authority and Bloom as a pre-query optimization.
- **Preconditions:** SG-2.1 is complete; existing Bloom and repository tests are identified.
- **Exact tasks:** Define a decision API whose final result comes from Room-backed repository queries. Keep Bloom false positives on the Room path and make Bloom false negatives unable to authorize an allow without the required authoritative check. Make write-side index updates occur only after the Room transaction commits and support rehydration from persisted data.
- **Files/modules touched:** `DataSourceRepository.kt`; `DatabaseDAOs.kt`; `BloomFilterEngine.kt`; `SignalGateDatabase.kt`; repository instrumented tests.
- **Contract rules satisfied:** AC-SRC-001, AC-SRC-002, AC-SRC-007.
- **Gap-register items closed:** AC-SRC-001, AC-SRC-002 and AC-SRC-007 after instrumented execution; no source-only closure is acceptable.
- **Tests to write first (TDD):** Bloom false-positive, false-negative, stale-index, missing-index, failed-write, post-commit, and concurrent-read tests.
- **Verification commands:** `:app:connectedPulseDebugAndroidTest --tests '*BloomAuthoritativeDecisionTest'`; `--tests '*BloomPostCommitOrderingTest'`; inspect Room state before and after failed transactions.
- **CI gate:** All authority and ordering tests execute and pass on the pinned commit and every implementation commit.
- **Security checks (MASVS refs):** MASVS-AUTH decision integrity; MASVS-RESILIENCE concurrency and rollback behavior.
- **Rollback:** Revert index-ordering changes while retaining the failing regression test; never restore a cache-only decision path.
- **Definition of Done:** No derived structure can independently authorize or reject a caller, and the ordering invariant is executable.
- **Estimated size:** L.
- **Source of fact:** SCR-007–SCR-009, DBE-001–DBE-002, DAO-001–DAO-002, T-007–T-010. **AC citations:** AC-SRC-001, AC-SRC-002, AC-SRC-007.

## Phase 3 — Data layer: Room, migrations, encryption, settings

### SG-3.1 Repair Room schema evidence and migration coverage

- **Goal:** Make schema version 4, migrations 1→2→3→4, and exported schema artifacts consistent and executable.
- **Preconditions:** SG-0.4 has a working instrumented test environment; SG-1.3 has corrected stale comments.
- **Exact tasks:** Repair stale schema/migration comments. Verify each historical schema JSON loads through `MigrationTestHelper`. Test preservation of sources, rules, settings, sync history, pending cards, and call history. Test migration failure behavior and ensure no implicit destructive fallback is introduced.
- **Files/modules touched:** `SignalGateDatabase.kt`; migration code; `android/app/schemas/1.json` through `4.json`; `android/app/build.gradle`; `MigrationTest.kt`.
- **Contract rules satisfied:** AC-DAT-001, AC-DAT-002, AC-DAT-003.
- **Gap-register items closed:** AC-DAT-001, AC-DAT-002 and AC-DAT-003; closure requires migration-test evidence (current statuses in Appendix A).
- **Tests to write first (TDD):** One test per historical upgrade path, schema equality test, data-preservation test, failure/rollback test.
- **Verification commands:** `:app:connectedPulseDebugAndroidTest --tests '*MigrationTest'`; schema-generation task; compare generated and checked-in JSON files.
- **CI gate:** Migration and schema checks pass with no untracked schema output.
- **Security checks (MASVS refs):** MASVS-STORAGE data integrity and migration safety.
- **Rollback:** Revert migration/schema changes together; never ship a schema version without its exported artifact and test path.
- **Definition of Done:** Every supported prior schema upgrades deterministically to version 4 with preserved data and reviewed failure behavior.
- **Estimated size:** M.
- **Source of fact:** DBE-001–DBE-006, S7 Room inventory, D-001–D-002, S16 NV-003. **AC citations:** AC-DAT-001, AC-DAT-002, AC-DAT-003.

### SG-3.2 Verify SQLCipher runtime and Keystore invalidation behavior

- **Goal:** Prove encryption at rest and safe key handling rather than relying on configuration declarations.
- **Preconditions:** SG-0.4 has an emulator/device and SG-0.2 has resolved SQLCipher/SQLite coordinates.
- **Exact tasks:** Open the production `SecureDatabase` path, inspect the database file and incorrect-passphrase behavior, test creation/retrieval of the wrapped passphrase, simulate or induce key invalidation, and verify the app emits a security event or controlled reset without plaintext fallback. Record device/API and Keystore security level.
- **Files/modules touched:** `SecureDatabase.kt`; `SecurityUtils.kt`; `KeystoreInvalidatedException.kt`; `DatabaseResetEvent.kt`; `SecurityUtilsInstrumentedTest.kt`; runtime evidence.
- **Contract rules satisfied:** AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-DAT-007, AC-PRN-004.
- **Gap-register items closed:** NV-005; AC-DAT-004, AC-DAT-005, AC-DAT-006 and AC-DAT-007 after runtime evidence.
- **Tests to write first (TDD):** Wrong-key open test; file-at-rest test; key invalidation test; recovery-without-plaintext test; secure-prefs exclusion test.
- **Verification commands:** `:app:connectedPulseDebugAndroidTest --tests '*SqlCipherInstrumentedTest' --tests '*SecurityUtilsInstrumentedTest'`; inspect database bytes only in the controlled test fixture; record Keystore key characteristics.
- **CI gate:** Instrumented tests pass and runtime evidence is attached; a source-only green build is insufficient.
- **Security checks (MASVS refs):** MASVS-STORAGE and MASVS-CRYPTO; verify AC-DAT-004, AC-DAT-005 and AC-DAT-006 evidence boundaries.
- **Rollback:** Revert key-handling changes and invalidate test data; never add an unencrypted fallback to recover a failed key.
- **Definition of Done:** Runtime encryption, wrong-key rejection, key invalidation, and safe recovery are evidenced on a named environment.
- **Estimated size:** L.
- **Source of fact:** SEC-003–SEC-004, SEC-016, K-034–K-035, K-058–K-059, T-006, T-011, S16 NV-005. **AC citations:** AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-DAT-007, AC-PRN-004.

### SG-3.3 Make startup seeding timeout-safe

- **Goal:** Prevent startup and screening from assuming required rows exist after the 2,000 ms initialization timeout.
- **Preconditions:** Schema and encryption paths are stable; startup behavior is covered by a failing timeout test.
- **Exact tasks:** Make initialization return an observable completed/partial/failed state. Define safe retry or recovery for partial seeding. Gate screening and source synchronization on required-source readiness or use a fail-closed result. Correct KDoc that describes completion as unconditional.
- **Files/modules touched:** `MainApplication.kt`; `DatabaseInitializer.kt`; `AppModule.kt`; `SignalGateCallScreeningService.kt`; `StartupTimingTest.kt`; `DatabaseInitializerTest.kt`.
- **Contract rules satisfied:** AC-SRC-011, AC-STC-006, AC-PRN-001.
- **Gap-register items closed:** AC-SRC-011 and AC-STC-006; status in Appendix A; closure requires timeout and startup evidence.
- **Tests to write first (TDD):** Initialization timeout, partial seed, retry, missing-required-row, and screening-during-initialization tests.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*DatabaseInitializerTest'`; `:app:connectedPulseDebugAndroidTest --tests '*StartupTimingTest'`; cold-start timing capture.
- **CI gate:** Startup tests pass with bounded timing and no path assumes seeding completed merely because it was attempted.
- **Security checks (MASVS refs):** MASVS-RESILIENCE fail-closed startup; MASVS-STORAGE consistency.
- **Rollback:** Revert readiness-gating changes while keeping timeout tests; do not restore an unconditional-success flag.
- **Definition of Done:** A timeout or partial initialization is visible, safe, and cannot produce an unsafe allow or invalid sync state.
- **Estimated size:** M.
- **Source of fact:** K-033, K-015, S14 D-004, S16 NV-004, SCR-003–SCR-005. **AC citations:** AC-SRC-011, AC-STC-006, AC-PRN-001.

### SG-3.4 Verify settings as persisted policy, not UI-local state

- **Goal:** Keep onboarding, heuristics, source IDs, and display settings consistent across restart and migration.
- **Preconditions:** SG-3.1 has migration coverage; repository boundaries are enforced.
- **Exact tasks:** Define defaults and invalid-value handling for all eleven setting identifiers. Test persistence, restart reload, migration, missing-value fallback, and setting-read failure. Ensure heuristics mode failure uses the documented safe BALANCED behavior and does not silently alter source enablement or precedence.
- **Files/modules touched:** `SettingKeys.kt`; `SettingRepository.kt`; `OnboardingViewModel.kt`; `DashboardViewModel.kt`; `SettingsViewModel.kt`; settings tests.
- **Contract rules satisfied:** AC-DAT-009, AC-SRC-012, AC-UI-005.
- **Gap-register items closed:** Contributes to AC-DAT-009, AC-SRC-012 and AC-UI-005 verification.
- **Tests to write first (TDD):** Round-trip setting tests; invalid/default tests; restart tests; setting-read exception tests.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*SettingRepositoryTest' --tests '*OnboardingViewModelEulaTest'`; migration tests.
- **CI gate:** Settings tests pass and mutations remain repository-bound.
- **Security checks (MASVS refs):** MASVS-STORAGE and MASVS-AUTH for policy persistence.
- **Rollback:** Revert setting schema/logic changes with their migration; preserve failed fixtures.
- **Definition of Done:** Persisted settings are deterministic, versioned, and cannot create an untested screening-policy change.
- **Estimated size:** M.
- **Source of fact:** SET-001–SET-011, K-043, K-078–K-086, T-029, T-047. **AC citations:** AC-DAT-009, AC-SRC-012, AC-UI-005.

## Phase 4 — Source lifecycle state machines

### SG-4.1 Encode the four source lifecycle state machines

- **Goal:** Make creation, enabled state, synchronization eligibility, freshness, and deletion explicit for Manual, Contacts, FTC, and FCC sources.
- **Preconditions:** SG-3.1 and SG-3.4 are complete; authoritative repository boundaries are enforced.
- **Exact tasks:** Define legal transitions and invalid transitions for each source type. Separate existence from enablement, synchronization eligibility, successful sync, and freshness verification. Preserve protected federal rows and the distinct Contacts import boundary. Expose transition outcomes to callers without relying on UI control visibility.
- **Files/modules touched:** `SourceLifecycleState.kt`; `DatabaseEntities.kt`; `DatabaseInitializer.kt`; `ReliableSourceManager.kt`; `DataSourceRepository.kt`; `SecurityRuleRepository.kt`; lifecycle tests.
- **Contract rules satisfied:** AC-SRC-001, AC-SRC-003, AC-SRC-004, AC-SRC-005, AC-SRC-006.
- **Gap-register items closed:** AC-SRC-001, AC-SRC-003, AC-SRC-004, AC-SRC-005 and AC-SRC-006 after executed transition coverage.
- **Tests to write first (TDD):** A transition matrix test for each of the four rows, disabled filtering, protected deletion, re-enable, failed sync, stale sync, and freshness-unknown states.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*ReliableSourceManager*' --tests '*DataSourceRepository*' --tests '*SecurityRuleRepository*'`; instrumented persistence tests for transaction behavior.
- **CI gate:** All legal/illegal transitions pass at the enforcing repository/domain layer.
- **Security checks (MASVS refs):** MASVS-AUTH protected mutation; MASVS-NETWORK source freshness; MASVS-PRIVACY state accuracy.
- **Rollback:** Revert state-machine changes with persisted schema changes; do not re-enable generic deletion of protected sources.
- **Definition of Done:** Source existence never implies enabled or sync-eligible, and UI state is derived from persisted lifecycle state.
- **Estimated size:** L.
- **Source of fact:** SRC-001–SRC-004, K-040, K-051, K-055–K-056, T-027–T-043. **AC citations:** AC-SRC-001, AC-SRC-003, AC-SRC-004, AC-SRC-005, AC-SRC-006.

### SG-4.2 Enforce Contacts import and protected-source mutation boundaries

- **Goal:** Prevent contact import or generic repository calls from mutating federal source rows or bypassing protected deletion policy.
- **Preconditions:** SG-4.1 has a source type/state model.
- **Exact tasks:** Route Contacts through `addContactsAllowBatch`; reject source-type mismatches; enforce protected deletion below the UI; test duplicate, partial, empty, and oversized imports; keep individual manual entry mutation distinct from batch import.
- **Files/modules touched:** `ContactsRepository.kt`; `ContactsViewModel.kt`; `SecurityRuleRepository.kt`; `DataSourceRepository.kt`; `SourcesViewModel.kt`; repository tests.
- **Contract rules satisfied:** AC-SRC-003, AC-SRC-004, AC-THR-003, AC-NET-007.
- **Gap-register items closed:** AC-SRC-003, AC-SRC-004, AC-THR-003 and AC-NET-007.
- **Tests to write first (TDD):** Contact batch boundary test; duplicate/partial import test; protected-source direct mutation test; UI-independent deletion rejection test.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*SecurityRuleRepositoryContactImportBoundaryTest' --tests '*SecurityRuleRepositoryMutationBoundaryTest' --tests '*DataSourceRepositoryDeletionTest'`; instrumented direct-mutation test.
- **CI gate:** No prohibited mutation is possible through UI, repository, or import paths.
- **Security checks (MASVS refs):** MASVS-AUTH authorization boundary and mutation integrity.
- **Rollback:** Revert only import/deletion changes; preserve tests that block the old unsafe path.
- **Definition of Done:** Contacts import and protected-source deletion policies are enforced below the UI and are regression-tested.
- **Estimated size:** M.
- **Source of fact:** SRC-001–SRC-004, T-027–T-028, T-041–T-042. **AC citations:** AC-SRC-003, AC-SRC-004, AC-THR-003, AC-NET-007.

## Phase 5 — Screening pipeline with `isEnabled` and fail-closed behavior

### SG-5.1 Write the complete decision-precedence matrix first

- **Goal:** Lock deterministic screening order before implementation changes.
- **Preconditions:** SG-2.2 authoritative decision boundary and SG-4.1 source states are complete.
- **Exact tasks:** Define tests for malformed handles, sanitization, Bloom admission, exact matches, pattern matches, conflicting source priorities, disabled sources, no-match gray-zone scores, setting-read failure, engine exceptions, timeout, and ordinary outcome mapping. State which source result wins and which cases produce ALLOW, SCREEN, or SECURITY_FAILURE.
- **Files/modules touched:** New or expanded tests alongside `CallScreeningEngine`, `DataSourceRepository`, `SignalGateCallScreeningService`, `SettingKeys`, and `SecurityRuleRepository`.
- **Contract rules satisfied:** AC-PRN-001, AC-PRN-002, AC-PRN-003, AC-SRC-001, AC-SRC-007, AC-SRC-008, AC-SRC-012, AC-STC-003.
- **Gap-register items closed:** Establishes closure criteria for AC-PRN-001, AC-PRN-002, AC-PRN-003, AC-SRC-001, AC-SRC-007, AC-SRC-008, AC-SRC-012 and AC-STC-003.
- **Tests to write first (TDD):** `CallScreeningEngineDecisionMatrixTest`; `CallScreeningEngineSecurityFailureTest`; repository precedence tests; service mapping/deadline/edge tests. Tests must fail or expose missing behavior before production edits.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*CallScreeningEngineDecisionMatrixTest' --tests '*CallScreeningEngineSecurityFailureTest' --tests '*ScreeningServiceCallResponseMappingTest' --tests '*ScreeningServiceDeadlineTest' --tests '*ScreeningServiceEdgeExecutionTest'`.
- **CI gate:** The matrix is complete, executable, and all tests report separately as source, discovered, and passing counts.
- **Security checks (MASVS refs):** MASVS-RESILIENCE fail-closed and deadline behavior; MASVS-AUTH decision integrity.
- **Rollback:** Revert implementation changes, never the precedence tests; retain the matrix as the contract.
- **Definition of Done:** Every ordinary and failure branch has a test with an expected Android response and callback consequence.
- **Estimated size:** M.
- **Source of fact:** SCR-001–SCR-015, T-014–T-017, T-032–T-033, S16 NV-003/NV-004. **AC citations:** AC-PRN-001, AC-PRN-002, AC-PRN-003, AC-SRC-001, AC-SRC-007, AC-SRC-008, AC-SRC-012, AC-STC-003.

### SG-5.2 Enforce enabled-source filtering at every authoritative lookup

- **Goal:** Ensure disabled sources cannot affect exact, pattern, Bloom, gray-zone, or sync decisions.
- **Preconditions:** SG-5.1 tests exist and fail against any bypass.
- **Exact tasks:** Keep `s.isEnabled = 1` in exact and pattern Room predicates. Ensure Bloom construction and rehydration represent only eligible rows or remain a non-authoritative optimization. Reject explicit sync of disabled federal sources and omit them from automatic bulk sync. Add a source-enabled snapshot to decision diagnostics without logging caller identity.
- **Files/modules touched:** `DatabaseDAOs.kt`; `DataSourceRepository.kt`; `ReliableSourceManager.kt`; `SourceSyncUseCase.kt`; `SecurityRuleRepository.kt`; screening/lifecycle tests.
- **Contract rules satisfied:** AC-SRC-001, AC-SRC-002, AC-SRC-005, AC-SRC-007, AC-PRN-003.
- **Gap-register items closed:** AC-SRC-001, AC-SRC-002, AC-SRC-005 and AC-SRC-007 after executed tests.
- **Tests to write first (TDD):** Exact disabled-source, pattern disabled-source, stale Bloom, explicit disabled sync, automatic disabled sync, and rehydration tests.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*ReliableSourceManagerDisabledSourceTest' --tests '*SourceSyncUseCaseTest'`; connected authority/order tests; inspect SQL predicates.
- **CI gate:** No test can obtain a decision or sync side effect from a disabled source.
- **Security checks (MASVS refs):** MASVS-AUTH source eligibility; MASVS-NETWORK sync policy; MASVS-RESILIENCE stale derived state.
- **Rollback:** Revert query/index changes while retaining tests; do not remove the `isEnabled` predicate.
- **Definition of Done:** `isEnabled` is enforced in every authoritative lookup and sync path, not only in UI or cache logic.
- **Estimated size:** M.
- **Source of fact:** SCR-007–SCR-010, SCR-015, SRC-001–SRC-004, T-035–T-039. **AC citations:** AC-SRC-001, AC-SRC-002, AC-SRC-005, AC-SRC-007, AC-PRN-003.

### SG-5.3 Enforce fail-closed screening and bounded callback timing

- **Goal:** Ensure malformed input, exceptions, and deadline failures never silently become ALLOW and never block Telecom beyond the 3.5-second decision budget.
- **Preconditions:** SG-5.1 and SG-5.2 tests exist; SG-3.3 startup readiness is observable.
- **Exact tasks:** Keep malformed handle validation explicit. Keep the 3,500 ms decision timeout around the decision path. Map timeout, repository, engine, initialization, and unexpected exceptions to SECURITY_FAILURE. Emit the Telecom response before bounded non-cancellable persistence and best-effort UX. Bound persistence at 2,000 ms and distinguish failure events from ordinary outcomes.
- **Files/modules touched:** `SignalGateCallScreeningService.kt`; `CallScreeningEngine.kt`; `ScreeningAction.kt`; `ScreeningDecision.kt`; service tests; diagnostics.
- **Contract rules satisfied:** AC-PRN-001, AC-PRN-003, AC-PRN-005, AC-STC-003, AC-STC-004, AC-STC-005, AC-SRC-008, AC-SRC-011, AC-OBS-001.
- **Gap-register items closed:** AC-PRN-001, AC-PRN-003, AC-PRN-005, AC-STC-003, AC-STC-004, AC-STC-005, AC-SRC-008, AC-SRC-011 and AC-OBS-001 after runtime evidence.
- **Tests to write first (TDD):** Timeout injection, exception injection, malformed handle, callback-before-persistence timing, persistence stall, and no-ALLOW-on-failure tests.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*ScreeningServiceDeadlineTest' --tests '*ScreeningServiceTimingBudgetTest' --tests '*ScreeningServiceEdgeExecutionTest'`; connected cold-start and callback timing tests; capture log event classes without sensitive payloads.
- **CI gate:** Unit and instrumented timing/failure tests pass; device timing evidence is retained for supported environments.
- **Security checks (MASVS refs):** MASVS-RESILIENCE deadline/failure injection; MASVS-PRIVACY log minimization; MASVS-PLATFORM Telecom behavior.
- **Rollback:** Revert service implementation but keep failure-path tests and the 3.5-second/2-second constants under review.
- **Definition of Done:** Every decision-path failure produces an explicit security-failure response, callback timing is within budget, and post-response work cannot delay Telecom.
- **Estimated size:** L.
- **Source of fact:** SCR-001–SCR-005, SCR-011–SCR-014, S16 NV-003–NV-005. **AC citations:** AC-PRN-001, AC-PRN-003, AC-PRN-005, AC-STC-003, AC-STC-004, AC-STC-005, AC-SRC-008, AC-SRC-011, AC-OBS-001.

## Phase 6 — Workers, notifications, and permissions

### SG-6.1 Make WorkManager scheduling and sync outcomes testable

- **Goal:** Preserve the declared 24-hour unique periodic sync policy while making retry and disabled-source behavior executable.
- **Preconditions:** SG-4.1 and SG-5.2 source eligibility rules are complete.
- **Exact tasks:** Keep `community_sync`, 24-hour periodic work, connected-network and not-low-battery constraints, `KEEP`, and 10-minute exponential backoff unless an approved policy changes. Test all-success, partial retry, exception failure, cancellation, boot, and package-replaced rescheduling. Ensure disabled sources are excluded.
- **Files/modules touched:** `CommunitySyncWorker.kt`; `SyncBootReceiver.kt`; `AppModule.kt`; worker tests; manifest receiver declaration.
- **Contract rules satisfied:** AC-CMP-007, AC-CMP-008, AC-NET-004, AC-SRC-005.
- **Gap-register items closed:** AC-CMP-007, AC-CMP-008, AC-NET-004 and AC-SRC-005 execution evidence.
- **Tests to write first (TDD):** Work request/constraint/unique-name test; retry/backoff test; disabled-source test; boot/update reschedule test.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*CommunitySyncWorkerTest'`; WorkManager test driver; merged-manifest check for receiver.
- **CI gate:** Worker unit tests and manifest checks pass; no duplicate periodic work is scheduled.
- **Security checks (MASVS refs):** MASVS-NETWORK retry and transport; MASVS-RESILIENCE availability and bounded work.
- **Rollback:** Revert scheduling changes while preserving unique-work policy tests.
- **Definition of Done:** Scheduling, retry, cancellation, and eligibility behavior are all observable and deterministic.
- **Estimated size:** M.
- **Source of fact:** WK-001–WK-009, CMP-005, T-052, SCR-015. **AC citations:** AC-CMP-007, AC-CMP-008, AC-NET-004, AC-SRC-005.

### SG-6.2 Make notifications privacy-safe and outcome-accurate

- **Goal:** Keep notification channels and actions useful without exposing caller identity or misrepresenting failures.
- **Preconditions:** SG-5.3 defines ordinary and security-failure outcomes.
- **Exact tasks:** Verify the three declared channels and importance levels. Ensure notification text, action receivers, haptics, and limiter behavior do not include caller numbers or raw call content. Test blocked, screened, allowed, sync-failure, and security-failure states separately. Keep `CallActionReceiver` non-exported.
- **Files/modules touched:** `NotificationChannelManager.kt`; `PulseHapticsController.kt`; `PulseTriggerLimiter.kt`; `CallActionReceiver.kt`; notification tests; manifest.
- **Contract rules satisfied:** AC-CMP-009, AC-CMP-001, AC-PRN-005, AC-PRN-001, AC-OBS-001.
- **Gap-register items closed:** AC-CMP-009, AC-CMP-001, AC-PRN-005, AC-PRN-001 and AC-OBS-001 after logging/notification review; AC-OBS-002 and AC-UI-006 if diagnostic surfaces are included.
- **Tests to write first (TDD):** Notification privacy test; action receiver access test; channel test; failure-state mapping test.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*NotificationPrivacyTest' --tests '*CallActionReceiverBehaviorTest'`; inspect release logs and notification payload fixtures.
- **CI gate:** Sensitive values are absent from notification and action payload tests.
- **Security checks (MASVS refs):** MASVS-PRIVACY, MASVS-PLATFORM exported-component access, MASVS-RESILIENCE failure visibility.
- **Rollback:** Revert message/content changes; retain privacy tests as blockers.
- **Definition of Done:** User-visible outcomes distinguish security failure from ordinary decisions without exposing sensitive caller data.
- **Estimated size:** M.
- **Source of fact:** NTF-001–NTF-003, SEC-009–SEC-011, T-012–T-013, K-074–K-077. **AC citations:** AC-CMP-009, AC-CMP-001, AC-PRN-005, AC-PRN-001, AC-OBS-001.

### SG-6.3 Verify and minimize permission flows

- **Goal:** Ensure each declared permission has a concrete purpose, correct denial behavior, and tested user-facing rationale.
- **Preconditions:** SG-0.3 merged manifest evidence exists; onboarding and permission screens are stable.
- **Exact tasks:** Map all eleven permissions to features. Test first request, denial, permanent denial, revocation after grant, restricted state, Android API differences, and return-from-settings recheck. Add rationale behavior where required by the product policy and ensure no unused permission is retained.
- **Files/modules touched:** `AndroidManifest.xml`; `OnboardingWizardScreen.kt`; `PermissionSettingsScreen.kt`; `PermissionStatus.kt`; permission UI tests.
- **Contract rules satisfied:** AC-CMP-005, AC-PRN-004, AC-CMP-001.
- **Gap-register items closed:** NV-010; AC-CMP-005, AC-PRN-004 and AC-CMP-001.
- **Tests to write first (TDD):** Permission matrix tests for every permission state and representative API levels; accessibility semantics tests for request/rationale controls.
- **Verification commands:** `:app:connectedPulseDebugAndroidTest`; UI automation for permission settings; merged debug/release manifest inspection.
- **CI gate:** Permission tests pass on the supported emulator matrix; release manifest has no unintended permission or debug behavior.
- **Security checks (MASVS refs):** MASVS-PLATFORM permissions and component exposure; MASVS-AUTH least privilege.
- **Rollback:** Revert permission additions/removals with their UI changes; do not add speculative foreground or overlay permissions.
- **Definition of Done:** Every permission has a documented purpose and tested success, denial, revocation, and restricted behavior.
- **Estimated size:** L.
- **Source of fact:** M-001–M-011, SEC-015, S16 NV-010, K-022, K-078–K-079. **AC citations:** AC-CMP-005, AC-PRN-004, AC-CMP-001.

## Phase 7 — Navigation and UI with accessibility and `FLAG_SECURE`

### SG-7.1 Enforce route and deep-link policy

- **Goal:** Ensure all ten routes and the `signalgate://digest` entry point validate destination and arguments safely.
- **Preconditions:** Permission and lifecycle state models are stable.
- **Exact tasks:** Test startup, onboarding, dashboard, sources, call log, block list, settings, logcat, permission settings, and digest routes. Validate the external digest URI, malformed/unknown destinations, repeated deep links, task-stack behavior, and any future arguments. Reject unauthorized or invalid destinations without exposing diagnostic data.
- **Files/modules touched:** `NavGraph.kt`; `Screen.kt`; `MainActivity.kt`; manifest deep-link filter; `NavGraphRoutePolicyTest.kt`; instrumented navigation tests.
- **Contract rules satisfied:** AC-CMP-004, AC-UI-001, AC-UI-002, AC-UI-005.
- **Gap-register items closed:** AC-CMP-004, AC-UI-001, AC-UI-002 and AC-UI-005 after UI-level execution.
- **Tests to write first (TDD):** Route-registration, startup-state, malformed-deep-link, repeated-link, and unauthorized-destination tests.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*NavGraphRoutePolicyTest'`; connected navigation tests; invoke `adb shell am start -a android.intent.action.VIEW -d signalgate://digest` in a controlled emulator.
- **CI gate:** Route and deep-link tests pass for debug and release merged manifests.
- **Security checks (MASVS refs):** MASVS-PLATFORM deep links and intent handling; MASVS-AUTH destination access.
- **Rollback:** Revert route-policy changes while retaining invalid-input tests.
- **Definition of Done:** Every registered route has an explicit policy, and external URI input cannot select an unauthorized or malformed state.
- **Estimated size:** M.
- **Source of fact:** N-001–N-010, S5 route evidence, K-072–K-073, T-045. **AC citations:** AC-CMP-004, AC-UI-001, AC-UI-002, AC-UI-005.

### SG-7.2 Contain diagnostics and sensitive UI surfaces

- **Goal:** Remove sensitive logging and constrain log viewer, clipboard, call history, and security screens.
- **Preconditions:** SG-5.3 and SG-6.2 define failure events and privacy-safe user outcomes.
- **Exact tasks:** Remove or redact caller numbers and raw call data from production logs. Define a debug-only diagnostic exception if required. Restrict diagnostic screen access, minimize the data source, redact clipboard copies, and prevent unnecessary retention. Document which screens show sensitive call/security information.
- **Files/modules touched:** `CallScreeningEngine.kt`; `PendingCardRepository.kt`; `BlockedNumbersViewModel.kt`; `MainApplication.kt`; `AppDiagnosticsTree.kt`; `LogcatViewerScreen.kt`; `LogcatViewModel.kt`; `CallLogScreen.kt`.
- **Contract rules satisfied:** AC-PRN-005, AC-OBS-001, AC-OBS-002, AC-UI-003, AC-UI-006.
- **Gap-register items closed:** AC-PRN-005, AC-OBS-001, AC-OBS-002, AC-UI-003 and AC-UI-006; closure requires log-capture and diagnostic-access evidence.
- **Tests to write first (TDD):** Release-log redaction test; diagnostic-access test; clipboard-content test; sensitive-screen classification test.
- **Verification commands:** Source scan for phone-number logging; debug/release log capture; clipboard inspection; UI access tests.
- **CI gate:** Release artifacts contain no caller-number log path and diagnostic tests pass.
- **Security checks (MASVS refs):** MASVS-PRIVACY logging, clipboard, call history; MASVS-CODE sensitive-data flow.
- **Rollback:** Revert only non-security UI presentation changes; do not restore raw logging or unrestricted clipboard copy.
- **Definition of Done:** Diagnostic surfaces expose only required data, clipboard output is controlled, and release logs contain no sensitive caller values.
- **Estimated size:** L.
- **Source of fact:** SEC-010–SEC-012, K-047, K-083–K-084, K-094–K-096. **AC citations:** AC-PRN-005, AC-OBS-001, AC-OBS-002, AC-UI-003, AC-UI-006.

### SG-7.3 Apply and verify the screen-capture policy

- **Goal:** Make screen capture behavior explicit for sensitive call and security screens.
- **Preconditions:** SG-7.2 classifies sensitive screens and exceptions.
- **Exact tasks:** Decide which screens require `FLAG_SECURE` and which, if any, may be captured. Apply the policy at the correct activity/window or screen boundary. Test screenshots and screen recording on sensitive and permitted screens. Ensure the policy is documented and does not rely on hidden UI controls.
- **Files/modules touched:** `MainActivity.kt`; sensitive screen composables; security/UI policy tests; documentation/evidence bundle.
- **Contract rules satisfied:** AC-UI-003, AC-PRN-004.
- **Gap-register items closed:** AC-UI-003 BLOCKED-ON-VERIFICATION.
- **Tests to write first (TDD):** Screen-capture policy test for every classified screen and exception.
- **Verification commands:** Device screenshot and recording tests; inspect window flags at runtime; run connected UI tests.
- **CI gate:** Sensitive-screen capture tests pass on the release-like variant.
- **Security checks (MASVS refs):** MASVS-PLATFORM and MASVS-PRIVACY screen capture and data exposure.
- **Rollback:** Revert only the policy implementation if it breaks an approved exception; retain the failing security test and policy decision.
- **Definition of Done:** Capture permission is intentional, tested, and documented for every sensitive surface.
- **Estimated size:** M.
- **Source of fact:** SEC-012, S6 application evidence, S16 NV-002/NV-011. **AC citations:** AC-UI-003, AC-PRN-004.

## Phase 8 — Security verification: MASVS audit, fuzzing, pen-test checklist

### SG-8.1 Run the MASVS/MASTG static audit

- **Goal:** Produce a version-pinned security audit without claiming certification.
- **Preconditions:** SG-0.2, SG-0.3, SG-3.2, SG-6.3, and SG-7.2 are complete or their gaps are explicitly recorded.
- **Exact tasks:** Pin the MASVS/MASTG versions used. Run static checks for manifest exposure, network security, cryptographic APIs, key handling, backups, permissions, sensitive logging, clipboard paths, dependency integrity, and compiler/static reachability. Record exact test identifiers, commit, variant, and findings.
- **Files/modules touched:** Audit evidence; nested source and build configuration; static-analysis configuration if required.
- **Contract rules satisfied:** AC-PRN-004, AC-PRN-005, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-NET-005, AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-005, AC-BLD-007, AC-BLD-008, AC-BLD-010, AC-QG-008, AC-LAY-006.
- **Gap-register items closed:** Closes applicable static portions of AC-PRN-004, AC-PRN-005, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-NET-005, AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-005, AC-BLD-007, AC-BLD-008, AC-BLD-010, AC-QG-008 and AC-LAY-006; no status changes without evidence.
- **Tests to write first (TDD):** Audit fixture tests for exported components, forbidden permissions, cleartext, raw phone logging, unverified runtime claims, and unpinned dependency controls.
- **Verification commands:** Run the repository’s dependency/secret/static workflows; compiler or analysis report for reachability; retain SARIF and text reports.
- **CI gate:** No critical static finding is open; all findings have rule IDs, owner, severity, and disposition.
- **Security checks (MASVS refs):** MASVS-STORAGE, CRYPTO, AUTH, NETWORK, PLATFORM, CODE, PRIVACY.
- **Rollback:** Revert static-control changes only with an approved exception; retain the finding and failed report.
- **Definition of Done:** A traceable, version-pinned audit exists and does not overstate OWASP compliance.
- **Estimated size:** L.
- **Source of fact:** Appendix B MASVS crosswalk; SEC-001–SEC-016; S16 NV-009. **AC citations:** AC-PRN-004, AC-PRN-005, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-NET-005, AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-005, AC-BLD-007, AC-BLD-008, AC-BLD-010, AC-QG-008, AC-LAY-006.

### SG-8.2 Fuzz screening, parsers, source records, and lifecycle mutations

- **Goal:** Exercise malformed and adversarial inputs at the policy-enforcing boundaries.
- **Preconditions:** SG-5.1, SG-5.3, SG-4.2, and SG-0.5 fixture coverage are complete.
- **Exact tasks:** Fuzz phone handles and sanitization, CSV/XLSX limits, source records, snapshot validation, signature/manifest metadata, deep-link URIs, and repository mutation commands. Bound input size, row counts, recursion, timing, and memory. Assert no malformed input becomes ALLOW, no parser bypasses authenticity, and no mutation crosses source boundaries.
- **Files/modules touched:** `SanitizationEngine.kt`; `SecureCsvParser.kt`; `SourceRecordValidator.kt`; `SnapshotSanityValidator.kt`; `ArtifactAuthenticityVerifier.kt`; screening and repository fuzz tests.
- **Contract rules satisfied:** AC-PRN-001, AC-PRN-003, AC-THR-002, AC-THR-003, AC-NET-005, AC-NET-006, AC-NET-007, AC-NET-008, AC-SRC-001, AC-SRC-002, AC-SRC-003, AC-SRC-005, AC-SRC-006, AC-SRC-011, AC-SRC-012.
- **Gap-register items closed:** Strengthens AC-PRN-001, AC-PRN-003, AC-THR-002, AC-THR-003, AC-NET-005, AC-NET-006, AC-NET-007, AC-NET-008, AC-SRC-001, AC-SRC-002, AC-SRC-003, AC-SRC-005, AC-SRC-006, AC-SRC-011 and AC-SRC-012; any failure remains open.
- **Tests to write first (TDD):** Property tests for bounded parsing, malformed handle outcomes, signature/manifest rejection, disabled-source filtering, and protected mutations.
- **Verification commands:** `:app:testPulseDebugUnitTest`; run fuzz/property suite with fixed seeds and bounded time; archive minimized reproducers.
- **CI gate:** Fixed-seed corpus and bounded fuzz smoke test pass; new reproducers become regression tests.
- **Security checks (MASVS refs):** MASVS-RESILIENCE, NETWORK, AUTH, CODE.
- **Rollback:** Revert only harness changes; retain every minimized security reproducer.
- **Definition of Done:** Adversarial inputs produce bounded, explicit, fail-closed outcomes and cannot bypass lifecycle or authenticity policy.
- **Estimated size:** L.
- **Source of fact:** K-028–K-032, T-018–T-024, T-034, SCR-002, SCR-004, Appendix B resilience families. **AC citations:** AC-PRN-001, AC-PRN-003, AC-THR-002, AC-THR-003, AC-NET-005, AC-NET-006, AC-NET-007, AC-NET-008, AC-SRC-001, AC-SRC-002, AC-SRC-003, AC-SRC-005, AC-SRC-006, AC-SRC-011, AC-SRC-012.

### SG-8.3 Complete the penetration-test checklist

- **Goal:** Verify external entry points, backups, logs, clipboard, permissions, deep links, network, and release artifact behavior dynamically.
- **Preconditions:** SG-8.1 static audit and SG-0.3/SG-0.4 runtime harness are complete.
- **Exact tasks:** Exercise exported activity, screening service, phone-state receiver, and boot receiver with authorized and unauthorized callers. Test backup/restore, screenshots, screen recording, clipboard, permission revocation, deep links, cleartext/TLS failure, wrong database key, stale source payloads, deadline exhaustion, and release shrinker behavior. Capture evidence with device/API/OEM identity.
- **Files/modules touched:** Runtime test harness; merged manifests; release APK/AAB; evidence bundle; no security exception is silently applied.
- **Contract rules satisfied:** AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-004, AC-CMP-005, AC-CMP-009, AC-CMP-010, AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-NET-005, AC-NET-009, AC-UI-002, AC-UI-003, AC-UI-006, AC-PRN-001, AC-STC-003, AC-SRC-008, AC-SRC-011, AC-OBS-001, AC-OBS-002, AC-QG-003.
- **Gap-register items closed:**  NV-002–NV-007, NV-010–NV-011 as applicable; no gap closes without the required evidence.
- **Tests to write first (TDD):** One dynamic test per checklist item, with explicit expected safe behavior and evidence path.
- **Verification commands:** Connected Android test task; `adb` intent/permission/backup/screenshot procedures; release APK inspection; artifact hash capture.
- **CI gate:** All critical dynamic checks pass, or a documented exception names the rule, risk, compensating control, and approver.
- **Security checks (MASVS refs):** All applicable Appendix B MASVS areas, especially PLATFORM, STORAGE, CRYPTO, NETWORK, PRIVACY, RESILIENCE.
- **Rollback:** Revoke the release candidate and restore the last approved artifact if any critical dynamic check fails.
- **Definition of Done:** The checklist has reproducible evidence for every shipped external surface and no critical open item.
- **Estimated size:** L.
- **Source of fact:** CMP-001–CMP-005, SEC-001–SEC-016, Appendix B, S16 NV-002–NV-007/NV-010/NV-011. **AC citations:** AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-004, AC-CMP-005, AC-CMP-009, AC-CMP-010, AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-NET-005, AC-NET-009, AC-UI-002, AC-UI-003, AC-UI-006, AC-PRN-001, AC-STC-003, AC-SRC-008, AC-SRC-011, AC-OBS-001, AC-OBS-002, AC-QG-003.

## Phase 9 — Performance, observability, and release readiness

### SG-9.1 Measure startup and screening performance under constrained conditions

- **Goal:** Prove the 2,000 ms initialization handling and 3,500 ms screening deadline under cold start, slow storage, constrained CPU, and representative Android/OEM conditions.
- **Preconditions:** SG-3.3 and SG-5.3 implementations are complete; device/emulator matrix exists.
- **Exact tasks:** Measure process cold start, database library load, initialization completion/timeout, decision completion, callback emission, post-response persistence, and UX dispatch separately. Inject slow database, source lookup, and persistence conditions. Report percentiles and deadline failures by API/OEM.
- **Files/modules touched:** `StartupDiagnostics.kt`; `TelecomRoleDiagnostics.kt`; `MainApplication.kt`; `SignalGateCallScreeningService.kt`; performance tests and evidence scripts.
- **Contract rules satisfied:** AC-STC-003, AC-STC-004, AC-STC-006, AC-SRC-011, AC-QG-007.
- **Gap-register items closed:** AC-STC-003, AC-STC-004, AC-STC-006, AC-SRC-011 and AC-QG-007 after runtime measurements.
- **Tests to write first (TDD):** Cold-start timing test; deadline budget test; callback-before-persistence test; constrained-condition test.
- **Verification commands:** `:app:connectedPulseDebugAndroidTest`; controlled CPU/storage throttling; logcat timeline capture; compare against 3.5-second and 2-second budgets.
- **CI gate:** Emulator performance smoke test passes; release gate also requires representative device evidence.
- **Security checks (MASVS refs):** MASVS-RESILIENCE availability and deadline exhaustion; MASVS-PLATFORM Telecom behavior.
- **Rollback:** Revert performance optimizations that violate ordering or security policy; retain measurements and regression tests.
- **Definition of Done:** Timing budgets are measured, bounded, and documented for supported environments, with no callback blocked by post-response work.
- **Estimated size:** L.
- **Source of fact:** S1-029, SCR-005, SCR-012–SCR-014, T-003, T-015–T-017, S16 NV-004. **AC citations:** AC-STC-003, AC-STC-004, AC-STC-006, AC-SRC-011, AC-QG-007.

### SG-9.2 Implement privacy-conscious observability and incident evidence

- **Goal:** Make security failures, sync failures, key invalidation, and deadline failures visible without retaining sensitive caller data.
- **Preconditions:** SG-7.2 redaction and SG-9.1 timing measurements are complete.
- **Exact tasks:** Define structured event types and retention rules for ordinary decisions, security failures, key invalidation, sync failure, deadline failure, and partial initialization. Redact phone numbers, raw call content, database secrets, and unnecessary diagnostic payloads. Preserve commit, workflow, test, runtime, artifact, and failure evidence immutably.
- **Files/modules touched:** `AppDiagnosticsTree.kt`; `StartupDiagnostics.kt`; `MainApplication.kt`; screening and worker diagnostics; diagnostic UI; evidence manifest.
- **Contract rules satisfied:** AC-OBS-001, AC-OBS-002, AC-OBS-003, AC-OBS-004, AC-PRN-005, AC-DAT-010.
- **Gap-register items closed:** AC-OBS-001, AC-OBS-002, AC-OBS-003, AC-OBS-004, AC-PRN-005 and AC-DAT-010; closure requires runtime evidence of redaction and retention.
- **Tests to write first (TDD):** Event classification test; redaction test; retention/access test; incident-bundle integrity test.
- **Verification commands:** `:app:testPulseDebugUnitTest --tests '*AppDiagnosticsTreeTest'`; debug/release log capture; inspect diagnostic clipboard and artifact manifests.
- **CI gate:** No sensitive-value regression and every release/incident bundle has exact-SHA provenance.
- **Security checks (MASVS refs):** MASVS-PRIVACY, MASVS-CODE, MASVS-RESILIENCE.
- **Rollback:** Revert observability formatting only if event classification remains intact; never restore raw sensitive logs.
- **Definition of Done:** Operators can distinguish failure classes and reconstruct a decision without caller identity or secret leakage.
- **Estimated size:** M.
- **Source of fact:** SEC-010–SEC-011, K-047, K-083–K-094. **AC citations:** AC-OBS-001, AC-OBS-002, AC-OBS-003, AC-OBS-004, AC-PRN-005, AC-DAT-010.

### SG-9.3 Produce and approve the release candidate

- **Goal:** Build a releasable Pulse artifact only after all critical verification blockers are closed or explicitly excepted.
- **Preconditions:** SG-0 through SG-9.2 are complete; no critical AC rule remains NON-COMPLIANT or BLOCKED-ON-VERIFICATION without an approved exception.
- **Exact tasks:** Run clean debug and release builds, release signing, shrinker/obfuscation validation, merged manifest inspection, dependency-report capture, unit and instrumented tests, SQLCipher runtime verification, permission/deep-link/device checks, endpoint evidence, branch-protection confirmation, and artifact hash/signature capture. Generate the final evidence index mapping every required step to SoT rows, AC rules, gap items, commands, results, and artifacts.
- **Files/modules touched:** Release CI workflows; `android/app/build.gradle`; merged manifests; release artifact; test reports; evidence bundle.
- **Contract rules satisfied:** AC-BLD-003, AC-BLD-004, AC-BLD-005, AC-BLD-009, AC-BLD-010, AC-DAT-001, AC-DAT-002, AC-DAT-003, AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-NET-009, AC-CMP-004, AC-CMP-005, AC-CMP-009, AC-CMP-010, AC-SRC-001, AC-SRC-002, AC-SRC-007, AC-SRC-011, AC-STC-003, AC-STC-004, AC-STC-005, AC-PRN-001, AC-PRN-005, AC-UI-003, AC-UI-006, AC-OBS-001, AC-OBS-002, AC-OBS-004, AC-QG-001, AC-QG-003, AC-QG-007, AC-QG-008.
- **Gap-register items closed:** All applicable NV-001–NV-012; every contract rule in the final release-readiness gate list; no rule closes without evidence.
- **Tests to write first (TDD):** Final release-gate test that fails on missing reports, skipped required jobs, unresolved critical AC statuses, mismatched SHA, missing merged manifests, missing runtime evidence, or unsigned/unexpected artifacts.
- **Verification commands:** `cd android && ./gradlew clean :app:testPulseDebugUnitTest :app:lintPulseDebug :app:assemblePulseDebug :app:assemblePulseRelease :app:connectedPulseDebugAndroidTest`; inspect merged manifests; run dependency report and artifact hash/signature checks.
- **CI gate:** All required checks pass; skipped jobs are recorded as skipped; release artifact is signed with the intended release key; no critical rule is unresolved.
- **Security checks (MASVS refs):** Full Appendix B MASVS crosswalk; release approval is not an OWASP certification and must retain exact test identifiers and environment details.
- **Rollback:** Revoke the candidate artifact, restore the last approved artifact, and preserve the failed release evidence. Do not relabel failures as success.
- **Definition of Done:** The release-readiness gate list below is all green, or an explicit approved exception identifies rule, risk, scope, compensating control, and authority.
- **Estimated size:** L.
- **Source of fact:** S1-025–S1-028, S4 CI result, S12 execution evidence, Appendix C, S16 NV-001–NV-012. **AC citations:** AC-BLD-003, AC-BLD-004, AC-BLD-005, AC-BLD-009, AC-BLD-010, AC-DAT-001, AC-DAT-002, AC-DAT-003, AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-NET-009, AC-CMP-004, AC-CMP-005, AC-CMP-009, AC-CMP-010, AC-SRC-001, AC-SRC-002, AC-SRC-007, AC-SRC-011, AC-STC-003, AC-STC-004, AC-STC-005, AC-PRN-001, AC-PRN-005, AC-UI-003, AC-UI-006, AC-OBS-001, AC-OBS-002, AC-OBS-004, AC-QG-001, AC-QG-003, AC-QG-007, AC-QG-008.

## Dependency graph

The critical dependency graph is:

```text
SG-0.1
 ├── SG-0.2 ── SG-1.1 ── SG-1.2
 ├── SG-0.3 ── SG-1.2
 ├── SG-0.4 ── SG-3.1 ── SG-3.2 ── SG-3.3
 ├── SG-0.5
 └── SG-0.6 ── SG-1.2

SG-1.3 ── SG-2.1 ── SG-2.2
SG-3.3 + SG-3.4 + SG-2.2 ── SG-4.1 ── SG-4.2
SG-4.1 + SG-2.2 ── SG-5.1 ── SG-5.2 ── SG-5.3
SG-5.3 ── SG-6.2 ── SG-7.2 ── SG-9.2
SG-4.1 ── SG-6.1
SG-0.3 + SG-6.3 ── SG-7.1 ── SG-7.3
SG-5.1 + SG-5.3 + SG-4.2 ── SG-8.2
SG-0.2 + SG-0.3 + SG-3.2 + SG-6.3 + SG-7.2 ── SG-8.1
SG-0.4 + SG-8.1 + SG-8.2 ── SG-8.3
SG-3.3 + SG-5.3 + SG-0.4 ── SG-9.1
SG-9.1 + SG-9.2 + SG-8.3 + SG-1.2 ── SG-9.3
```

Phase order is intentionally front-loaded with SG-0.2 through SG-0.6 because the SoT marks resolved dependencies, merged manifests, instrumented execution, device/OEM behavior, runtime encryption/Keystore, endpoint freshness, branch protection, and permission UX as `UNVERIFIED`. Implementation work that depends on those properties would otherwise turn a source declaration into a false runtime claim. [S16 NV-001–NV-012, AC-QG-008, AC-DAT-006, AC-CMP-005, AC-BLD-003, AC-BLD-009, AC-QG-001, AC-QG-003]

## Critical path

The critical path is `SG-0.1 → SG-0.2/0.3/0.4 → SG-3.1 → SG-3.2 → SG-3.3 → SG-2.2 → SG-4.1 → SG-5.1 → SG-5.2 → SG-5.3 → SG-8.3 → SG-9.1 → SG-9.2 → SG-9.3`. The longest-risk work is runtime verification and screening timing because the baseline has source tests but no pinned-commit instrumented result, no physical-device evidence, and no runtime SQLCipher/Keystore evidence. [S12 execution evidence, S16 NV-003–NV-005, AC-STC-003, AC-STC-004, AC-DAT-003, AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-SRC-002, AC-CMP-005, AC-QG-003]

Parallel work can proceed on SG-0.2, SG-0.3, SG-0.5, and SG-0.6 after SG-0.1. Documentation correction SG-1.3 can proceed in parallel with evidence investigations. UI route work SG-7.1 can proceed after the manifest and lifecycle policy are fixed, but sensitive-surface work SG-7.2 must wait for failure and logging policy decisions.

## Risk register

| Risk | Evidence basis | Impact | Mitigation | Owner gate |
|---|---|---:|---|---|
| Release job remains skipped or runs only on an unintended branch | W-006; AC-BLD-004, AC-BLD-005, AC-QG-003; NV-011 | Critical | Make release execution and artifact evidence a required, separately reported gate | SG-1.2, SG-9.3 |
| Instrumented tests report success without discovering JUnit4 tests | S1 build comments; S12 instrumented inventory; NV-003 | Critical | Require AndroidJUnitRunner, nonzero discovered tests, XML reports, and exact-SHA evidence | SG-0.4, SG-1.2 |
| SQLCipher or Keystore behavior differs from declarations | SEC-003–SEC-004; NV-005 | Critical | Run wrong-key, at-rest, invalidation, and device security-level tests | SG-3.2 |
| Startup proceeds after incomplete seeding | S14 D-004; AC-SRC-011, AC-STC-006 | Critical | Make initialization state observable and gate screening/sync safely | SG-3.3 |
| Disabled source affects a decision or sync | SCR-007–SCR-010, SCR-015; AC-SRC-001, AC-SRC-002, AC-SRC-005, AC-SRC-007 | Critical | Test `isEnabled` in every Room lookup, Bloom path, and sync path | SG-5.2 |
| Error or timeout silently maps to ALLOW | SCR-002, SCR-004–SCR-005, SCR-011; AC-PRN-001, AC-STC-003 | Critical | Failure-first tests and explicit SECURITY_FAILURE mapping | SG-5.1, SG-5.3 |
| Sensitive caller data leaks through logs, clipboard, notifications, or UI | SEC-010–SEC-011; AC-PRN-005, AC-CMP-009, AC-OBS-001, AC-OBS-002, AC-UI-006 | Critical | Redaction, release-log tests, diagnostic containment, clipboard tests | SG-6.2, SG-7.2, SG-9.2 |
| Source manifest differs from shipped merged manifest | S6; NV-002/NV-011 | Critical | Generate and inspect Pulse debug/release merged manifests | SG-0.3 |
| Endpoint is reachable but stale, malformed, or unauthenticated | SEC-005–SEC-007; NV-006; AC-NET-005, AC-NET-006, AC-NET-009 | High | Controlled retrieval, freshness metadata, signature/fixture tests, fail-closed sync | SG-0.5, SG-8.2 |
| Koin binding is mistaken for production execution | S13 DC-005; S14 D-006; AC-SRC-009, AC-DI-002 | High | Trace callers from Android entry points and test the actual service boundary | SG-1.3, SG-2.1 |
| Permission rationale or revocation behavior is wrong on device | SEC-015; NV-010 | High | Instrumented permission matrix across API levels | SG-6.3 |
| Dependency graph changes unexpectedly through transitive resolution | DEP-R-001–DEP-R-005; NV-001 | High | Capture reports, lock/verify dependencies, and diff approved graphs | SG-0.2, SG-1.1 |
| Branch rules do not require the intended checks | W-006–W-011; NV-007 | High | Inspect rulesets and compare required checks with workflow outputs | SG-0.6, SG-1.2 |
| Textual grep falsely declares code dead | S13; AC-LAY-006; NV-009 | Medium | Use compiler/static-analysis or runtime evidence before deleting code | SG-1.3, SG-8.1 |

## Final release-readiness gate list

A release candidate is blocked until each item is green or has an explicit approved exception. An exception does not convert an unverified property into a verified one. [Appendix C, all rules in Appendix A]

1. The artifact is built from the intended commit, and all evidence names that exact SHA. [AC-BLD-013, AC-QG-008]
2. The resolved dependency reports for compile, runtime, unit-test, and androidTest configurations are archived and match the approved graph. [AC-BLD-002, AC-BLD-003, AC-BLD-013]
3. Dependency integrity controls are active, reproducible, and reviewed. [AC-BLD-001, AC-BLD-002, AC-BLD-014]
4. Debug and release Pulse merged manifests are archived and reviewed independently. [AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-010, AC-DAT-007, AC-DAT-008, AC-NET-001]
5. Release signing uses the intended release key and has no debug-signing fallback. [SEC-001, AC-BLD-005, AC-BLD-006]
6. Release shrinking and obfuscation complete with required runtime tests. [S1-027–S1-028, AC-BLD-004]
7. Room migrations 1→2→3→4 pass, schema JSON matches version 4, and data preservation is demonstrated. [AC-DAT-001, AC-DAT-002, AC-DAT-003]
8. Runtime SQLCipher encryption, wrong-key rejection, Keystore protection, and invalidation recovery are evidenced on a named environment. [AC-DAT-004, AC-DAT-005, AC-DAT-006]
9. Backup and data-extraction tests show database and secure preferences cannot be restored in a way that bypasses key protection. [AC-DAT-007, AC-DAT-008]
10. Room is authoritative, Bloom is non-authoritative, and post-commit ordering holds under failure and concurrency. [AC-SRC-001, AC-SRC-002, AC-SRC-007]
11. Source lifecycle transitions, protected deletion, Contacts import boundaries, disabled-source filtering, and freshness states pass below the UI. [AC-SRC-001, AC-SRC-003, AC-SRC-004, AC-SRC-005, AC-SRC-006, AC-NET-009, AC-THR-003]
12. Exact, pattern, conflicting, gray-zone, malformed-input, exception, and deadline cases follow the written precedence matrix. [AC-PRN-001, AC-PRN-003, AC-SRC-001, AC-SRC-007, AC-SRC-012, AC-STC-003]
13. The 3.5-second screening deadline and 2-second post-response persistence bound are measured under constrained conditions. [AC-STC-003, AC-STC-004, AC-QG-007]
14. Startup timeout and partial seeding are observable and safe. [AC-SRC-011, AC-STC-006]
15. WorkManager interval, constraints, uniqueness, retry, boot, update, and disabled-source behavior pass. [AC-CMP-007, AC-NET-004, AC-SRC-005]
16. Permissions, rationale, denial, revocation, merged-manifest access control, and deep links pass device tests. [AC-CMP-001, AC-CMP-004, AC-CMP-005, AC-PRN-004, AC-UI-002]
17. Sensitive values are absent from release logs, notifications, clipboard paths, diagnostics, and unapproved UI. [AC-PRN-005, AC-CMP-009, AC-OBS-001, AC-OBS-002, AC-UI-006]
18. The screen-capture policy is documented and tested for every sensitive screen. [AC-UI-003]
19. MASVS/MASTG versions and exact selected test identifiers are pinned, with evidence mapped to AC rules and the commit. [Appendix B, AC-THR-001, AC-QG-008]
20. CI distinguishes passed, failed, and skipped jobs; no skipped job is represented as successful. [AC-BLD-003, AC-BLD-009, AC-QG-001, AC-QG-003, AC-QG-008]
21. Branch protection and required checks are verified from repository settings. [AC-BLD-009]
22. No critical rule remains `NON-COMPLIANT` or `BLOCKED-ON-VERIFICATION` without a documented, approved exception. [Appendix C, all rules in Appendix A]

## Phase 10 — Items adopted from the Development Programme review

Added after the programme documents (`SIGNALGATE-PULSE-DEVELOPMENT-PROGRAMME`, Build Plan Rev B and Phase R bundle) were checked against this branch's source. They describe `consumer-v1` at `27dc736` plus an uncommitted snapshot, which is a different line from this branch, so nothing below was copied on trust. Each step lists evidence read from this branch (`path:line`) and its programme reference. Where a step overlaps an `SG-` step it extends that step instead of duplicating it. All steps start as NOT STARTED; per the ledger rule, none is closed until the owner confirms closure.

### Findings fixed in the change set that introduced this phase

- F-1: Workflow triggers were split across two branches. `pulse-ci.yml` ran only for the test bed, while `dependency-scan`, `metrics`, `pulse-instrumented-tests`, `secret-scan`, both `sqlcipher-461-*` and `wp-2-build-gates` ran only for `consumer-v1`, so the test bed never ran them. All of them now run for the test bed.
- F-2: `device-capture.yml` had a `pull_request` trigger with no branch filter, so it would have run for a pull request into any branch, `consumer-v1` included. It is now filtered to the test bed.
- F-3: `pulse-instrumented-tests.yml:13` said `pulse-ci.yml` still has `continue-on-error`; no workflow contains that key. Comment corrected (programme item C-6).
- Policy now enforced by `scripts/check-workflow-branches.sh` (run by `governance-tests.yml`): nothing in `.github/workflows` can run on `consumer-v1`, whether by naming it, by omitting a branch filter, by `schedule:` or `workflow_run:`, or by a checkout pinned to it. Consequence: the `build-release` job in `pulse-ci.yml` (conditioned on a push to `consumer-v1`, line 115) cannot run, so release builds stay manual until live-branch automation is enabled on purpose, in a PR that also changes the checker. `wp-2-build-gates.yml` still uses `origin/consumer-v1` as the diff baseline, which is correct.

### AP-10.1 Close AC-BLD-007 (unpinned actions)

- **Goal:** Every third-party action is pinned to a full commit SHA.
- **Evidence:** `.github/workflows/dependency-scan.yml:20,35,41` use `actions/checkout@v4`, `github/codeql-action/upload-sarif@v3`, `actions/upload-artifact@v4`; every other `uses:` line in the workflows is already a 40-hex SHA. Contract AC-BLD-007 is NON-COMPLIANT (W-002).
- **Exact tasks:** Look up the real SHA for each tag (never guess), pin with a trailing `# vN` comment, add `scripts/check-action-pins.sh` and run it from `governance-tests.yml` and `pulse-ci.yml`.
- **Files:** `dependency-scan.yml`; new `scripts/check-action-pins.sh`; new `scripts/tests/test_action_pins.sh`.
- **Tests first:** fixture workflows (pinned passes, tag fails, SHA with comment passes).
- **CI gate:** the script passes on the repository. **Size:** S. **Source:** programme T-105; AC-BLD-007.
- **Implementation status (2026-12-15):** `dependency-scan.yml` now pins `actions/checkout@11d5960a326750d5838078e36cf38b85af677262`, `github/codeql-action/upload-sarif@107d1bed955603d0450c957e04541fd3660ec063` and `actions/upload-artifact@ea165f8d65b6e75b540449e92b4886f43607fa02`; `security-events: write` moved to the job. Added `scripts/check-action-pins.sh` and `scripts/tests/test_action_pins.sh`; run in `governance-tests.yml` and `pulse-ci.yml`. Local check: all 64 action references use a full commit SHA. CI on `2a5bc3d`: Governance Tests run `49525281145` and Dependency and CVE Scan run `49525281115` succeeded; Pulse Consumer CI debug job `152475111255` passed the `Check action SHA pins` step.

### AP-10.2 Exercise R8 on pull requests

- **Goal:** A minified release build runs before merge, not only after.
- **Evidence:** `assemblePulseRelease` runs in `pulse-ci.yml:164` inside a job conditioned on a push to `consumer-v1` (`pulse-ci.yml:115`), and in the dispatch-only `crash-diagnostic.yml:163`. Under the trigger policy above the `pulse-ci.yml` release job cannot fire at all. `build.gradle:72-92` fills `signingConfigs.release` only when `RELEASE_KEYSTORE_PATH` is set, and its comment states that an unset environment intentionally fails the release build, so a PR job cannot simply run the existing release type.
- **Exact tasks:** Add a CI-only build type (initialised from `release`, same R8 settings, debug signing) or an equivalent switch, and build it on pull requests. Keep the real release type failing loudly when secrets are missing.
- **Files:** `pulse-ci.yml`; `android/app/build.gradle`. **Tests first:** the job fails when a keep-rule is deliberately removed on a scratch branch. **Size:** M. **Source:** programme T-405.

### AP-10.3 16 KB page-size evidence for the SQLCipher native libraries

- **Evidence:** `scripts/check-16kb-alignment.sh` exists and is called only by `sqlcipher-461-candidate.yml`. `build.gradle` declares 4.5.5; 4.6.1 is forced only by an init script in the two `sqlcipher-461-*` workflows. No ledger entry records a result.
- **Exact tasks:** Run the script for 4.5.5 and 4.6.1, record both results in a ledger entry, decide whether to move `build.gradle` to 4.6.1, then wire the check into `pulse-ci.yml`.
- **Owner decision:** keep 4.5.5 or adopt 4.6.1. **Size:** S. **Source:** programme T-414.

### AP-10.4 Release identity

- **Evidence:** `android/app/build.gradle:15-16` hard-code `versionCode 1` and `versionName "1.0.0"`.
- **Exact tasks:** Derive `versionCode` from a CI counter, take `versionName` from the tag, and fail the release job if they disagree. **Owner decision:** numbering scheme.
- **Tests first:** a shell or Gradle test of the derivation. **Size:** S–M. **Source:** programme T-415.

### AP-10.5 Permission register gate

- **Evidence:** the source manifest has 11 `uses-permission` elements (`AndroidManifest.xml` lines 5-9, 15, 16, 20, 23, 26, 55); no script or workflow compares them to any register.
- **Exact tasks:** Owner audit of each permission, a register file, and `scripts/check-permissions.sh` that fails when the manifest set differs from the register. Overlaps SG-6.3 (verify and minimize permission flows): do this as its enforcement half.
- **Files:** new register file; new `scripts/check-permissions.sh` and test. **Size:** S plus owner time. **Source:** programme T-401, T-402.

### AP-10.6 CODEOWNERS and toolchain alignment

- **Evidence:** `.github/CODEOWNERS` is absent. JDK distributions differ across workflows (`zulu` in `crash-diagnostic.yml`, `device-capture.yml`, `pulse-instrumented-tests.yml`; `temurin` elsewhere); `java-version` was not compared here.
- **Exact tasks:** Add `CODEOWNERS` for the governance files and gate scripts; choose one JDK distribution and version for all workflows. Overlaps SG-0.6 (repository rulesets). **Size:** S. **Source:** programme T-407.

### AP-10.7 Remove unused navigation artifacts

- **Evidence:** `android/app/build.gradle:210-211` declare `navigation-fragment-ktx` and `navigation-ui-ktx`; no file under `android/app/src` imports `androidx.navigation.fragment` or `androidx.navigation.ui`.
- **Exact tasks:** Remove both in a PR of their own; verify with the SG-0.2 dependency report that nothing else changes. **Size:** XS. **Source:** programme T-106.

### AP-10.8 One owner for the "sync all sources" action

- **Evidence:** `syncAllSources()` is defined in both `DashboardViewModel.kt:203` and `SourcesViewModel.kt:111`; `SourcesScreen.kt:54` calls one of them.
- **Exact tasks:** Decide which ViewModel owns it, remove the other, add a test. **Size:** S. **Source:** programme T-417.

### AP-10.9 Test that the audit write survives cancellation

- **Evidence:** no test under `android/app/src/test` or `androidTest` mentions `NonCancellable`; Contract AC-STC-004 requires NonCancellable audit persistence.
- **Exact tasks:** Add a test that cancels the service scope mid-persist and asserts the audit row is still written. Adding a test changes the exact JVM total (166 per the 2026-12-02 ledger entry) in `wp-2-build-gates.yml`, `check-test-integrity.sh` and `Source-Of-Truth.md` in the same PR.
- **Size:** S. **Source:** programme T-208b; `CONTRACT-CLAUSE-SECURITY-FAILURE.md` §6.2.

### AP-10.10 Startup and screening time budget (extends SG-3.3 and SG-5.3)

- **Evidence:** `MainApplication.kt:110` sets `DATABASE_INIT_BUDGET_MS = 2_000L`; the comment at `:98` records that 2,000 + 3,500 ms exceeds the 5,000 ms Telecom window on paper. The clause file records that dependency resolution before the 3,500 ms clock is unbounded.
- **Exact tasks:** Measure cold-start and screening time on a physical device (three runs) before deciding. Then owner decision on the split; require setup + decision + overhead + margin below 5,000 ms; resolve dependencies inside the timed region.
- **Owner decision:** the budget split. **Size:** M–L. **Source:** programme T-201 to T-206; clause §6.1.

### AP-10.11 Show screening failures to the user (owner decision first)

- **Evidence:** under `android/app/src/main/java/com/signalgate/pulse/ui/` the string `SECURITY_FAILURE` appears only in `notifications/PulseHapticsController.kt`; no Recent Calls rendering exists.
- **Exact tasks:** Owner picks the wording and whether a 7-day failure count belongs in Settings; then implement and test. Overlaps SG-6.2. Failure counts must not be presented as an attack signal (clause §1, §6.5).
- **Size:** M. **Source:** programme T-416; clause §7.1, §7.2.

### AP-10.12 Decide the caller-number debug log (extends SG-7.2)

- **Evidence:** `CallScreeningEngine.kt:76` logs the sanitized and normalized number with `Timber.d` and no `BuildConfig.DEBUG` check. `ReleaseTree` (`MainApplication.kt:247`) drops everything below WARN, so the line is not emitted by release builds as configured. **2026-12-15:** the separate `PendingCardRepository` phone-number log was removed during security hardening; this decision for `CallScreeningEngine` remains open.
- **Exact tasks:** Owner chooses between recording a debug-only exception (scope, owner, expiry) and redacting. If an exception is chosen, gate the line on `BuildConfig.DEBUG` and add a drift rule that allows exactly that line. The other lineage chose an exception (its EX-06); that decision is not recorded on this branch and is not assumed.
- **Size:** S. **Source:** programme T-110, T-413.

### AP-10.13 Quality toolchain and supply-chain extras

- **Evidence:** none of `.editorconfig`, detekt, ktlint, Kover or JaCoCo exists under `android/` or `android/app/build.gradle`; the Build Plan has no SBOM step (SG-1.2 covers APK/AAB hashes only).
- **Exact tasks:** Add `.editorconfig` and one linter, and a coverage report, report-only first; add SBOM generation, report-only first. Promote a gate to blocking only after one clean cycle as non-blocking.
- **Size:** M. Schedule after SG-9.3. **Source:** programme §1.2.

### AP-10.14 Verified absent on this branch (owner scheduling)

| Gap | Evidence read here |
|---|---|
| Crash or error reporting | no Crashlytics, Sentry or ACRA dependency in `build.gradle` |
| Baseline profile / macrobenchmark | no such module or plugin |
| Localization | `res/` contains `drawable`, `values`, `xml` only |
| Threat model document | no `THREAT-MODEL*` file |
| Data retention logic | no match for "retention" in `src/main` Kotlin |

Each is a product or documentation decision for the owner; none blocks the SG phases.

### Task C follow-ups (owner decisions, 2026-12-15)

#### AP-10.15 Production certificate SHA-256 validation (separate change)

- **Goal:** Prove that the release APK is signed by the intended certificate, not only by a certificate whose DN is not `CN=Android Debug`.
- **Evidence:** `pulse-ci.yml` `build-release` only rejects a signer DN containing `CN=Android Debug`; `scripts/prepare-release-signing.sh` states that a certificate-digest check is not implemented. Task B assessment §8 and the Task C Stage 1 inspection record the same gap. The owner approved this check on 2026-12-15 as a separate change, not in Task C.
- **Exact tasks:** Add a non-secret repository variable, provisionally `RELEASE_CERT_SHA256`, holding the expected release signer certificate SHA-256 digest. Normalise the variable and `apksigner verify --print-certs` output: remove whitespace, use lowercase hexadecimal, and require exactly 64 hex characters. Fail closed when the variable is absent or malformed, when the APK has no signer, or when the signer digest differs. Do not add a fallback or a skip path. Keep the existing debug-key rejection and keep the signed APK out of artifacts.
- **Rotation and review:** Certificate rotation updates the variable and the workflow in a reviewed pull request by the owner. Record the old and new fingerprints and the reason in `PROJECT_LEDGER.md`. Changing the variable requires owner approval; the variable is non-secret, and the check covers certificate identity only.
- **Files:** `.github/workflows/pulse-ci.yml` and any other release-producing workflow; a small shared verifier script and its shell test if the check is shared. **Tests first:** digest-format normalisation, matching signer, mismatched signer, missing signer, missing variable, and malformed variable. **Size:** S–M. **Source:** Task B §8; Task C Stage 1 inspection and review; owner decision 2026-12-15.
- **Implementation status (2026-12-15):** implemented in `scripts/check-release-signer.sh` with shell test `scripts/tests/test_release_signer.sh`; called from `pulse-ci.yml` (`build-release`) and `crash-diagnostic.yml` (`crash-diagnostic-release`). The non-secret repository variable `RELEASE_CERT_SHA256` is set to the observed release signer certificate SHA-256 `d80c28634998e96c6521f4acb96d491894bb391c7f9a486ab53fe87bc924095e`. Run `49473682759` attempt 4 passed: release job `152440511045` logged `Release signer certificate SHA-256 matches RELEASE_CERT_SHA256.`, and mapping-verify job `152442437759` passed. The release-signing scripts were also hardened so passwords are not written to `GITHUB_ENV` and the keystore is removed by `--cleanup` after the build.

#### AP-10.16 R8 release cold-start verification (deferred)

- **Goal:** Prove that the minified release APK loads the native SQLCipher library and starts the app at runtime, not only that the mapping keeps the expected classes.
- **Evidence:** Task B §8 marks release R8 runtime behaviour NOT VERIFIED. The existing instrumented workflows test the debug variant only. Owner decision 2026-12-15: defer this work unless R8 runtime behaviour becomes a release blocker.
- **If it becomes a release blocker:** run the release APK in a separate downstream job after the release build, on a pinned emulator action SHA. Do not upload the release APK. Record the release-signing secrets exposed to that job and keep the verification job separate from the signing decision. Run a narrow smoke test, scrub logs, and forbid artifacts that could contain signing material. Do not use `continue-on-error`, `|| true` or `set +e`.
- **Files:** release workflow and a smoke script if approved. **Size:** M. **Source:** Task B §8; Task C Stage 1 review; owner decision 2026-12-15.

#### AP-10.17 Process-termination persistence test (deferred to a test-code task)

- **Goal:** Prove that a committed encrypted write survives process termination and a cold reopen.
- **Evidence:** no test kills the app process; Task B §7 marks this NOT VERIFIED. `SecurityUtils.kt:175` persists the wrapped passphrase with asynchronous `apply()`, which is a pre-existing risk. Owner decision 2026-12-15: defer this to a separate test-code task.
- **Exact tasks:** first define the lifecycle semantics: force-stop versus process kill, fresh install versus existing database, SQLCipher key persistence, the expected state after restart, the emulator/API matrix, and cleanup/repeatability. Then add an isolated instrumented test that writes data, terminates the process, reopens the database and checks the data. Do not change the 166-test JVM expected count to make a gate pass; adding an instrumented test must keep `scripts/check-test-integrity.sh` intact. **Size:** M. **Source:** Task B §7 and §10 row 13; Task C Stage 1 review; owner decision 2026-12-15.
- **Implementation status (2026-12-15):** implemented in `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/ProcessDeathPersistenceTest.kt` and the two-phase force-stop harness in `scripts/check-sqlcipher-16kb-runtime.sh`. The semantics are recorded in that script: `pm clear` fresh data, production SQLCipher database, force-stop, cold reopen, marker cleanup, API 35 x86_64 16 KB emulator only. The test is skipped without the harness argument in the normal connected suite. Run `49473682883` attempt 2 (job `152304002714`, artifact `16849086515`) passed on the API 35 x86_64 16 KB emulator: write phase `OK (1 test)`, host force-stop, new-process verify phase `OK (1 test)`. **PASS (c) for force-stop; `SIGKILL`, power loss and physical/arm64 devices stay NOT VERIFIED.**

### Task C security review fixes (2026-12-15)

- **High — signing secrets:** `scripts/prepare-release-signing.sh` writes only `RELEASE_KEYSTORE_PATH` to `GITHUB_ENV`, removes the keystore and CSR on failure, and has `--cleanup`; both release workflows pass credential secrets in the build step env and run cleanup with `if: always()`. Shell test 36/36; failed 12 cases before the fix.
- **Medium — manifest timestamp:** `ArtifactAuthenticityVerifier` binds `algorithm`, `signedAt` and payload in a domain-separated signed message; replay with edited `signedAt` is rejected by the existing test class (166 JVM tests unchanged). Live producer compatibility is NOT VERIFIED (no producer in repository).
- **Medium — diagnostic logs:** `PendingCardRepository` no longer logs phone numbers; `scripts/redact-phone-numbers.sh` filters dashed, spaced, parenthesized and international numbers; launch and device capture scripts use it before artifacts are uploaded. Tests: `scripts/tests/test_redaction.sh`.
- **Medium — dependency workflow:** actions pinned (see AP-10.1), permissions least-privilege, `scripts/check-action-pins.sh` gate added.
- **Low/Medium — manifest and comments:** `allowBackup=false`; `PhoneStateReceiver` `exported=false`; `SyncBootReceiver` requires `RECEIVE_BOOT_COMPLETED` permission; `manifest-register.txt` updated; stale signing and Room comments in `build.gradle` corrected.
- **Low/Medium — AAR checksum:** `scripts/check-16kb-alignment.sh` verifies the downloaded Maven AAR SHA-256 against the published `.sha256`; test `scripts/tests/test_16kb_checksum.sh`.
- **CI evidence (2026-12-15, class c):** Pulse Consumer CI run `49525281126` on `2a5bc3d` succeeded: debug job `152475111255` (166 JVM tests, lint, action pins), release job `152478455640` (signing prep, build, cleanup log, signer digest match, 16 KB alignment), mapping verify `152480672645`. Pulse Instrumented Tests `49525281071` and 16 KB runtime `49525281072` attempt 1 (49 connected tests, process-death write/verify `OK (1 test)`) succeeded. Governance `49525281145`, Dependency `49525281115`, Secret Scan `49525281148` succeeded. Compose Metrics `49525281101` attempt 1 failed on Maven Central HTTP 429 (infrastructure); attempt 2 passed (job `152481234263`).
- **Still NOT VERIFIED (unchanged):** physical/arm64 16 KB device, `SIGKILL`/power loss, direct 1→4 upgrade, `PRAGMA integrity_check`, Keystore invalidation at runtime, release APK on a device, and live FTC mirror manifest signed with the new message.

### Out-of-scope items reviewed for build inclusion (2026-12-15)

The assessment `docs/SQLCIPHER-461-COMPATIBILITY-ASSESSMENT.md` lists findings under "Observed, not actioned", the contract Appendix D lists exclusions, and Phase 10 lists programme items not adopted. Each was checked for a valid, useful reason to be in this build plan.

| Item (source) | Valid build reason? | Decision |
|---|---|---|
| `SecurityUtils.kt:175` writes the wrapped passphrase marker with asynchronous `apply()` (assessment Observed) | Yes: process death can lose the marker and send the next start into reset/crash-loop; AP-10.17 tests process death | Included as AP-10.18 |
| Fail-open `\|\| true` in `device-capture.yml:38` and `generate-room-schema.yml:45,48` (assessment Observed) | Yes: fail-open pattern against the build rule; can mask a failed check | Included as AP-10.19 |
| 4.6.1 init-script override still present in `sqlcipher-461-candidate.yml` and `sqlcipher-461-instrumented.yml` (assessment Observed) | Yes: duplicate version source can hide a declaration regression | Included as AP-10.20 |
| Blanket `net.zetetic.database.**` ProGuard keep (assessment Observed) | Yes: blocks shrinking/obfuscation of a third-party package; 4.6.1 AAR ships its own rules; release behavior needs evidence | Included as AP-10.21, gated on AP-10.16 |
| `sqlcipher_mlock: mlock() returned -1 errno=12` in emulator logs (assessment Observed) | Yes: runtime memory-lock error on the SQLCipher path; link to the attempt-1 flake is unproven | Included as AP-10.22 investigation |
| Release branch had no workflow trigger; release builds run on the test bed (assessment Observed) | Read-only PR checks and required checks now run on pull requests into `consumer-v1` under D-7 (2026-12-17); release builds stay manual on the test bed | Tracked by AP-10.2, SG-1.2, SG-0.6; D-7 decided 2026-12-17 |
| Compose Metrics attempt 1 failed on Maven Central HTTP 429 (assessment Observed) | Yes as a CI reliability observation; not a source defect | Left out of build tasks; ledger records the infrastructure failure and the successful retry; no gate weakened |
| `docs/manifest-register.txt` has no document register counterpart (assessment Observed) | No build impact | Left out |
| Fixed 2026-12-15 security review findings (assessment Observed) | Closed | Not applicable |
| FTC/FCC server infrastructure (contract Appendix D) | External service; already covered by live endpoint check in SG-0.5 and AC-NET-009 | Left out; cannot be built here |
| Android OS and OEM Telecom behavior (contract Appendix D) | External platform behavior; device evidence is already in SG-0.4/SG-9.1 and stays NOT VERIFIED | Left out; not buildable |
| Repository-root files and root documentation (contract Appendix D) | Evidence boundary excludes root files by SG-0.1 | Left out; keep excluded |
| Legal/EULA wording (contract Appendix D) | Product/legal decision, not a build control | Left out; owner/product decision |
| UI visual design (contract Appendix D) | No build or security requirement | Left out |
| Store listing and Play Console policy (contract Appendix D) | Release administration, not code build | Left out |
| Physical-device certification (contract Appendix D) | External certification; build plan already tracks physical-device evidence as NOT VERIFIED | Left out as certification; device evidence remains in SG-0.4/SG-9.1 |
| `docs/archive/lineage-b/` items (Phase 10 not adopted) | Missing source files and different lineage; installer would overwrite the contract | Left out unless owner chooses specific items in D-8 |
| Crash reporting, baseline profile, localization (AP-10.14) | Optional/product features; contract AC-OBS-003 is satisfied by having no telemetry SDK | Left out unless owner schedules them |
| Data retention logic absent (AP-10.14; assessment/Review finding) | Yes: AC-DAT-010 and AC-OBS-004 are MUST rules; call log currently has no production retention caller | Included as AP-10.23 |
| Threat model document absent (AP-10.14) | Yes: AC-THR-001 requires a versioned threat model in the repository | Included as AP-10.24 |

### AP-10.18 Persist the wrapped passphrase with a synchronous commit

- **Goal:** Stop losing the passphrase marker when the process dies between `apply()` and disk write.
- **Evidence:** `SecurityUtils.kt:170-175` uses `prefs.edit()...apply()`; assessment "Observed, not actioned" lists the same risk; AP-10.17 tests process death.
- **Exact tasks:** Replace `apply()` with `commit()` (or an equivalent synchronous write) in `generateAndPersistPassphrase`, check the boolean result, and add/keep a process-death test through AP-10.17. Do not add a plaintext fallback. **Files:** `SecurityUtils.kt`; related tests. **Tests first:** failed-commit and reopen-existing-database behavior. **Size:** S. **Source:** assessment Observed; AP-10.17.

### AP-10.19 Remove fail-open `|| true` from build and diagnostic workflows

- **Goal:** Remove the two remaining workflow fail-open patterns recorded as observed.
- **Evidence:** `device-capture.yml:38` runs `shellcheck scripts/capture-device-behavior.sh || true`; `generate-room-schema.yml:45,48` run `find ... || true`.
- **Exact tasks:** Make the ShellCheck advisory line fail closed or move the advisory report to a step whose non-blocking purpose is explicit and tested; make schema discovery fail when expected files are absent; add a small regression check if these patterns can recur. **Files:** both workflows; governance test if added. **Tests first:** a source scan that rejects new `|| true` in workflows. **Size:** S. **Source:** assessment Observed; build rule.

### AP-10.20 Remove redundant 4.6.1 init-script override from candidate workflows

- **Goal:** Keep one source of truth for the SQLCipher version.
- **Evidence:** `sqlcipher-461-candidate.yml` and `sqlcipher-461-instrumented.yml` force 4.6.1 through a Gradle init script although `android/app/build.gradle:183` now declares 4.6.1; assessment "Observed, not actioned".
- **Exact tasks:** Remove the init-script override from both workflows and record the run evidence on the declared dependency; decide whether the duplicate candidate workflows are retained or retired in a later change. **Files:** both workflows; evidence docs. **Size:** S. **Source:** assessment Observed; AP-10.3.

### AP-10.21 Remove the redundant blanket SQLCipher ProGuard keep after runtime evidence

- **Goal:** Reduce release size/obfuscation surface without risking JNI name lookup.
- **Evidence:** `proguard-rules.pro` keeps `net.zetetic.database.**`; 4.6.1 AAR now ships its own rules; assessment "Observed, not actioned".
- **Exact tasks:** Wait for AP-10.16 release R8 cold-start verification. Then remove the blanket keep in a separate change, keep the explicit JNI identity checks in `pulse-ci.yml`, run release R8 mapping, 16 KB, signer and emulator launch checks, and keep a rollback commit. **Size:** S–M. **Source:** assessment Observed; AP-10.16; AC-BLD-004.

### AP-10.22 Investigate the `sqlcipher_mlock` `errno=12` observation

- **Goal:** Determine whether the memory-lock error affects runtime reliability on 16 KB/arm64 or physical devices.
- **Evidence:** API 35 x86_64 16 KB emulator logcat shows `sqlcipher: ERROR MEMORY sqlcipher_mlock: mlock() returned -1 errno=12` on both attempts of run `49444106450`; no causal link to the attempt-1 crash is proven.
- **Exact tasks:** Reproduce with controlled logcat on the API 35 x86_64 16 KB emulator and a physical/arm64 16 KB device; record memory limits and process state; decide whether a mitigation or documentation change is needed. This is an investigation; do not suppress the log. **Size:** S investigation. **Source:** assessment Observed; SG-3.2; SG-9.3.

### AP-10.23 Define and enforce retention windows

- **Goal:** Enforce the contract's retention requirement for call log and sync history.
- **Evidence:** `AC-DAT-010` and `AC-OBS-004`; DAO retention methods exist (`DAO-003`, `DAO-005`) but have no production caller and no policy values; the ledger open item asks whether a 14-day/250-entry rule exists and the audit found none.
- **Exact tasks:** Owner sets the windows in decision D-11; wire `deleteOldCallLogs`, `deleteOldSyncHistory` and dismissed cleanup to a worker or defined startup path; add unit/instrumented tests for boundary dates and counts; record values and evidence. **Size:** M. **Source:** AP-10.14; AC-DAT-010; AC-OBS-004.

### AP-10.24 Create the versioned threat model

- **Goal:** Satisfy the contract requirement for a repository threat model.
- **Evidence:** `AC-THR-001` requires assets, actors, trust boundaries, STRIDE and abuse cases; no threat model file exists on this branch (`AP-10.14`).
- **Exact tasks:** Add the threat model under `docs/` (not `docs/audit/`), cover assets/actors/trust boundaries/STRIDE/abuse cases for the four sources and local storage, and update it when a trust boundary changes. **Size:** M documentation/security. **Source:** AP-10.14; AC-THR-001.

### Programme items deliberately not adopted

- Version identity files, data export/delete, the EX-06 log line, `PRE-PLAY-CHECKLIST.md` and the Gradle tripwire come from a snapshot (`1b38a22`) whose files are absent here (`android/version.properties`, `PRE-PLAY-CHECKLIST.md` do not exist). Bringing them in is a separate owner decision.
- Owner decisions D3-LEDGER, D12, D17 and D18 are recorded only in the other lineage's bundle. They are not recorded on this branch and are not assumed.
- The bundle installer `install-phase-r.sh` must not be run on this branch: it expects history this branch lacks and would overwrite `Architecture-Contract.md` and `Source-Of-Truth.md` with the other lineage's documents.

## Proposed AC citation re-derivation for R-1

> **Status: proposed, owner review open.** The plan's earlier `AC-0nn` identifiers are not defined in the installed 101-rule `Architecture-Contract.md`. Each step's contract citations were re-derived from the step's tasks and the rule text of the 101-rule contract, and the old citations were replaced with the derived rule IDs. The old numbers are shown below without the `AC-` prefix so they are not mistaken for current rule identifiers. This table is a proposal; the owner must approve or correct it before the citations are used as a requirement link. `scripts/check-contract.sh --plan Build-Plan.md` now verifies only that every cited `AC-XXX-NNN` identifier is defined in the contract.

| Step | Old identifiers cited (numbers only) | Proposed 101-rule citations |
|---|---|---|
| SG-0.1 Freeze the audited baseline and evidence boundary | 006, 014, 047, 050, 057 | AC-BLD-013, AC-QG-008 |
| SG-0.2 Investigate the resolved dependency graph before changing dependencies | 045, 046, 057 | AC-BLD-001, AC-BLD-002, AC-BLD-003, AC-BLD-013, AC-BLD-014 |
| SG-0.3 Investigate merged manifests and release variant behavior | 009–011, 029, 031, 048 | AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-004, AC-CMP-005, AC-CMP-010, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-PRN-004 |
| SG-0.4 Investigate pinned-commit instrumented execution and device behavior | 001, 004, 015, 018, 021, 023, 030, 032, 036, 051, 053 | AC-QG-001, AC-QG-003, AC-QG-007, AC-STC-003, AC-STC-004, AC-STC-005, AC-DAT-003, AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-SRC-001, AC-SRC-002, AC-SRC-007, AC-SRC-011, AC-CMP-005 |
| SG-0.5 Investigate remote-source availability and freshness | 024, 028, 056 | AC-NET-001, AC-NET-003, AC-NET-004, AC-NET-005, AC-NET-006, AC-NET-007, AC-NET-008, AC-NET-009, AC-THR-002 |
| SG-0.6 Investigate repository rulesets and required checks | 047, 049, 057 | AC-BLD-008, AC-BLD-009, AC-BLD-010, AC-QG-003, AC-QG-008 |
| SG-1.1 Make dependency integrity reproducible | 045–047 | AC-BLD-001, AC-BLD-002, AC-BLD-003, AC-BLD-013, AC-BLD-014, AC-QG-006 |
| SG-1.2 Make CI provenance and release execution explicit | 047, 048, 050, 051, 057 | AC-BLD-003, AC-BLD-004, AC-BLD-005, AC-BLD-010, AC-QG-001, AC-QG-003, AC-QG-008 |
| SG-1.3 Correct audit and documentation evidence labels | 006, 020, 038, 040, 052, 054 | AC-LAY-003, AC-LAY-006, AC-SRC-009, AC-DAT-001, AC-DAT-003 |
| SG-2.1 Enforce the actual single-module layered boundaries | 012–014, 038, 040 | AC-LAY-001, AC-LAY-006, AC-DI-001, AC-DI-002, AC-SRC-009, AC-STC-001 |
| SG-2.2 Make the authoritative decision boundary explicit | 001, 004, 036 | AC-SRC-001, AC-SRC-002, AC-SRC-007 |
| SG-3.1 Repair Room schema evidence and migration coverage | 019, 020, 050, 051 | AC-DAT-001, AC-DAT-002, AC-DAT-003 |
| SG-3.2 Verify SQLCipher runtime and Keystore invalidation behavior | 021–023, 056, 057 | AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-DAT-007, AC-PRN-004 |
| SG-3.3 Make startup seeding timeout-safe | 003, 017, 037, 053, 056 | AC-SRC-011, AC-STC-006, AC-PRN-001 |
| SG-3.4 Verify settings as persisted policy, not UI-local state | 002, 013, 019, 043 | AC-DAT-009, AC-SRC-012, AC-UI-005 |
| SG-4.1 Encode the four source lifecycle state machines | 005, 012, 013, 033, 034, 042, 043 | AC-SRC-001, AC-SRC-003, AC-SRC-004, AC-SRC-005, AC-SRC-006 |
| SG-4.2 Enforce Contacts import and protected-source mutation boundaries | 013, 033, 034, 042 | AC-SRC-003, AC-SRC-004, AC-THR-003, AC-NET-007 |
| SG-5.1 Write the complete decision-precedence matrix first | 002, 003, 015, 035, 037, 038 | AC-PRN-001, AC-PRN-002, AC-PRN-003, AC-SRC-001, AC-SRC-007, AC-SRC-008, AC-SRC-012, AC-STC-003 |
| SG-5.2 Enforce enabled-source filtering at every authoritative lookup | 001, 004, 005, 026, 035, 036 | AC-SRC-001, AC-SRC-002, AC-SRC-005, AC-SRC-007, AC-PRN-003 |
| SG-5.3 Enforce fail-closed screening and bounded callback timing | 003, 015–018, 037, 053, 056 | AC-PRN-001, AC-PRN-003, AC-PRN-005, AC-STC-003, AC-STC-004, AC-STC-005, AC-SRC-008, AC-SRC-011, AC-OBS-001 |
| SG-6.1 Make WorkManager scheduling and sync outcomes testable | 026, 027, 039, 056 | AC-CMP-007, AC-CMP-008, AC-NET-004, AC-SRC-005 |
| SG-6.2 Make notifications privacy-safe and outcome-accurate | 007–009, 037, 055, 056 | AC-CMP-009, AC-CMP-001, AC-PRN-005, AC-PRN-001, AC-OBS-001 |
| SG-6.3 Verify and minimize permission flows | 029–031, 044 | AC-CMP-005, AC-PRN-004, AC-CMP-001 |
| SG-7.1 Enforce route and deep-link policy | 041, 044 | AC-CMP-004, AC-UI-001, AC-UI-002, AC-UI-005 |
| SG-7.2 Contain diagnostics and sensitive UI surfaces | 007, 008, 011, 055, 056 | AC-PRN-005, AC-OBS-001, AC-OBS-002, AC-UI-003, AC-UI-006 |
| SG-7.3 Apply and verify the screen-capture policy | 011, 042, 044 | AC-UI-003, AC-PRN-004 |
| SG-8.1 Run the MASVS/MASTG static audit | 006, 007, 011, 021, 023, 024, 029, 031, 045, 046, 054, 057 | AC-PRN-004, AC-PRN-005, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-NET-005, AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-005, AC-BLD-007, AC-BLD-008, AC-BLD-010, AC-QG-008, AC-LAY-006 |
| SG-8.2 Fuzz screening, parsers, source records, and lifecycle mutations | 003, 005, 024–026, 033, 037, 054, 056 | AC-PRN-001, AC-PRN-003, AC-THR-002, AC-THR-003, AC-NET-005, AC-NET-006, AC-NET-007, AC-NET-008, AC-SRC-001, AC-SRC-002, AC-SRC-003, AC-SRC-005, AC-SRC-006, AC-SRC-011, AC-SRC-012 |
| SG-8.3 Complete the penetration-test checklist | 008, 011, 021, 032, 041, 051, 053, 055, 057 | AC-CMP-001, AC-CMP-002, AC-CMP-003, AC-CMP-004, AC-CMP-005, AC-CMP-009, AC-CMP-010, AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-NET-005, AC-NET-009, AC-UI-002, AC-UI-003, AC-UI-006, AC-PRN-001, AC-STC-003, AC-SRC-008, AC-SRC-011, AC-OBS-001, AC-OBS-002, AC-QG-003 |
| SG-9.1 Measure startup and screening performance under constrained conditions | 015–017, 032, 053, 056, 057 | AC-STC-003, AC-STC-004, AC-STC-006, AC-SRC-011, AC-QG-007 |
| SG-9.2 Implement privacy-conscious observability and incident evidence | 006, 008, 017, 023, 055–057 | AC-OBS-001, AC-OBS-002, AC-OBS-003, AC-OBS-004, AC-PRN-005, AC-DAT-010 |
| SG-9.3 Produce and approve the release candidate | 006, 007, 017, 019, 020, 023, 029, 032, 038, 040, 045, 048, 051–053, 055, 057 | AC-BLD-003, AC-BLD-004, AC-BLD-005, AC-BLD-009, AC-BLD-010, AC-DAT-001, AC-DAT-002, AC-DAT-003, AC-DAT-004, AC-DAT-005, AC-DAT-006, AC-DAT-007, AC-DAT-008, AC-NET-001, AC-NET-009, AC-CMP-004, AC-CMP-005, AC-CMP-009, AC-CMP-010, AC-SRC-001, AC-SRC-002, AC-SRC-007, AC-SRC-011, AC-STC-003, AC-STC-004, AC-STC-005, AC-PRN-001, AC-PRN-005, AC-UI-003, AC-UI-006, AC-OBS-001, AC-OBS-002, AC-OBS-004, AC-QG-001, AC-QG-003, AC-QG-007, AC-QG-008 |

**Mapping notes.** (1) Several old identifiers referred to evidence-provenance, audit-label and artifact-preservation ideas that have no dedicated rule in the 101-rule contract; the closest rules are `AC-BLD-013` (reproducibility), `AC-QG-008` (governance scripts) and `AC-LAY-006` (dead code documented). The owner may add a contract rule instead of using these approximations. (2) `AC-LAY-002` (security-critical code split into separate Gradle modules) is not mapped as satisfied: the project remains one module, as SG-2.1 states. (3) The final release-readiness gate list and the narrative paragraphs were updated with the same derived rules; where no exact rule exists they cite the closest rule and flag the gap here.

## Pre-build readiness (owner gates before any automated build starts)

Found while preparing the test bed. Each item is a check or decision, not work to automate. None is closed until the owner confirms.

- **R-1 The plan's old `AC-0nn` citations are now mapped, pending owner approval.** Status 2026-12-15: the 57 old identifiers were re-derived from the step tasks and the 101-rule contract text. The old citations were replaced with derived `AC-XXX-NNN` IDs, the per-step proposal is recorded in "Proposed AC citation re-derivation for R-1" above, and `scripts/check-contract.sh --plan Build-Plan.md` is now run by Governance Tests. Mechanical citation validity passes. **Still open:** owner review and approval of the proposed mapping, or supply of the document that originally defined the 57 old identifiers (numbers 001 to 057) if one exists. Until the owner approves, the mapping is a proposal, not a requirement link. **Owner direction 2026-12-15:** start SG-0.1 using this proposed mapping; R-1 remains open for spot corrections or a contract amendment where a mapping is approximate (D-9).
- **R-2 Authoritative contract.** Decided on evidence: the installed 101-rule `Architecture-Contract.md` is authoritative. It passes every mechanical check: 101 unique rules, a 101-row gap register whose statuses (42 compliant, 27 non-compliant, 32 blocked) equal its Totals line, a 101-row traceability matrix covering every rule, all four field lines on every rule, no citation of an undefined rule, and every SoT evidence identifier it cites resolves (one cell cites the rule `UI-006` as evidence). The 66-rule candidate is not authoritative: in the file received, 12 of 66 register rows cite SoT identifiers that do not exist (`P-001–P-012`, `DB-001–DB-012`), its statuses (31/11/24) differ from the corrected figures described, its traceability lists MASTG procedure families rather than test identifiers, and it has no counterpart to `AC-SRC-002` (Room authoritative; Bloom may only skip Room on a negative result), on which SG-2.2 depends. A corrected 66-rule file may replace the 101-rule one only if it passes the same checks and a rule-by-rule crosswalk shows that no rule protecting a verified behavior is dropped.
- **R-3 First baseline run.** The workflows have never run on this branch since the trigger change. Push, read every result, and fix or record each failure before automation starts. The expected JVM unit-test total is 166 (ledger, 2026-12-02). **Status 2026-12-15:** baseline evidence is recorded for `2a5bc3d`: Pulse Consumer CI `49525281126`, Pulse Instrumented Tests `49525281071`, 16 KB runtime `49525281072`, Governance Tests `49525281145`, Dependency and CVE Scan `49525281115`, Secret Scan `49525281148` succeeded; Compose Metrics `49525281101` attempt 1 failed on Maven Central HTTP 429 (infrastructure), attempt 2 job `152481234263` succeeded. Test XML artifact `16871213262`: 41 suites, 166 tests, 0 failures, 0 errors, 0 skipped. **Still open:** owner confirmation that R-3 is closed.
- **R-4 Protect the live branch outside the repository.** **FAIL (checked 2026-12-15 with the repository API).** Repository `avignonbo-jpg/Signal-Gate-Pulse` is public with default branch `consumer-v1`. `GET /repos/.../rulesets` returned `[]`; `GET /repos/.../rules/branches/consumer-v1` and `.../test%2Fsqlcipher-4.6.1-candidate` each returned `[]`; the branch-protection endpoint returned HTTP 404 `Branch protection has been disabled on this repository.` for both branches; `GET /repos/.../branches` listed 34 branches, none `protected`. There are no rulesets, no required status checks, no required reviews and no direct-push restriction. Required check names cannot be compared because none are configured. All workflows either trigger on `test/sqlcipher-4.6.1-candidate` or are manual dispatch only; none triggers on `consumer-v1`, so no check currently reports on `consumer-v1`. Adding a required check there without a trigger would block every merge. **Still open:** owner must enable protection/rulesets and a release trigger policy (see open decisions below and R-6), or explicitly accept the risk in writing. R-4 is not satisfied. **Owner direction 2026-12-15:** R-4 remains open, and SG-0.1 started with R-4 open, until the owner sets branch protection. **Update 2026-12-16:** by owner instruction, 25 branches fully contained in `consumer-v1` (`ahead 0` on the compare API) were deleted; each `DELETE /git/refs/heads/<branch>` returned HTTP 204. 9 branches remain: `consumer-v1`, `test/sqlcipher-4.6.1-candidate`, and 7 branches with commits not in `consumer-v1`. The owner asked for branch protection on `consumer-v1` first, then on the test branch, with no-delete and no-force-push. The classic branch-protection endpoint returned HTTP 404 `Branch protection has been disabled on this repository.` on both branches, so protection was set with repository rulesets instead: ruleset `29691805` (`consumer-v1-no-delete-no-force-push`) includes `refs/heads/consumer-v1`; ruleset `29691806` (`test-bed-no-delete-no-force-push`) includes `refs/heads/test/sqlcipher-4.6.1-candidate`. Both are `active`, target `branch`, rules `deletion` and `non_fast_forward`, `bypass_actors: []`, `current_user_can_bypass: never`. Read-back: `GET /rules/branches/consumer-v1` and `GET /rules/branches/test%2Fsqlcipher-4.6.1-candidate` each return `deletion` and `non_fast_forward`; `GET /branches` lists both as `protected=true`. No required status checks, no required review and no push restriction are set, and fast-forward pushes still work. **R-4 remains OPEN and not fully satisfied:** the trigger policy (D-7), required checks and required review are still owner decisions, and no workflow triggers on `consumer-v1`. **Update 2026-12-17 (owner D-7 decision applied):** owner chose: (B) read-only checks on pull requests into `consumer-v1`, core checks required, PR required with admin bypass, release manual. Commit `d294e24` added `consumer-v1` to `pull_request.branches` for `governance-tests.yml`, `secret-scan.yml`, `dependency-scan.yml` and `pulse-ci.yml`; push triggers stay test-bed only and the release build job stays `if: github.event_name == 'push'`. `scripts/check-workflow-branches.sh` now allows `consumer-v1` only for `pull_request` on those four files; `push`, `pull_request_target`, `schedule`, `workflow_run` and a pinned checkout on `consumer-v1` still fail; `scripts/tests/test_workflow_branches.sh` 23/23. PR 26 `pull_request` runs on `d294e24` passed attempt 1: Governance Tests `50072760106` job `154372341946`; Secret Scan `50072760096` job `154372341711`; Dependency and CVE Scan `50072760262` job `154372342528`; Pulse Consumer CI `50072760153` job `154372342090` (`Pulse Debug — Build, Test, Lint`), with `Pulse Release — Build` and `Pulse Release — Verify R8 Mapping Artifact` skipped. Ruleset `29691805` (`consumer-v1`) was updated (HTTP 200) to add `pull_request` (approvals 0, merge/squash/rebase) and `required_status_checks` with contexts `Governance scripts and workflow trigger rules`, `Gitleaks`, `OWASP Dependency-Check`, `Pulse Debug — Build, Test, Lint` (strict branch-up-to-date not required), plus bypass actor `RepositoryRole` `5` (admin) with `always` (`current_user_can_bypass: always`). Ruleset `29691806` (test branch) stays deletion and non-fast-forward. Read-back: `GET /rules/branches/consumer-v1` returns `deletion`, `non_fast_forward`, `pull_request`, `required_status_checks`; `GET /branches` shows both branches `protected=true`. Release builds stay manual; no tag workflow was added. The external FTC mirror branch `dnc-mirror-pulse` in `signalgate-dnc-mirror` was protected with ruleset `29811103` (`deletion` and `non_fast_forward`, no bypass, `protected=true`); normal fast-forward pushes from its sync workflow stay allowed. **Update 2026-12-18:** after the ruleset, three scheduled sync runs in `signalgate-dnc-mirror` completed success attempt 1: `50115176029` job `154522303133` created 2026-12-17 17:33:26 UTC; `50162738241` job `154689786862` created 2026-12-17 21:32:50 UTC; `50212651294` job `154860694469` created 2026-12-18 02:51:31 UTC. The branch advanced `d2dc240` → `3a537cc` → `b4b2207` → `7ec4ef6` (2026-12-18 02:52:16 UTC) and `GET /branches/dnc-mirror-pulse` shows `protected=true`, so the ruleset does not block the sync push. Pulse Consumer CI push run `50072744150` on `d294e24` completed success attempt 1 (jobs `154372282418`, `154376761321`, `154379049555`). Records commit `cb64890` repeated all four PR 26 required checks successfully on 2026-12-18 (`50262274934`, `50262274933`, `50262274949`, `50262274931`, attempt 1; release jobs skipped). Records commit `446f592` repeated all four PR 26 required checks successfully on 2026-12-18 (`50264781599`, `50264781521`, `50264781508`, `50264781544`, attempt 1; release jobs skipped). Records commit `290d414` did not repeat that result: on PR 26 the required check `Pulse Debug — Build, Test, Lint` FAILED attempt 1 (run `50266289116`, job `155037028244`; Maven Central `repo.maven.apache.org` HTTP 429 at Build Pulse Debug APK and Run Lint Check); the other three required checks passed (`50266289129`, `50266289113`, `50266289217`). No rerun was observed. Records commit `7ce138d` repeated all four PR 26 required checks successfully on 2026-12-18 (`50267994620`, `50267994340`, `50267994461`, `50267994773`, attempt 1; release jobs skipped), so all four required checks pass on the current PR 26 head `7ce138d`; the `290d414` result stays FAIL attempt 1 in history. Records commits `dc040a8` and `c096718` repeated all four PR 26 required checks successfully on 2026-12-18 (`50274681070`, `50274681043`, `50274680983`, `50274681177` for `dc040a8`; `50274831845`, `50274832060`, `50274831918`, `50274831962` for `c096718`, attempt 1; release jobs skipped), so all four required checks pass on the current PR 26 head `c096718`. R-4 (ruleset and required checks configured) stays PASS (met 2026-12-17). **R-4 is PASS (met 2026-12-17).**
- **R-5 Merge the screening-failure policy into the contract before SG-5.3 is automated.** SG-5.3 is titled "fail-closed" and the contract's principle line defines that as "fail explicit and audited", while the approved policy (`CONTRACT-CLAUSE-SECURITY-FAILURE.md` §2) is that a failed screening rings the call through. An implementer who reads only the step title could block calls. Merge the policy, the definition, INV-003 (amended) and INV-011 to INV-013 as `AC-` rules, and add known gaps 1 to 3 to Appendix A; leave the flow, scenarios and evidence in the SoT. **Open before SG-5.3, not required for SG-0.1.**
- **R-6 Owner decisions still open:** applicationId rename; logcat viewer in release builds; caller-number debug log (AP-10.12); startup budget split (AP-10.10); failure-visibility wording (AP-10.11); release numbering (AP-10.4); release trigger and branch protection policy (decided 2026-12-17, D-7); retention windows (AC-DAT-010/AC-OBS-004); `PRAGMA integrity_check` policy; whether any item from `docs/archive/lineage-b/` is brought in. The SQLCipher 4.5.5-or-4.6.1 decision (AP-10.3) was resolved on 2026-12-13: 4.6.1 is declared. Options, ups and downs, and recommendations are in "Open owner decisions" below.

### What is still open before SG-0.1

| Item | State on 2026-12-15 | Required to start SG-0.1? |
|---|---|---|
| R-1 proposed AC mapping | Mechanical check passes; proposal recorded; owner directed SG-0.1 to use the proposal on 2026-12-15 | No longer blocks SG-0.1; corrections and any missing-rule amendment stay open |
| R-2 authoritative contract | Decided: 101-rule `Architecture-Contract.md` | No, closed |
| R-3 baseline CI run | PASS evidence recorded for `2a5bc3d`; Compose retry recorded; owner directed SG-0.1 to start on 2026-12-15 | No longer blocks SG-0.1; no separate closure claimed |
| R-4 repository protection | FAIL: no rulesets, no branch protection, no required checks, 34 branches unprotected; stays open until the owner sets branch protection | Open, not blocking SG-0.1 per owner direction 2026-12-15 |
| R-5 screening-failure policy merge | Clause approved, not merged into contract | No for SG-0.1; yes before SG-5.3 is automated |
| R-6 owner decisions | See table below | Only decision needed by automation now: R-4 policy; others before their named steps |

### Gate status after SG-0.1 closure (2026-12-16)

| Gate | Status on 2026-12-16 | Blocking SG-0.2? |
|---|---|---|
| SG-0.1 baseline evidence manifest | **CLOSED:** owner confirmed closure on 2026-12-16; evidence files committed as `c38923f`, records commits `a0b0749` and `352925a`, all pushed, all 7 Actions runs on each succeeded; `352925a` Pulse Consumer CI run `49703133717` attempt 1 failed on Maven Central HTTP 429 (infrastructure), attempt 2 PASS (run URL: https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/49703133717; jobs `153211640716`, `153213703113`, `153215062176`; test-results artifact `16969254511`: 41 XML files, 166 tests, 0 failures, 0 errors, 0 skipped); records commit `83305f6` passed all 7 Actions runs attempt 1 on 2026-12-16 06:42:38 UTC: Governance Tests `49737225306` job `153217119661`; Dependency and CVE Scan `49737225220` job `153217119401`; Secret Scan `49737225232` job `153217119221`; Compose Metrics CI `49737225261` job `153217119402`; Pulse Instrumented Tests `49737225237` job `153217119445`; SQLCipher 4.6.1 — 16 KB Page Runtime `49737225402` job `153217119994`; Pulse Consumer CI `49737225384` jobs `153217119686`, `153219809647`, `153221051048` and test-results artifact `16971281181`: 41 XML files, 166 tests, 0 failures, 0 errors, 0 skipped; records commit `1958605` passed all 7 Actions runs attempt 1 on 2026-12-16 12:00:08 UTC: Secret Scan `49791489540` job `153399975265`; Governance Tests `49791489499` job `153399974556`; Dependency and CVE Scan `49791489900` job `153399975643`; Compose Metrics CI `49791489490` job `153399975247`; Pulse Instrumented Tests `49791489823` job `153399975437`; SQLCipher 4.6.1 — 16 KB Page Runtime `49791490316` job `153399977412`; Pulse Consumer CI `49791489510` jobs `153399975388`, `153403410684`, `153405988784` and test-results artifact `16996288849`: 41 XML files, 166 tests, 0 failures, 0 errors, 0 skipped; records commit `caf51db` passed all 11 Actions runs attempt 1 on 2026-12-17 14:21:47–14:21:52 UTC: four `pull_request` runs on PR 26 — Governance Tests `50074585666`, Secret Scan `50074585408`, Dependency and CVE Scan `50074585563`, Pulse Consumer CI `50074585816` (release jobs skipped); seven push runs — Secret Scan `50074568774`, Governance Tests `50074568689`, Dependency and CVE Scan `50074569152`, Compose Metrics CI `50074581306`, Pulse Instrumented Tests `50074568639`, SQLCipher 4.6.1 — 16 KB Page Runtime `50074568545`, Pulse Consumer CI `50074568658` with test-results artifact `17126187561`: 41 XML files, 166 tests, 0 failures, 0 errors, 0 skipped; records commit `03fe3f4` passed all 11 Actions runs attempt 1 on 2026-12-18 02:42:38–02:42:42 UTC: four `pull_request` runs on PR 26 — Governance Tests `50211512876`, Secret Scan `50211512007`, Dependency and CVE Scan `50211512232`, Pulse Consumer CI `50211512147` (release jobs skipped); seven push runs — Secret Scan `50211503939`, Governance Tests `50211504205`, Dependency and CVE Scan `50211503945`, Compose Metrics CI `50211503954`, Pulse Instrumented Tests `50211505845`, SQLCipher 4.6.1 — 16 KB Page Runtime `50211503961`, Pulse Consumer CI `50211503964` with test-results artifact `17189657447`: 41 XML files, 166 tests, 0 failures, 0 errors, 0 skipped; records commit `cb64890` passed all 11 Actions runs attempt 1 on 2026-12-18 09:02:26–09:02:28 UTC: four `pull_request` runs on PR 26 — Governance Tests `50262274934`, Secret Scan `50262274933`, Dependency and CVE Scan `50262274949`, Pulse Consumer CI `50262274931` (release jobs skipped); seven push runs — Secret Scan `50262269651`, Governance Tests `50262269739`, Dependency and CVE Scan `50262269592`, Compose Metrics CI `50262269706`, Pulse Instrumented Tests `50262269599`, SQLCipher 4.6.1 — 16 KB Page Runtime `50262269655`, Pulse Consumer CI `50262269777` with test-results artifact `17210164594`: 41 XML files, 166 tests, 0 failures, 0 errors, 0 skipped; records commit `446f592` passed all 11 Actions runs attempt 1 on 2026-12-18 09:17:45–09:17:48 UTC: four `pull_request` runs on PR 26 — Governance Tests `50264781599`, Secret Scan `50264781521`, Dependency and CVE Scan `50264781508`, Pulse Consumer CI `50264781544` (release jobs skipped); seven push runs — Secret Scan `50264771817`, Governance Tests `50264771632`, Dependency and CVE Scan `50264771640`, Compose Metrics CI `50264771619`, Pulse Instrumented Tests `50264771633`, SQLCipher 4.6.1 — 16 KB Page Runtime `50264771645`, Pulse Consumer CI `50264771649` with test-results artifact `17211194051`: 41 XML files, 166 tests, 0 failures, 0 errors, 0 skipped; records commit `290d414` on 2026-12-18 09:27:01–09:27:05 UTC: 10 of 11 Actions runs PASS attempt 1; Pulse Consumer CI `pull_request` run `50266289116` on PR 26 FAIL attempt 1 (job `155037028244` Pulse Debug — Build, Test, Lint; Maven Central `repo.maven.apache.org` HTTP 429 Too Many Requests at Build Pulse Debug APK and Run Lint Check; release jobs skipped; no artifacts; no rerun observed). Passed attempt 1: `pull_request` runs Governance Tests `50266289129`, Secret Scan `50266289113`, Dependency and CVE Scan `50266289217`; `push` runs Secret Scan `50266279611`, Governance Tests `50266279639`, Dependency and CVE Scan `50266279566`, Compose Metrics CI `50266279667`, Pulse Instrumented Tests `50266279657`, SQLCipher 4.6.1 — 16 KB Page Runtime `50266279558`, Pulse Consumer CI `50266279589` with test-results artifact `17212702708`: 41 XML files, 166 tests, 0 failures, 0 errors, 0 skipped | No |
| R-1 proposed AC mapping | **OPEN:** mapping in use; owner review, spot corrections or a missing-rule contract amendment stay open | No; SG-0.2 uses the proposed citations unless the owner corrects them |
| R-2 authoritative contract | **CLOSED:** the 101-rule `Architecture-Contract.md` is authoritative | No |
| R-3 baseline CI run | **PASS evidence recorded** for `2a5bc3d`; no separate closure claimed | No |
| R-4 repository protection | **PASS (met 2026-12-17):** rulesets `29691805` (`consumer-v1`) and `29691806` (test branch) are active; `consumer-v1` has `deletion`, `non_fast_forward`, `pull_request` (approvals 0) and `required_status_checks` (`Governance scripts and workflow trigger rules`, `Gitleaks`, `OWASP Dependency-Check`, `Pulse Debug — Build, Test, Lint`) with admin-role bypass `always`; test branch keeps `deletion` and `non_fast_forward`. Read-only PR checks run on `consumer-v1` through `d294e24`; all four passed on PR 26 (`50072760106`, `50072760096`, `50072760262`, `50072760153`; release jobs skipped); records commit `caf51db` repeated all four PR 26 checks successfully on 2026-12-17 (`50074585666`, `50074585408`, `50074585563`, `50074585816`, attempt 1; release jobs skipped). Release builds stay manual. `dnc-mirror-pulse` in `signalgate-dnc-mirror` has ruleset `29811103` (`deletion`, `non_fast_forward`); after the ruleset three scheduled sync runs passed attempt 1 (`50115176029`, `50162738241`, `50212651294`), head `7ec4ef6` at 2026-12-18 02:52:16 UTC, `protected=true`. Push run `50072744150` on `d294e24` completed success attempt 1. Records commit `03fe3f4` repeated all four PR 26 required checks successfully on 2026-12-18 (`50211512876`, `50211512007`, `50211512232`, `50211512147`, attempt 1; release jobs skipped); records commit `cb64890` repeated all four PR 26 required checks successfully on 2026-12-18 (`50262274934`, `50262274933`, `50262274949`, `50262274931`, attempt 1; release jobs skipped); records commit `446f592` repeated all four PR 26 required checks successfully on 2026-12-18 (`50264781599`, `50264781521`, `50264781508`, `50264781544`, attempt 1; release jobs skipped); records commit `290d414` on 2026-12-18: three PR 26 required checks passed (`50266289129`, `50266289113`, `50266289217`) and the required check `Pulse Debug — Build, Test, Lint` FAILED attempt 1 (run `50266289116`, Maven Central HTTP 429; release jobs skipped; no rerun observed); records commit `7ce138d` repeated all four PR 26 required checks successfully on 2026-12-18 (`50267994620`, `50267994340`, `50267994461`, `50267994773`, attempt 1; release jobs skipped), so the required check `Pulse Debug — Build, Test, Lint` passes on the current PR 26 head `7ce138d` and the `290d414` result stays FAIL attempt 1 in history; records commits `dc040a8` and `c096718` repeated all four PR 26 required checks successfully on 2026-12-18 (`50274681070`, `50274681043`, `50274680983`, `50274681177` for `dc040a8`; `50274831845`, `50274832060`, `50274831918`, `50274831962` for `c096718`, attempt 1; release jobs skipped), so all four required checks pass on the current PR 26 head `c096718`. | No |
| R-5 screening-failure policy merge | **OPEN:** clause approved, not merged into the contract; must close before SG-5.3 automation | No |
| R-6 owner decisions | **OPEN:** D-7 decided 2026-12-17; D-1 to D-6 and D-8 to D-13 await owner choice; they apply before their named steps (see table below) | No |

## Open owner decisions (options, ups and downs, recommendation)

Each decision is open until the owner records the choice. No option below changes code by itself.

| # | Decision | Option and ups/downs | Recommendation and why |
|---|---|---|---|
| D-1 | Application ID: keep `com.signalgate.multipoint.pulse` or rename (R-6) | **Keep:** ups: installed users can upgrade in place; Play listing identity stays stable; no backup/data migration; drift rule already enforces it. Downs: namespace `com.signalgate.pulse` and applicationId differ, which is confusing. **Rename:** ups: consistent brand and package naming; cleaner support logs. Downs: new app identity, existing installs cannot upgrade in place, Play listing/URLs change, backups may not restore, drift script and manifest evidence must change. | **Keep for v1 and the first Play release.** The rename is a breaking product migration, not a build fix. Revisit after release only with an explicit migration/export plan. |
| D-2 | Logcat viewer in release builds (SG-7.2) | **Debug-only / unreachable in release:** ups: satisfies AC-UI-006 and AC-OBS-002; prevents log disclosure and clipboard exposure in release. Downs: users cannot self-serve logs; support needs a separate redacted export route. **Keep in release:** ups: easier user support. Downs: violates AC-UI-006/AC-OBS-002 as written, exposes logs/clipboard, needs a contract amendment and redaction proof. | **Make it debug-only and unreachable in release.** The contract requires it, and the viewer shows app/system log content and copies it to the clipboard. Add a redacted support export only if the owner wants support diagnostics. |
| D-3 | Caller-number log line in `CallScreeningEngine.kt:76` (AP-10.12) | **Redact:** ups: satisfies AC-PRN-005; no exception to maintain; low risk if release tree changes. Downs: harder local debugging of number normalization. **Debug-gated exception:** ups: keeps local debugging detail. Downs: needs `BuildConfig.DEBUG` gate, drift rule, scope/owner/expiry, and any future tree change can leak the number. | **Redact the number** (for example log only whether normalization changed or a non-reversible length/prefix marker). Local debugging can use a temporary local patch; a permanent exception carries more risk than value. |
| D-4 | Startup and screening budget split (AP-10.10, extends SG-3.3/SG-5.3) | **Keep 2,000 ms init + 3,500 ms decision:** ups: no code change. Downs: 5,500 ms on paper exceeds the 5,000 ms Telecom window before overhead/margin; dependency resolution is outside the clock. **Cut init to about 1,000 ms and keep 3,500 ms decision:** ups: fits 5,000 ms with margin; keeps decision quality. Downs: more partial-init states must fail safely; needs device measurements. **Cut decision timeout:** ups: more total headroom. Downs: more real calls become SECURITY_FAILURE; worse user outcome. **Move dependency resolution inside the timed region/lazy init:** ups: makes the real path bounded. Downs: code change and timing tests. | **Measure first on a physical device (three runs), then target setup ≤ 1,000 ms + decision ≤ 3,500 ms + overhead/margin ≤ 500 ms and resolve dependencies inside the timed region.** Do not cut decision time before measurement; prefer cutting setup time and making partial init safe. |
| D-5 | User-visible SECURITY_FAILURE wording and failure count (AP-10.11) | **Neutral message in Recent Calls, no counter:** ups: tells the user the call was not screened without implying the caller is bad; matches the clause definition; simple UI/test. Downs: less aggregate visibility; needs strings/tests. **Neutral message plus 7-day count in Settings:** ups: shows reliability trend. Downs: users may read the count as attack evidence; extra privacy/UI surface and clause warning. **Keep hidden:** ups: no UI work. Downs: user cannot tell a screening failure from an ordinary decision; weaker transparency. | **Show a neutral message such as "Could not screen this call" in Recent Calls and do not show a 7-day count at first.** It matches the approved clause; a count can be added later only with wording that says it is a screener failure, not an attack signal. |
| D-6 | Release numbering (AP-10.4) | **Keep hard-coded `1`/`1.0.0`:** ups: no automation. Downs: every release reuses the same versionCode, so Play rejects updates; no tag-to-build traceability. **CI run counter for versionCode + Git tag for versionName:** ups: monotonic and traceable; reruns can be handled by a repository variable; matches Play requirements. Downs: needs release workflow and a mismatch check. **Derive both from tag:** ups: single source from Git. Downs: versionCode must be mapped monotonically by hand or formula; tag mistakes break builds. | **Use Git tag for versionName and a CI-maintained monotonic counter for versionCode, and fail the build when they disagree.** This is the least manual scheme that still gives Play a strictly increasing integer and a traceable tag. |
| D-7 | Release trigger and branch protection policy (R-4, AP-10.2, SG-1.2) | **Keep workflows test-bed only; protect `consumer-v1` with PR/review only:** ups: no CI runs on live branch; no required check can be missing. Downs: no automated security/test evidence on the live branch; release builds stay manual; protection cannot require checks. **Allow read-only verification workflows on pull requests to `consumer-v1` and require them:** ups: real merge gate with evidence; direct pushes blocked by protection; matches AC-BLD-009/AC-QG-003/AC-BLD-010 intent. Downs: CI cost on live branch; must change `check-workflow-branches.sh` and review fork/PR secret exposure. **Separate tag/manual release workflow on `consumer-v1`:** ups: release builds explicit and auditable. Downs: another workflow to maintain; PR checks still separate. | **Allow read-only PR verification workflows on `consumer-v1`, require the checks that actually report (debug/JVM/lint, governance, secret/dependency scan, and instrumented tests where affordable), and keep release builds on a separate tag/manual workflow.** Today nothing is protected and direct pushes are allowed; adding required checks without triggers would block all merges, while checks without protection are advisory only. **Status 2026-12-16:** rulesets `29691805` and `29691806` now block deletion and force-push on `consumer-v1` and the test branch only; direct fast-forward pushes are still allowed; no required checks or reviews are set; the trigger choice below is still open. **Owner decision 2026-12-17:** B — read-only checks on PRs into `consumer-v1`; core checks required; PR required with approvals 0 and admin-role bypass; release manual. Applied in commit `d294e24` and ruleset `29691805`; see R-4 update above. |
| D-8 | Bring in items from `docs/archive/lineage-b/` (R-6) | **Bring none in now:** ups: avoids unverified cross-lineage imports; source files such as `android/version.properties` and `PRE-PLAY-CHECKLIST.md` do not exist here; installer would overwrite the contract. Downs: may miss useful ideas such as EX-06 or the pre-play checklist. **Bring selected items:** ups: reuse reviewed work. Downs: must re-verify each item against this branch and record missing owner decisions D3-LEDGER, D12, D17, D18; higher merge risk. | **Bring none in by default; allow only individually reviewed items after SG-0.1.** The other lineage has different files and decisions, so importing without verification would create false evidence. Revisit after the baseline is frozen. |
| D-9 | R-1 proposed AC citation mapping | **Approve the proposal as written:** ups: removes dangling citations and enables the mechanical `--plan` gate now. Downs: some mappings are approximations where the old contract had extra concepts. **Revise specific steps:** ups: corrects misses; owner can change table rows. Downs: takes owner time. **Supply the original definition document:** ups: exact mapping. Downs: no such document was found in the repository; waiting keeps R-1 open. | **Approve the proposal with spot corrections, and record any missing rule as a contract amendment.** The old identifiers cannot be recovered from the repository; the derived rule IDs are traceable to rule text and the check now prevents new dangling citations. |
| D-10 | R-5 merge the approved screening-failure clause into the contract | **Merge before SG-5.3:** ups: removes the contradiction between "fail-closed" and "ring through"; creates explicit AC/invariant rules and gaps. Downs: changes contract rule count/Totals/traceability and needs a reviewed contract change. **Keep the clause separate and reference it in SG-5.3:** ups: smaller change now. Downs: implementers can still read only the step title and block calls. | **Merge before SG-5.3 automation.** The clause is already owner-approved; merging it prevents a safety-relevant misinterpretation. It does not block SG-0.1, but must close before SG-5.3 starts. |
| D-11 | Retention windows for call log and sync history (AC-DAT-010/AC-OBS-004) | **Enforce explicit finite windows:** ups: satisfies contract MUST rules and limits phone-number retention; DAO retention methods already exist. Downs: older history is deleted; needs chosen values and a scheduler/startup call plus tests. **Keep all history indefinitely:** ups: no work; full history retained. Downs: contract non-compliance, privacy risk, unbounded storage. | **Set explicit windows (for example 14 days/250 call-log entries and 30 days sync history, owner to confirm) and wire the existing DAO retention operations.** The 14-day/250-entry rule is not present in production code today, so the owner must set the policy values rather than assume an existing requirement. |
| D-12 | `PRAGMA integrity_check` on the open path (assessment §11 rec 3) | **Run on every open:** ups: detects corruption early. Downs: adds SQLite I/O to startup and may pressure the 2 s/3.5 s budgets; needs device measurement. **Run only on reset/recovery or after an open failure:** ups: low startup cost; catches damaged files at the point of recovery. Downs: silent corruption between recovery events can go longer unnoticed. **Do not run; record decision:** ups: zero cost. Downs: corruption handling relies on SQLCipher exceptions; decision still needs evidence. | **Measure cost first; default to running it on the reset/recovery path, not every open.** This limits startup risk while adding a check where a damaged database would otherwise cause repeated crashes. |
| D-13 | Remove the blanket SQLCipher ProGuard keep (AP-10.21) | **Keep the blanket keep rules:** ups: second layer of protection for JNI names; no release risk change. Downs: R8 cannot shrink or obfuscate `net.zetetic.database.**`; redundancy with the 4.6.1 AAR rules. **Remove after release R8 runtime smoke passes:** ups: smaller, more obfuscated release; relies on reviewed AAR rules and explicit JNI identity checks. Downs: a missed keep rule can abort ART at JNI load; needs AP-10.16 evidence and a rollback plan. | **Keep until AP-10.16 release R8 cold-start verification passes on an emulator, then remove in a separate change with the mapping/16 KB checks.** Do not trade a fatal JNI failure for size savings without runtime evidence. |

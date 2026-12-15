# SignalGate Pulse — Project Ledger
This is the single authoritative log of project state. Every AI session (any model, any tool) reads this file first and appends to it last. This replaces ad hoc tracking across chat history, memory, and ad hoc notes. The current branch-level governance is now anchored to the uploaded audit snapshot `SignalGatePulseAudit_20261025_SOURCE_OF_TRUTH (1).md`.

Current State
Authoritative branch: `consumer-v1`.
Authoritative source-of-truth document: `SignalGatePulseAudit_20261025_SOURCE_OF_TRUTH (1).md`.
Current architecture contract: `Architecture-Contract.md` (final target architecture, adopted by branch governance).

Governance note
The project contract is the binding architecture for all future work. If implementation reality and documentation disagree, the live source must be inspected directly and the discrepancy must be corrected in the contract and the ledger, not silently ignored.

Open Items
[ ] Delete 3 orphaned legacy XML layouts + 26 unused view IDs (call_shield_overlay_enhanced.xml, dialog_add_blocked_number.xml, overlay_call_blocked.xml) — carried over, not yet independently revalidated.
[x] Phase 0 mandatory execution evidence and generated Room schema version 3 — resolved and closed in the Phase 0 ledger entry; retained here only as historical reconciliation.
[x] StartupTimingTest is part of the mandatory instrumented CI gate and must run in the same `connectedPulseDebugAndroidTest` gate as the other startup/security regression tests. This was verified as part of the active instrumented workflow and is now closed for Phase 0.8.
[ ] NEW: Migrate remaining BlocklistRepository callers (BlockedNumbersViewModel, ContactsViewModel, PendingCardViewModel) directly onto SecurityRuleRepository, per that class's own deprecation note.
[ ] Set up pre-push / CI-side YAML and whitespace validation filters — carried over from prior session, still not done.
[ ] Live call-test READ_PHONE_STATE necessity: confirm on a real device whether anything still needs this permission before removing PhoneStateReceiver, its manifest entries, or correcting the stale analytics/permission logic.
[x] Re-verify and merge the gray-zone notification/haptic implementation — completed and CI-verified in Phase 2.1–2.2; retained here as historical reconciliation.
[x] Resolve PermissionSettingsScreen reachability — resolved by wiring it into `NavGraph.kt` and making it reachable from the dashboard permission-health path.
[x] Resolve the stale `TelemetryViewModel` orphan — resolved by deliberate removal; no live class or Koin binding remains. Historical comments in `RecentCallsViewModel` refer to the former duplication but do not represent active code.
[ ] Fix app/build.gradle doc-comment exportSchema = false claim to match actual exportSchema = true (Contract §9.3)
[ ] Fix ShieldStatusGlow.kt to use .toArgb() instead of .hashCode() (Contract §9.4)
[ ] Extend check-architecture-drift.sh Rule 6 to scan ui/theme/ (Contract §9.6)
[ ] Add a dependency/CVE scan as a hard CI gate (Contract §10.3) — not currently enforced anywhere.
[ ] Build/re-verify test coverage per Contract §10.2 (five-tier matrix, fresh-install migration path, Keystore-invalidation instrumented test)
[ ] Contract audit 10.14 — clarify the Contacts source enablement contract: onboarding offers an optional READ_CONTACTS permission and a skip-import action, but skipping only advances and does not persist contact-source configuration.
[ ] Contract audit 10.15 — confirm whether a 14-day/250-entry retention requirement exists; no such policy was found in current production code or tests.

Removed this session (resolved or found stale)
Confirm which branch is the actual current source of truth on GitHub — resolved, see Current State.
Re-add Apache POI dependency with log4j exclusion — this was never actually needed. Verified this session: DataSyncEngine.kt's XLSX path uses native ZipInputStream + SAX parsing with no Apache POI dependency in the live branch.
Review and approve/reject Architecture-Contract-Amendments.md, then fold approved changes — already done. The Contract document's own closing note said Amendments 0–5 were "applied and approved".
Decide on Security/Ops review of Apache POI removal vs. keeping it — moot, folded into the POI correction above; there is no POI dependency to review.
PermissionSettingsScreen unreachable — resolved by direct source inspection and live routing: `NavGraph.kt` defines `Screen.PermissionSettings.route` and `ConsumerDashboardScreen` navigates there.
TelemetryViewModel orphaned — resolved by deliberate removal; no class or binding exists in the live branch. Remaining references are stale comments only.
StartupTimingTest not in mandatory CI — resolved: `.github/workflows/pulse-instrumented-tests.yml` runs `./gradlew :app:connectedPulseDebugAndroidTest`, which includes `android/app/src/androidTest/kotlin/com/signalgate/pulse/StartupTimingTest.kt` in the mandatory instrumented gate.

Session Log
(Newest entry on top).

2026-12-15 — Task C Stage 2: 16 KB runtime workflow and R8 mapping artifact verification
Who: Freebuff coding agent (Buffy); recorded at the owner's request
What: Implemented the owner-approved Task C items. (1) The candidate-only 16 KB page runtime evidence workflow (`.github/workflows/sqlcipher-461-16kb-runtime.yml`, local commit `46d138e`) runs the existing instrumented suite and the debug APK smoke on `ubuntu-24.04` with `system-images;android-35;google_apis_ps16k;x86_64`, hard-asserts `PAGE_SIZE=16384` and `SDK_LEVEL=35` in `scripts/check-sqlcipher-16kb-runtime.sh` (local commit `dd8e2eb`), captures the resolved `pulseDebugRuntimeClasspath` dependency graph, and uploads androidTest results plus environment evidence. It is a separate evidence workflow, not a required check, and has no fail-open constructs. (2) Added the `verify-release-r8-mapping` job to `pulse-ci.yml`: it downloads the uploaded `pulse-release-r8-mapping` artifact with pinned `actions/download-artifact@d3f86a106a0bac45b974a628896c90dbdf5c8093` (v4.3.0) and fails unless the archive has a non-empty `mapping.txt`, keeps the three SQLCipher identity lines, and contains no APK, app bundle or signing file. (3) Added `Build-Plan.md` items AP-10.15 (production certificate SHA-256 check, approved as a separate change), AP-10.16 (R8 release cold-start check, deferred unless release-blocking) and AP-10.17 (process-termination persistence test, deferred to a separate test-code task). Earlier local commits on this branch remain: `cca1cff` (Task B assessment) and `9a134c2` (ProGuard comment only).
Files touched: .github/workflows/sqlcipher-461-16kb-runtime.yml (local commit 46d138e); scripts/check-sqlcipher-16kb-runtime.sh (local commit dd8e2eb); .github/workflows/pulse-ci.yml; Build-Plan.md; PROJECT_LEDGER.md
Scope: Workflow files, one test-bed smoke script, Build-Plan decisions and this ledger entry. No application code, dependency declaration, test, build file or ProGuard rule was changed in Stage 2. Nothing was pushed.
Validation status: (a) Static inspection: actionlint 1.7.12 on all workflows rc=0; YAML parse of all workflow files PASS; `check-workflow-branches.sh` OK; `check-contract.sh` OK (101 rules); `git diff --check` clean; `bash -n` on the smoke and signing scripts rc=0. (b) Local simulation: `scripts/tests/test_signing_prep.sh` under `env -i` with Temurin JRE 17 `keytool` passed 20/20 negative and positive cases. The new mapping-verification shell logic was simulated on the existing artifact `16751657198` from run `49288280926`: valid artifact passed, a missing kept identity line failed, and a valid mapping plus an added `.apk` failed. No Android SDK, emulator or Gradle exists in this sandbox, so no local Android build or test ran. (c) GitHub Actions execution: no run exists for these commits because the branch was not pushed. Run `49288280926` on `2f7d15d` is prior Task A evidence and is not Task C evidence.
Status: CI pending — nothing pushed. The 16 KB runtime gap, mapping-artifact retrieval check and resolved dependency-graph question stay open until the owner pushes and the new runs complete. The certificate SHA-256 check, R8 release cold-start check and process-termination persistence test remain unimplemented as recorded in AP-10.15, AP-10.16 and AP-10.17.
Signature: Freebuff coding agent (Buffy) — 2026-12-15

2026-12-14 — Task C preparation follow-up: 16 KB runtime smoke script
Who: Freebuff coding agent (Buffy); recorded at the owner's request
What: Added `scripts/check-sqlcipher-16kb-runtime.sh` and made the 16 KB workflow call it. The emulator action splits `script:` into one line per `sh -c` call, so the page-size check, instrumented run, debug APK launch/force-stop/relaunch smoke and artifact files live in one bash script with `set -euo pipefail`.
Files touched: scripts/check-sqlcipher-16kb-runtime.sh (new); .github/workflows/sqlcipher-461-16kb-runtime.yml; PROJECT_LEDGER.md
Scope: Test-bed script and workflow only. No app code, dependency declaration or test changed. No push was made.
Validation status: Local governance gates are run on this commit; no CI run exists because the branch was not pushed.
Status: Prepared only. The 16 KB runtime gap stays open until the workflow runs on GitHub Actions.
Signature: Freebuff coding agent (Buffy) — 2026-12-14

2026-12-14 — Task C preparation: stale ProGuard comment fixed; 16 KB runtime workflow added (CI not run)
Who: Freebuff coding agent (Buffy); recorded at the owner's request
What: Fixed the stale SQLCipher comment in `android/app/proguard-rules.pro` (commit `9a134c2`, comment-only; the keep rules are unchanged). Added `.github/workflows/sqlcipher-461-16kb-runtime.yml`, which runs the existing instrumented suite on an Android 15 API 35 x86_64 16 KB page-size emulator (`system-images;android-35;google_apis_ps16k;x86_64`), checks the emulator page size is 16384, runs an install/launch/force-stop/relaunch smoke on the debug APK, and captures the resolved runtime dependency graph. It uses the declared `net.zetetic:sqlcipher-android:4.6.1` dependency without a Gradle override and has no fail-open constructs.
Files touched: android/app/proguard-rules.pro (comment only); .github/workflows/sqlcipher-461-16kb-runtime.yml (new); PROJECT_LEDGER.md
Scope: Comment text and one new test-bed workflow. No production Kotlin, dependency declaration, test, build file or ProGuard rule changed. No push was made.
Validation status: Local governance gates are run on this commit; no Android SDK or emulator exists in the sandbox, and no CI run exists for this commit because the branch was not pushed.
Status: Prepared only. The 16 KB runtime gap is not closed yet: it needs a GitHub Actions run of the new workflow (run ID and artifact ID to be recorded when it runs).
Still not checked: direct 1→4 upgrade, process-death persistence, `PRAGMA integrity_check`, resolved `androidx.sqlite` version (the workflow captures the dependency graph but it has not run), Keystore provenance, and runtime on a 16 KB page device/emulator.
Signature: Freebuff coding agent (Buffy) — 2026-12-14

2026-12-14 — SQLCipher 4.6.1 compatibility assessment (documentation only)
Who: Freebuff coding agent (Buffy); recorded at the owner's request
What: Added `docs/SQLCIPHER-461-COMPATIBILITY-ASSESSMENT.md`, pinned to `2f7d15d`. It assesses whether the declared `net.zetetic:sqlcipher-android:4.6.1` is safe to keep: the dependency surface (Room 2.6.1 and `androidx.sqlite` 2.4.0 against the library POM's 2.2.0), 16 KB alignment of the published AAR and of the debug and release APKs, the load/open/migration code paths, the migrations and the Keystore reset path, the R8 keep rules and the signer check, and the JVM, instrumented, lint and mapping evidence. Recommendation: CONDITIONAL, with five runtime conditions before any merge to `consumer-v1`. Three contradictions with the premise are recorded: the JVM count is 166, not 167, in artifact 16751956235 and in the gates; `android/app/proguard-rules.pro:30` still says the AAR ships no `proguard.txt`, which is false for 4.6.1; and the signed release APK is not a CI artifact by design, so release-APK evidence is the job log plus the mapping.
Files touched: docs/SQLCIPHER-461-COMPATIBILITY-ASSESSMENT.md (new); PROJECT_LEDGER.md
Scope: Documentation only. No code, dependency declaration, test, build file, workflow or ProGuard rule changed. This entry generates no new technical verification; every claim cites an existing evidence class: (a) static inspection, (b) local sandbox simulation (`readelf` and `scripts/check-16kb-alignment.sh` on the Maven artifacts), (c) GitHub Actions runs 49288280926 (`2f7d15d`), 49176532170 and 49176534380 (`48224f8`), with artifacts 16751956235, 16702961387, 16751841325, 16751657198 and 16702183123.
Validation status: `check-contract.sh` OK (101 rules); `check-workflow-branches.sh` OK; `check-ledger-updated.sh 2f7d15d`, `check-test-integrity.sh` and `git diff --check` run on this committed tree; all seven suites in `scripts/tests/run-all.sh` passed (a Temurin JRE 17 was put on PATH in the sandbox because `test_signing_prep.sh` needs `keytool`). No Gradle, lint, emulator or device run was possible here (no Android SDK), so class (c) runs are the only build evidence.
Status: Assessment delivered, advisory only. It is not a merge or release approval, and the five runtime conditions in section 11 stay open.
Still not checked: a direct 1→4 upgrade of a real database, process-death persistence, `PRAGMA integrity_check`, the resolved `androidx.sqlite` version from a dependency report, and any run on a 16 KB page device.
Signature: Freebuff coding agent (Buffy) — 2026-12-14

2026-12-13 — Release build runs on the test bed with R8 and the 16 KB check (commit 3cd3c70)
Who: Freebuff coding agent (Buffy); recorded at the owner's request
What: `pulse-ci.yml` `build-release` no longer waits for a push to `consumer-v1`. Its condition is now `github.event_name == 'push'`, which on this workflow means the test bed. The signing step now decodes the four repository secrets when all are present, and otherwise generates a throwaway PKCS12 keystore and prints a warning that such an APK must not be distributed. `assemblePulseRelease` therefore runs instead of being blocked by the old fail-fast check. A new step verifies the result: `mapping.txt` exists (R8 ran), R8 kept `SQLiteDatabase`, `SQLiteCustomFunction` and `SupportOpenHelperFactory` unrenamed (identity lines in the mapping), the APK carries `lib/arm64-v8a/libsqlcipher.so`, `apksigner` reports a signer that is not the debug key, and `scripts/check-16kb-alignment.sh` passes on the release APK. The artifact upload now holds only the R8 mapping, because the repository secrets are real and a production-signed APK should not be a downloadable CI artifact.
Files touched: .github/workflows/pulse-ci.yml (3cd3c70; 7f38f6a was the first attempt); PROJECT_LEDGER.md; Source-Of-Truth.md (record row only)
Scope: The release job in one workflow file. No Gradle, Kotlin, dependency or signing-config change.
Validation status: CI run 49184375772 on 3cd3c70 passed both jobs. The log shows `Task :app:minifyPulseReleaseWithR8`, `R8 mapping report: android/app/build/outputs/mapping/pulseRelease/mapping.txt`, a signer DN from the repository keystore (not `CN=Android Debug`), both 64-bit `libsqlcipher.so` at 0x4000, and `zipalign` "Verification successful". The first attempt (7f38f6a) failed the test-integrity gate because the signer check used `|| true`; that pattern was removed.
Status: Closed for building a release APK with R8 and for checking its signing, keep rules and 16 KB alignment in CI on this branch.
Still not checked: the app has not been run from the release APK on a device or emulator, so R8 runtime behavior (WorkManager workers, Room, SQLCipher JNI) is verified only by keep rules and a successful build. Play upload, `consumer-v1` release flow, and version bumps are outside this job. The workflow no longer has any `consumer-v1` trigger, so a real release branch would need its own trigger.
Signature: Freebuff coding agent (Buffy) — 2026-12-13

2026-12-13 — Pulse Consumer CI fails on a 16 KB regression (commit 6c93768)
Who: Freebuff coding agent (Buffy); recorded at the owner's request
What: The new gate ran on the pushed commit. Pulse Consumer CI run 49180136534 passed, and its log shows `arm64-v8a` and `x86_64` `libsqlcipher.so` and `libandroidx.graphics.path.so` at MIN_ALIGN 0x4000, `RESULT: all inspected 64-bit libraries are 16 KB compatible`, and `zipalign -c -P 16` printing "Verification successful". Negative test in the sandbox: the same script run against an APK-shaped zip assembled from the published `sqlcipher-android` 4.5.5 AAR reported 0x1000 for both 64-bit ABIs and exited 1. A return to 4.5.5 therefore fails the job rather than passing it silently.
Files touched: PROJECT_LEDGER.md; Source-Of-Truth.md (new row; the commit cell of the previous row was corrected from "pending (this commit)" to 6c93768)
Scope: Record only. No file other than the two record documents changed.
Validation status: CI run conclusion and step log read through the GitHub Actions API; the negative case was run locally with the same script and the published 4.5.5 AAR.
Status: Closed for the debug APK. The release APK, R8, other flavors and any real 16 KB-page device remain unchecked, as recorded in the previous entry.
Signature: Freebuff coding agent (Buffy) — 2026-12-13

2026-12-13 — Gate the packaged APK on 16 KB page support in Pulse Consumer CI
Who: Freebuff coding agent (Buffy); recorded at the owner's request
What: Added one step to `.github/workflows/pulse-ci.yml`, in the `build-and-test` job, directly after `Build Pulse Debug APK`: it finds `app-pulse-debug.apk`, puts the newest `$ANDROID_HOME/build-tools/*` on PATH so `zipalign` is available, and runs `scripts/check-16kb-alignment.sh "$APK"`. A regression to `sqlcipher-android` 4.5.5 (0x1000 LOAD alignment), an APK with no 64-bit sqlcipher library, and a missing `zipalign` each fail the job. The 16 KB check is therefore no longer confined to the candidate workflows. No other job, branch filter or step is changed; the release job's condition is untouched.
Files touched: .github/workflows/pulse-ci.yml; PROJECT_LEDGER.md; Source-Of-Truth.md (record row only)
Scope: One workflow step. No Gradle, Kotlin, script or dependency change.
Validation status: Not executed at the time of writing. `check-contract.sh` and `check-architecture-drift.sh` run in the sandbox; the first real execution is the CI run on this commit, and its result is recorded in the next entry. There is no Android SDK or built APK in this environment, so the step's shell commands were not run locally.
Status: Declared. The gate covers the debug APK only.
Still not checked: the release APK and R8 (the `build-release` job cannot run on this branch), any flavor other than `pulse` debug, runtime behavior on a device that boots with 16 KB pages, and `.so` packaging or compression options.
Signature: Freebuff coding agent (Buffy) — 2026-12-13

2026-12-13 — CI green on sqlcipher-android 4.6.1 (commit 48224f8)
Who: Freebuff coding agent (Buffy); recorded at the owner's request
What: Every workflow on commit 48224f8 passed. Pulse Consumer CI: debug build, unit tests, lint, and the architecture-drift, ledger and test-integrity gates. SQLCipher 4.6.1 Candidate Validation: the resolved dependency printed `sqlcipher-android:4.6.1`, the debug APK was assembled, arm64-v8a and x86_64 `libsqlcipher.so` reported MIN_ALIGN 0x4000 (32-bit ABIs 0x4000, not required), and `zipalign -c -P 16` printed "Verification succesful". SQLCipher 4.6.1 Instrumented Runtime: 48 tests started and finished on emulator-5554. Pulse Instrumented Tests, Governance Tests, Secret Scan, Dependency and CVE Scan, and Compose Metrics CI also passed. The release job in Pulse Consumer CI was skipped, as it always is on this branch. Run links: https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/49176507329 (Pulse Consumer CI), /49176532170 (candidate validation), /49176534380 (candidate instrumented), /49176507380 (Pulse instrumented).
Files touched: PROJECT_LEDGER.md; Source-Of-Truth.md (new row; the commit cell of the previous row was corrected from "not yet committed (base 43a2b58)" to 48224f8)
Scope: Evidence only. No code, scripting or configuration change.
Validation status: Read from the GitHub Actions API on 2026-12-13. Job and step conclusions were read, plus the quoted log lines. I did not open the stored artifacts (APK, lint report, test XML files).
Status: Closed for the declared version and for 16 KB alignment of the debug APK. Still open: `pulse-ci.yml` does not run the 16 KB check on push, and its release job cannot run on this branch, so R8 and a release APK are untested with 4.6.1.
Signature: Freebuff coding agent (Buffy) — 2026-12-13

2026-12-13 — Adopt sqlcipher-android 4.6.1 as the declared dependency (16 KB page support)
Who: Freebuff coding agent (drafted); the owner records it by committing and pushing this entry
What: Moved the declared dependency from `net.zetetic:sqlcipher-android:4.5.5` to `4.6.1`. Reason: the app targets SDK 35, and the 4.5.5 native libraries are 0x1000-aligned per ABI, which fails the Google Play 16 KB page requirement; 4.6.1 is 0x4000 for both 64-bit ABIs. AAR inspection of 4.6.1: minSdkVersion 21, package `net.zetetic.database`. Also updated the two Room pin comments that named 4.5.5, and changed `scripts/check-16kb-alignment.sh` to default to 4.6.1 (header and usage lines, plus the default argument). The two `sqlcipher-461-*` workflows keep their init-script override; it now pins the same version as the declaration and is redundant, not wrong. This closes the open owner decision "keep 4.5.5 or adopt 4.6.1" recorded in `Build-Plan.md` R-6.
Files touched: android/app/build.gradle; scripts/check-16kb-alignment.sh; PROJECT_LEDGER.md; Source-Of-Truth.md (record row only)
Scope: Declared dependency version and the alignment script's default and comments. No Kotlin source, no schema, no Room version change.
Validation status: In the sandbox only. `scripts/check-16kb-alignment.sh 4.5.5` printed FAIL (arm64-v8a and x86_64 MIN_ALIGN 0x1000); `scripts/check-16kb-alignment.sh` with the new default printed PASS (both 64-bit ABIs 0x4000) against the published Maven Central AAR. NOT run: any Gradle build, unit test, APK assembly, lint or instrumented test; there is no Android SDK or emulator in this environment.
Status: Declared. Not closed until CI is green on the pushed commit (Pulse Consumer CI unit tests and lint, plus the SQLCipher 4.6.1 candidate and instrumented workflows).
Follow-up needed: (1) `pulse-ci.yml` still does not run the 16 KB check on the APK it builds, so nothing fails if the library regresses; (2) the release job in `pulse-ci.yml` cannot run (it requires a push to `consumer-v1`), so no release APK has been assembled with 4.6.1 or R8 applied to it; (3) `Build-Plan.md:688-690` and `Source-Of-Truth.md:587` still describe 4.5.5 as the declared version; they are snapshots and were left unchanged.
Signature: Freebuff coding agent (Buffy) — 2026-12-13

2026-12-13 — 16 KB page-size check of sqlcipher-android 4.5.5 and 4.6.1
Who: Owner (Termux)
What: Ran scripts/check-16kb-alignment.sh on the published AARs. 4.5.5: arm64-v8a and x86_64 libsqlcipher.so MIN_ALIGN 0x1000, FAIL (needs 0x4000). 4.6.1: both 64-bit libraries 0x4000, PASS. 32-bit ABIs not required.
Files touched: PROJECT_LEDGER.md, Source-Of-Truth.md (record only)
Scope: Evidence only. No code, build or workflow change, and no decision taken.
Validation status: Run in Termux against the published Maven AARs. AAR inspection only; no APK built or inspected.
Status: Evidence recorded. The decision to move build.gradle to 4.6.1 is open and not closed.
Signature: Owner (Termux) — 2026-12-13

2026-12-13 — Governance consolidation on the test bed: contract, source of truth and build plan adopted, root documents archived, workflows retargeted, recording tools added
Who: Claude (drafted); the owner records it by committing and pushing this entry
What: Replaced the root Architecture-Contract.md and Source-Of-Truth.md with the AC-numbered contract and the afaa165 source of truth, both labelled as snapshots; the source of truth had three verification corrections applied (K-060 and K-102 package cells, the K-039 row, and OBSERVED-IN-AUDIT status for S1-001, S1-005 and S1-015). Added Build-Plan.md with Phase 10 (programme items adopted only after each was checked against this branch source) and a pre-build readiness list. Moved superseded root documents and the other governance lineage into docs/archive/ (sha256-indexed; lineage-b is reference only and its scripts are renamed .txt); CONTRACT-CLAUSE-SECURITY-FAILURE.md stays at the root until its policy is merged into the contract. Updated README.md to name the live documents. Moved every workflow trigger to the test bed only: before this, pulse-ci.yml ran only on the test bed, six workflows ran only on consumer-v1, and device-capture.yml had no branch filter, so nothing could be said to have been tested on the test bed and one workflow could fire for a pull request into consumer-v1. scripts/check-workflow-branches.sh now enforces that nothing can run on consumer-v1, and scripts/check-contract.sh checks the contract against itself and the Source-Of-Truth (rule, register, traceability and Totals counts; dangling citations; unresolved evidence identifiers). Corrected a stale comment in pulse-instrumented-tests.yml. Added scripts/termux/ (record tool, library, and a hooks folder whose first hook keeps docs/manifest-register.txt in step with AndroidManifest.xml without editing it), scripts/tests/ and governance-tests.yml. From this entry on, Architecture-Contract.md, Source-Of-Truth.md and Build-Plan.md are the live record; this entry supersedes the Current State and Open Items text above the first dated entry, which the ledger gate keeps frozen.
Files touched: Architecture-Contract.md, Source-Of-Truth.md, Build-Plan.md, README.md, docs/archive/ (moved files, index, lineage-b/), .github/workflows/ (eight edited, governance-tests.yml added), scripts/check-workflow-branches.sh, scripts/check-contract.sh, scripts/termux/, scripts/tests/, docs/manifest-register.txt (created by the hook as a baseline; AndroidManifest.xml itself is not changed)
Scope: Documentation, workflow triggers and governance scripts only. No production Kotlin, nothing under android/, no change to the ledger gate, and no change to any expected test total.
Validation status: In the drafting sandbox only: the governance shell tests passed, every edited workflow parsed as YAML, and the installer was run end to end on a copy of the branch. Not run: GitHub Actions on this branch, Gradle, or any device. The first CI run on the pushed branch is the first run of the workflows.
Status: Applied locally by apply-testbed.sh and not pushed. Not closed: closure needs the owner to confirm after CI is green.
Signature: Claude (drafted); the owner records it by committing and pushing this entry — 2026-12-13

2026-12-02 — Align candidate JVM unit-test total with validated test inventory
Who: Repository automation / candidate-branch validation.
What: Updated the candidate's exact JVM unit-test total from 138 to 166 in both `scripts/check-test-integrity.sh` and `.github/workflows/wp-2-build-gates.yml`. The change reflects the verified suite composition: 138 pre-existing tests plus 28 tests in five newly added JVM test classes (BloomFilterEngineTest: 4; PrecedenceEngineTest: 6; SanitizationEngineTest: 6; CallLogRepositoryTest: 6; SettingRepositoryTest: 6). The candidate JUnit artifact contained 41 XML suite files and reported 166 tests, 0 failures, 0 errors, and 0 skipped. The SQLCipher instrumented test is under `src/androidTest` and is not included in this JVM total.
Files touched: `scripts/check-test-integrity.sh`; `.github/workflows/wp-2-build-gates.yml`; `PROJECT_LEDGER.md`.
Scope: candidate branch `test/sqlcipher-4.6.1-candidate` only; no production Kotlin, application behavior, SQLCipher workflow, or `consumer-v1` changes. This is a CI gate-baseline correction, not a relaxation of test execution or result requirements. No tests were removed, skipped, or weakened.
Validation status: sandbox-only; source-level count reconciliation and prior JUnit artifact review complete; CI pending for this commit; no device run. The pre-WP-2 README was stale, and script comments were stale and are now corrected. Existing successful candidate evidence at `d9d34043cd93bfc4590d626fce496fb2dd4d978d` is retained as the parent commit. The new gate must pass on this commit before the correction is considered CI-verified.
Status: Awaiting CI validation.
Signature: Repository automation / candidate-branch validation — 2026-12-02


2026-10-28 — MainApplication.onCreate() DB-init deadline added (withTimeoutOrNull)
Who: Claude (Sonnet), chat session (not Manus AI).
What: MainApplication.onCreate()'s runBlocking DB/Keystore/seedRequiredSources() block had no timeout — unbounded since the app's inception. This is newly relevant given the 2026-09-10 real-device entry above showing ~1.2s of StrictMode-flagged main-thread work in that exact block, and given the open §4.0.7 pre-release gate. Wrapped the existing work in withTimeoutOrNull(DATABASE_INIT_BUDGET_MS = 2000L): on expiry, logs an explicit "SECURITY:" line and lets onCreate() proceed with seeding possibly incomplete — the same already-tolerated state the existing catch(Exception) branch produces today — rather than blocking indefinitely. This does NOT change the seedRequiredSources() ordering guarantee in the class doc (Architecture Contract §2) — seeding still runs synchronously, still before anything else in onCreate() proceeds; it only stops that work from being able to run unbounded. Deliberately did NOT touch SignalGateCallScreeningService's existing withTimeout(3_500) decision budget to make the arithmetic fit under Android's 5000ms deadline (2000 + 3500 = 5500ms on paper) — narrowing that is a separate, undecided product tradeoff (less decision time pushes more real calls into SECURITY_FAILURE) and is flagged, not silently resolved, in the new class doc.
Files touched: android/app/src/main/java/com/signalgate/pulse/MainApplication.kt.
Contract consulted: yes — Architecture Contract §2 (startup ordering) re-read before editing; ordering guarantee unchanged, only given a ceiling.
Validation: scripts/check-architecture-drift.sh run against the modified tree — clean, 0 violations (runBlocking stays in the one file Rule 5 allows it). No local Gradle/compile available in this environment (no Android SDK configured here) — mandatory CI (Pulse Consumer CI, Instrumented Tests, Compose Metrics, Dependency/CVE Scan) is still the authority before this is trusted. Commit hash: [fill in after push]. CI run IDs: [fill in once CI completes].
Status: Ready for commit/push. Do not mark closed until mandatory CI passes.
Follow-up needed: (1) confirm CI green on this commit; (2) DATABASE_INIT_BUDGET_MS=2000ms is a placeholder, not a validated value — Task 2.1 (real-device Telecom cold-start measurement, still open, owner-only) should tune or replace it; (3) the 3.5s decision-budget-vs-2000ms-setup-budget arithmetic gap is an open product decision, not yet made.
Signature: Claude (Sonnet) — 2026-10-28
--- End of ledger entry ---

2026-10-26 — Add StartupTimingTest to mandatory instrumented CI gate and close the Phase 0.8 gap
Who: Repository automation / architecture governance.
What: Confirmed the live instrumented workflow runs the full `connectedPulseDebugAndroidTest` suite, which includes `StartupTimingTest.kt`, and recorded the Phase 0.8 closure in the project ledger. This resolves the previous gap where startup-timing coverage was present in source but not explicitly acknowledged as part of the mandatory branch gate.
Files touched: `.github/workflows/pulse-instrumented-tests.yml`; `PROJECT_LEDGER.md`.
Layers touched: CI gate, instrumentation, and project ledger only.
Contract consulted: yes — the active security/CI contract and the live instrumented workflow were reviewed before closing the gap.
Validation: Confirmed the workflow script runs `:app:connectedPulseDebugAndroidTest`, and `StartupTimingTest.kt` lives under `android/app/src/androidTest`. The full instrumented suite is the required gate for startup-ordering regressions.
Status: The Phase 0.8 startup-timing coverage gap is now recorded as resolved and enforced by the mandatory instrumented CI workflow.
Signature: Repository automation / architecture governance — 2026-10-26

2026-10-26 — Correct stale contract statements about PermissionSettingsScreen and TelemetryViewModel
Who: Repository automation / architecture governance.
What: Corrected the two stale factual errors in the active architecture contract and ledger: `PermissionSettingsScreen` is live and routed in `NavGraph.kt`, and `TelemetryViewModel` has been deliberately removed; no live class or Koin binding remains. This preserves the architectural rule that old contradiction entries are corrected when direct source verification proves them false.
Files touched: `Architecture-Contract.md`; `PROJECT_LEDGER.md`.
Layers touched: architecture governance and project ledger only.
Contract consulted: yes — this session verifies the live branch state before correcting the prior stale entries.
Validation: Reviewed the live files directly (`NavGraph.kt`, `PermissionSettingsScreen.kt`, `RecentCallsViewModel.kt`, and the repo search results) and confirmed the stale issues were documentation drift, not active code issues.
Status: The contract and ledger now reflect the live branch reality.
Signature: Repository automation / architecture governance — 2026-10-26

2026-10-25 — Branch governance rollover to the uploaded audit snapshot as the controlling source-of-truth
Who: Repository automation / branch governance admin.
What: Adopted `SignalGatePulseAudit_20261025_SOURCE_OF_TRUTH (1).md` as the current governing source-of-truth document for `consumer-v1`, and updated the branch governance docs to mark `Source-Of-Truth.md` as historical rather than active.
Files touched: `SignalGatePulseAudit_20261025_SOURCE_OF_TRUTH (1).md`; `Source-Of-Truth.md`; `PROJECT_LEDGER.md`; `README.md`.
Layers touched: governance, documentation, and project ledger only.
Contract consulted: no code or architecture change; branch governance and the current `consumer-v1` file set were checked against the uploaded audit snapshot before the supersession notice was applied.
Validation: Reviewed the updated governance docs and ledger references; no application behavior or source code was changed.
Status: Active branch governance now points to the uploaded 2026-10-25 snapshot as the authoritative source-of-truth document.
Signature: Repository automation / branch governance admin — 2026-10-25

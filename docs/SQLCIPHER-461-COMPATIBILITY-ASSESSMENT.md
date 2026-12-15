# SQLCipher 4.6.1 Compatibility Assessment

**Branch:** `test/sqlcipher-4.6.1-candidate`
**Baseline commit:** `2f7d15d3f6bdc09944407e72b03f6118040522b7`
**Date:** 2026-12-14 (issued); **last updated:** 2026-12-15 with run `49473682759` attempt 4 PASS, the release-signing secret-handling fix and the security review fixes
**Author:** Freebuff coding agent (Buffy), written for the repository owner
**Nature:** documentation only. This document changes no code, dependency, test, build file or workflow.

---

## 1. Purpose

This document answers one question: **is `net.zetetic:sqlcipher-android:4.6.1` safe to keep as the declared SQLCipher dependency of SignalGate Pulse on this branch?**

It records what was checked, how it was checked, what passed, what failed, and what remains unknown. It does not authorise a merge, a release or a Play Store upload. It is an advisory input to the owner's decision.

## 2. Scope, method and evidence classes

**In scope**

- The declared SQLCipher version and the dependency declarations around it.
- The native libraries inside the published AAR and inside the built APKs, including 16 KB page-size alignment.
- The application code paths that load the library, open the database and migrate it.
- The Room / `androidx.sqlite` version pair.
- The R8 keep rules and the mapping output of the release build.
- The test, lint and build evidence that already exists for these paths.

**Out of scope**

- Behaviour or performance differences inside SQLCipher itself between 4.5.5 and 4.6.1.
- Play Store submission, the `consumer-v1` release flow, and any change to the app.
- Any fix of the findings listed in this document.

**Evidence classes** — kept apart on purpose, never mixed:

- **(a) Static inspection** of this repository, or of the published AAR and POM.
- **(b) Local simulation** in this sandbox. No Android device, emulator or Gradle run exists in the sandbox.
- **(c) Actual GitHub Actions execution**, cited with its run ID and URL.

**Labels:** PASS, FAIL, BLOCKED, NOT VERIFIED, NOT APPLICABLE. A PASS needs evidence. A missing capability is never a PASS; it is BLOCKED or NOT VERIFIED with a stated reason.

`PROJECT_LEDGER.md` and `Source-Of-Truth.md` are cited only as secondhand records. They are not used as primary evidence anywhere in this document.

## 3. Pinned baseline and repository state

| Item | Observed value | Evidence |
|---|---|---|
| Branch | `test/sqlcipher-4.6.1-candidate` | (a) `git rev-parse --abbrev-ref HEAD` |
| HEAD | `2f7d15d3f6bdc09944407e72b03f6118040522b7` ("test: run the release-signing harness as a governance test") | (a) `git log` |
| Parent | `92075c6` | (a) `git log` |
| Worktree before this document | clean | (a) `git status --porcelain` |
| Earlier Task A commits | `83d3d20`, `f5a51f3`, `3cd3c70`, `7f38f6a`, `92075c6`, `2f7d15d` are ancestors of HEAD | (a) `git log` |
| `consumer-v1` | `27dc7364a9e161a038f93323091cf023bb671fe6`, not touched by this branch | (a) `git rev-parse origin/consumer-v1` |

The commit `48224f8` ("Adopt sqlcipher-android 4.6.1") is also an ancestor. The candidate workflow runs cited in §9 ran on `48224f8`; the Pulse Consumer CI run cited in §5 and §8 ran on `2f7d15d`. Both commits carry the 4.6.1 declaration.

**Post-push update 2026-12-15:** the Task C commits were pushed. The new evidence runs in §9 ran on `69719ff5740232dccb3588cfe05d96e0721b992b` (five commits on top of baseline `2f7d15d`). Earlier contradictions now updated: the stale ProGuard comment was fixed in `9a134c2` (comment only; keep rules unchanged); the signed release APK is still not an artifact, and the R8 mapping artifact was downloaded and checked in run `49444106307`.

### 3.1 Contradictions found between the premise and the observed state

1. **JVM test count.** The premise states 167 JVM tests. The test-results artifact `16751956235` reports **41 suites, 166 tests, 0 failures, 0 errors, 0 skipped**; a local count of `@Test` annotations in `android/app/src/test` also gives 166 across 41 files; `scripts/check-test-integrity.sh` and `.github/workflows/wp-2-build-gates.yml` both require exactly `tests: 166`. The observed value is 166. **No expected count was changed** to make any gate pass as part of this task.
2. **ProGuard comment.** `android/app/proguard-rules.pro:30` states that the AAR ships no `consumer-rules.pro` or `proguard.txt`. That is true for 4.5.5 and **false for 4.6.1**, which ships a 481-byte `proguard.txt`. The comment is stale. It was not edited in the baseline task. **Updated 2026-12-15:** fixed in commit `9a134c2` (comment only; the keep rules are unchanged).
3. **Release APK availability.** A signed release APK is deliberately not uploaded as a CI artifact (commit `f5a51f3` uploads only the R8 mapping), and the owner reports that the local release APK is not reachable at the moment. Release-APK evidence in this document is therefore taken from the CI job log (class (c)) and from the mapping artifact, not from the APK file itself. **Updated 2026-12-15:** mapping retrieval verification ran in job `152204893574` of run `49444106307` (artifact `16835620048`); no release APK is uploaded.

## 4. Dependency surface

| Item | Declared / observed | Evidence |
|---|---|---|
| SQLCipher for Android | `net.zetetic:sqlcipher-android:4.6.1` | (a) `android/app/build.gradle:183` |
| Room | `androidx.room:room-runtime`, `room-ktx`, `room-compiler` at `2.6.1` | (a) `android/app/build.gradle:179-182` |
| AndroidX SQLite | `androidx.sqlite:sqlite:2.4.0` (app pins this) | (a) `android/app/build.gradle:184` |
| Library's own SQLite dependency | `androidx.sqlite:sqlite:2.2.0`, scope `runtime` | (a) POM of 4.6.1 from Maven Central |
| Library package | `net.zetetic.database.sqlcipher` | (a) AAR contents, R8 mapping |
| Library `minSdkVersion` | 21 | (a) `sqlcipher-android` tag `v4.6.1`, `build.gradle:33` |
| App `minSdkVersion` / `targetSdkVersion` / `compileSdkVersion` | 29 / 35 / 35 | (a) `android/build.gradle:4-6` |
| AGP / Gradle / Kotlin / KSP | 8.7.0 / 8.9 / 1.9.24 / 1.9.24-1.0.20 | (a) `android/build.gradle`, `gradle/wrapper/gradle-wrapper.properties` |

**Reading.** The library requires `androidx.sqlite:sqlite:2.2.0` at runtime; the app declares `2.4.0`. Gradle's normal conflict resolution picks the higher version, so the app should run against 2.4.0. That is the intended arrangement for Room 2.6.1, which is built on the 2.4.0 line. The baseline document recorded the resolved graph as **NOT VERIFIED** because no dependency report existed. **Update 2026-12-15 (c):** run `49444106450` attempt 2, artifact `16835404239`, contains `dependencies-pulseDebugRuntimeClasspath.txt` and two `dependencyInsight` reports: `net.zetetic:sqlcipher-android:4.6.1` resolves to `4.6.1` (`\--- pulseDebugRuntimeClasspath`); `androidx.sqlite:sqlite:2.2.0 -> 2.4.0` resolves to `2.4.0` (conflict resolution between 2.4.0 and 2.2.0); `androidx.sqlite:sqlite-framework:2.3.0 -> 2.4.0`. The resolved-runtime-graph gap is now **PASS** (class (c)).

The library's `minSdkVersion` 21 is below the app's 29, so no manifest-merge or API-level conflict is expected from the library alone. This is a static expectation, not a device run.

## 5. 16 KB page-size compatibility

The app targets SDK 35. Android 15 devices with 16 KB memory pages require 64-bit native libraries that are aligned to `0x4000` and are not stored compressed in the APK. `android/app/build.gradle:119` sets `useLegacyPackaging = false`, which keeps the libraries uncompressed (a); the alignment then comes from the ELF program headers.

**(b) Published AAR, local re-run against Maven Central artifacts:**

| Artifact | ABI | `libsqlcipher.so` first LOAD align | Result |
|---|---|---|---|
| `sqlcipher-android:4.5.5` | `arm64-v8a` | `0x1000` | FAIL (needs `0x4000`) |
| `sqlcipher-android:4.5.5` | `x86_64` | `0x1000` | FAIL |
| `sqlcipher-android:4.6.1` | `arm64-v8a` | `0x4000` | PASS |
| `sqlcipher-android:4.6.1` | `x86_64` | `0x4000` | PASS |
| `sqlcipher-android:4.6.1` | `armeabi-v7a`, `x86` | `0x4000` | PASS (not required for 16 KB) |

`scripts/check-16kb-alignment.sh` reproduces this: default (4.6.1) exits 0; `scripts/check-16kb-alignment.sh 4.5.5` exits 1. That script needs `zipalign` when it is given an APK; it is not installed in this sandbox, so only the AAR/ELF path was run here.

**(c) Built debug APK**, artifact `16702183123` from run `49176532170`: all four ABIs, `libsqlcipher.so` and `libandroidx.graphics.path.so`, first LOAD `0x4000`.

**(c) Built release APK**, job `151651664423` of run `49288280926`, log lines 460-474:

```
arm64-v8a      libsqlcipher.so              0x4000     PASS (16 KB ok)
x86_64         libsqlcipher.so              0x4000     PASS (16 KB ok)
armeabi-v7a / x86  …                          0x4000     n/a (32-bit ABI, not required)
Verification successful
RESULT: all inspected 64-bit libraries are 16 KB compatible.
```

**Post-push update 2026-12-15 (c):**
- Debug APK artifact `16835212416` (run `49444106307`, job `152200666648`): local `readelf` on the downloaded artifact shows `libsqlcipher.so` and `libandroidx.graphics.path.so` first `LOAD` alignment `0x4000` for all four ABIs, and the `.so` entries are stored uncompressed (`compress_type=0`). The job's `check-16kb-alignment.sh` step passed.
- Release APK job `152203042883` (run `49444106307`): log shows `arm64-v8a` and `x86_64` `libsqlcipher.so` and `libandroidx.graphics.path.so` at `0x4000`, and `zipalign` printed `Verification successful`.
- 16 KB runtime: run `49444106450` on `ubuntu-24.04` with `system-images;android-35;google_apis_ps16k;x86_64`; attempt 2 (job `152205817838`, artifact `16835404239`) recorded `PAGE_SIZE=16384`, `SDK_LEVEL=35`, `ABI=x86_64`, 48 instrumented tests with 0 failures/errors/skipped, and debug APK cold launch/force-stop/relaunch with `secure_signal.db` present both times. Attempt 1 failed with an ART reference-cleaner process crash; see §9.1.

**Conclusion:** the 4.6.1 artifacts that were built, packaged and checked are 16 KB compatible, and the full debug suite plus APK smoke ran on an API 35 x86_64 emulator that boots with 16 KB pages on attempt 2. **Still NOT VERIFIED:** a physical 16 KB-page device or an arm64 16 KB image; the emulator run is class (c) evidence, not a device claim. The attempt-1 process crash is recorded as a flake and is not a PASS for that attempt.

## 6. Library loading, database open and migrations

| Step | Code | Status |
|---|---|---|
| Load native library in `SecureDatabase` init block | `database/SecureDatabase.kt:23` `System.loadLibrary("sqlcipher")` | PASS (a) — required for this artifact; 4.6.1 does not auto-load |
| Second load immediately before factory construction | `SecureDatabase.kt:57` | PASS (a) — documented workaround for zetetic/sqlcipher-android issue #4; idempotent |
| Factory construction | `SecureDatabase.kt:59` `SupportOpenHelperFactory(passphrase)` | PASS (a) — class exists in 4.6.1 under `net.zetetic.database.sqlcipher` |
| Room builder wiring | `SecureDatabase.kt:96-97` `openHelperFactory(factory)` + `addMigrations(1_2, 2_3, 3_4)` | PASS (a) |
| Passphrase source | Android Keystore via `SecurityUtils.getDatabasePassphrase` | PASS (a) for wiring; runtime not exercised by this branch's evidence |

The import `net.zetetic.database.sqlcipher.SupportOpenHelperFactory` is unchanged between 4.5.5 and 4.6.1, so no source change was needed for the version bump. The `loadLibrary` calls matter more here than they did with the legacy `net.sqlcipher` artifact: missing them produces `UnsatisfiedLinkError` on every open.

**Update 2026-12-15 (c):** run `49444106450` attempt 2, artifact `16835404239`, exercised the open, migration and query paths on an API 35 x86_64 16 KB-page emulator: `SqlCipherInstrumentedTest` (2 tests), `MigrationTest` (4 tests) and the other instrumented classes all passed, and the debug APK cold-launched through the production Keystore-wrapped passphrase path with `secure_signal.db` present. **Still NOT VERIFIED:** runtime open on a physical device or an arm64 16 KB device; the API 33 run remains prior evidence.

## 7. Migrations, reset path and data durability

- Migrations exist for 1→2, 2→3 and 3→4 (`SecureDatabase.kt:97`). Instrumented `MigrationTest.kt` covers each step separately: `migrate1To2`, `migrate2To3_addsNullableSourceActivationTimestamps`, `migrate3To4_addsLifecycleMetadataWithSafeDefaults`, plus a schema-shape test. **PASS** (c) for the stepwise path.
- **NOT VERIFIED:** a single 1→4 upgrade of a real user database. No test performs that jump, and the branch has no evidence of one.
- Keystore invalidation path: on `KeystoreInvalidatedException` the code deletes `secure_signal.db`, `-wal` and `-shm`, signals `DatabaseResetEvent` and resets the passphrase (`SecureDatabase.kt:36-46`). Static reading is clear and the ordering is deliberate. **PASS** (a) for the logic; **NOT VERIFIED** at runtime, because no test forces a Keystore invalidation.
- **NOT VERIFIED:** `PRAGMA integrity_check`. No such call exists anywhere in the repository (searched `.kt`, `.sh`, `.yml`). A corrupted encrypted database would be reported to the user as empty data rather than as a corruption error.
- **PASS (c) for force-stop on the API 35 x86_64 16 KB emulator; limits below.** **Update 2026-12-15 (c):** `ProcessDeathPersistenceTest` and the two-phase `am force-stop` harness ran in run `49473682883` attempt 2, job `152304002714`, artifact `16849086515`, on commit `d7b2976`. After `pm clear`, the write phase reported `OK (1 test)`, the host force-stopped the app, and the verify phase in a new process reported `OK (1 test)`. The normal connected suite in the same job reports 49 tests, 0 failures, 0 errors, 1 skipped (this test, skipped by the `Assume` guard). **Still NOT VERIFIED:** abrupt `SIGKILL` or power loss, an upgraded database, a physical device, or an arm64 16 KB image. The harness uses `am force-stop`, not `SIGKILL`.
- Observed, not caused by 4.6.1: `SecurityUtils.kt:175` persists with `apply()`, which is asynchronous. A process death before the write reaches disk can trigger the reset path on the next start. This is a pre-existing risk and is listed under "Observed, not actioned" below.

## 8. R8, ProGuard and release packaging

Two keep layers now protect the library:

1. **The app's rules**, `android/app/proguard-rules.pro:30-36`: blanket `-keep,includedescriptorclasses` on `net.zetetic.database.**` for classes and interfaces. The comment above it that says the AAR ships no `proguard.txt` is stale (§3.1).
2. **The library's own rules**, `proguard.txt` inside the 4.6.1 AAR: `-keep class net.zetetic.**` limited to native methods, constructors and `mNativeHandle`, plus `-keepclassmembers` for `SQLiteCustomFunction.name`, `.numArgs`, `.dispatchCallback(String[])` and `SQLiteDebug$PagerStats` fields.

The second layer is new relative to 4.5.5 and covers exactly the fields that JNI looks up by name. A failed lookup there aborts the process, so the keep rules are load-bearing; having both layers is redundancy, not a conflict.

**(c) Release build**, baseline run `49288280926`, job `151651664423`, artifact `16751657198`; **Task C run** `49444106307`, job `152203042883`, artifact `16835620048`, commit `69719ff`:

- `Task :app:minifyPulseReleaseWithR8` ran; `mapping.txt` was produced. The downloaded mapping artifact `16835620048` contains `pulseRelease/{configuration.txt,mapping.txt,resources.txt,seeds.txt,usage.txt}`; `mapping.txt` is 22,780,295 bytes.
- The mapping keeps identity lines for `net.zetetic.database.sqlcipher.SQLiteDatabase`, `…sqlcipher.SQLiteCustomFunction`, `…sqlcipher.SQLiteDebug` and `…sqlcipher.SupportOpenHelperFactory` — none renamed. The three SQLCipher identity lines required by the workflow are present.
- `apksigner` reports `V2 Signer: certificate DN: CN=Christopher Boothe, OU=SignalGate, O=SignalGate, L=Seattle, ST=Washington, C=WA`, not the debug key. No certificate SHA-256 digest was checked in this run.
- Only the mapping is uploaded; the signed APK is not an artifact. The mapping artifact contains no `.apk`, `.aab`, `.jks`, `.keystore` or `.p12` entry. Job `152204893574` of run `49444106307` downloaded the artifact separately and verified its contents.

**Update 2026-12-15 — release signer certificate SHA-256 check:** this follow-up adds `scripts/check-release-signer.sh` and its shell test `scripts/tests/test_release_signer.sh`, and calls it from `pulse-ci.yml` (`build-release`) and `crash-diagnostic.yml` (`crash-diagnostic-release`). The check requires the non-secret repository variable `RELEASE_CERT_SHA256` (64 hexadecimal characters after whitespace and case normalisation), and rejects a missing/malformed variable, a missing signer, multiple signers, a debug-key DN or a digest mismatch. The script verifies the APK and prints the observed signer certificate DN and SHA-256 **before** it checks `RELEASE_CERT_SHA256`, so a failed job log shows the digest to copy into the variable.

**Follow-up push `d7b2976` (c):** the release job `152302128062` of run `49473682759` failed earlier, at `Prepare release signing material`, with `RELEASE_KEYSTORE_BASE64 is not base64: its length is not a multiple of four`. The debug job `152299984424` of the same run passed and the mapping-verify job was skipped. No release APK was built in that run, so the signer check did not run and no observed signer digest was printed.

**Run `49473682759` attempts 2-4 (c):** after the owner re-saved the four release secrets (metadata 09:24-09:28 UTC on 2026-12-15), attempt 2 job `152397554037` failed at `Prepare release signing material` with `RELEASE_KEYSTORE_PASSWORD was rejected by the keystore`. Attempt 3 job `152437768961` passed signing preparation and the release build, printed `Observed release signer certificate DN: CN=Christopher Boothe, OU=SignalGate, O=SignalGate, L=Seattle, ST=Washington, C=US` and `Observed release signer certificate SHA-256: d80c28634998e96c6521f4acb96d491894bb391c7f9a486ab53fe87bc924095e`, then failed because `RELEASE_CERT_SHA256` was unset. The non-secret repository variable `RELEASE_CERT_SHA256` was then set to that observed digest, and `rerun-failed-jobs` produced attempt 4: run `49473682759` completed with conclusion `success` at https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/49473682759. Debug job `152440513863` succeeded. Release job `152440511045` succeeded on all steps; its log shows the same observed DN and SHA-256, `Release signer verified: CN=Christopher Boothe, OU=SignalGate, O=SignalGate, L=Seattle, ST=Washington, C=US`, `Release signer certificate SHA-256 matches RELEASE_CERT_SHA256.`, `arm64-v8a` and `x86_64` `libsqlcipher.so` and `libandroidx.graphics.path.so` at `0x4000` `PASS (16 KB ok)`, `Verification successful`, and `RESULT: all inspected 64-bit libraries are 16 KB compatible.` The R8 mapping artifact `16865304946` was uploaded, and mapping-verify job `152442437759` succeeded. **Certificate SHA-256 identity check: PASS (c).**

**Release-signing secret handling fix (2026-12-15):** the High security finding is fixed in `scripts/prepare-release-signing.sh`. Success now writes only `RELEASE_KEYSTORE_PATH` to `GITHUB_ENV`; passwords and alias are no longer exported to every later step. A failure trap removes the keystore and any temporary CSR, and `--cleanup` removes `$RUNNER_TEMP/release.keystore`. `pulse-ci.yml` and `crash-diagnostic.yml` pass `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` to the release build step in its own env block from `secrets.*`, and run `bash scripts/prepare-release-signing.sh --cleanup` with `if: always()` directly after the build. `scripts/tests/test_signing_prep.sh` fails 12 cases on the old script and passes 36/36 after the fix. Governance Tests run `49524354690` on commit `b7dbade` passed with this test; the release-job workflow changes are exercised by the Pulse Consumer CI run on the next push.

**Security review findings fixed (2026-12-15):** (a) `ArtifactAuthenticityVerifier` now verifies the detached signature over a domain-separated message that binds `algorithm`, `signedAt` and the payload (`signalgate-pulse-manifest-v1\n<algorithm>\n<signedAt>\n` + payload), so an old valid payload cannot be replayed by editing `signedAt`. `ArtifactAuthenticityVerifierTest` signs the same construction and adds a replay case (same 5 `@Test` methods; JVM total stays 166). **NOT VERIFIED:** there is no FTC mirror manifest producer in this repository, so the live producer must adopt the same signed message; no live mirror run was done. (b) `PendingCardRepository` no longer logs the phone number; `scripts/redact-phone-numbers.sh` masks plain, dashed, dotted, spaced, parenthesized and international numbers, keeps ISO timestamps/version strings unchanged, and is used by `scripts/capture-device-behavior.sh` and `scripts/verify-launch-and-capture.sh` so all `crash-diagnostic.yml` log artifacts are filtered before upload. (c) `dependency-scan.yml` pins all actions to full commit SHAs and moves `security-events: write` to the job; new `scripts/check-action-pins.sh` and its test run in Governance Tests and Pulse Consumer CI (all 64 workflow action references pinned locally). (d) `AndroidManifest.xml`: `allowBackup=false`, `PhoneStateReceiver` `exported=false`, `SyncBootReceiver` guarded by `android:permission="android.permission.RECEIVE_BOOT_COMPLETED"`, register updated. (e) `android/app/build.gradle` comments now match the code: unset signing env produces an unsigned release APK (no debug fallback) and CI fails closed; Room schemas 1–4; migrations 1_2, 2_3 and 3_4. (f) `scripts/check-16kb-alignment.sh` verifies the downloaded Maven AAR SHA-256 against the published `.sha256` file before inspecting it; a mismatch exits 1, and a missing or malformed checksum exits 2. Local shell tests pass. **CI evidence (c):** commit `2a5bc3d` passed Pulse Consumer CI run `49525281126` (debug job `152475111255`: action-pin gate, build, 16 KB check, 166 JVM tests in artifact `16871213262` with 0 failures/errors/skipped, lint artifact `16871785817`; release job `152478455640`: signing preparation, build, cleanup log `Release signing material removed from the runner temp directory.`, signer SHA-256 `d80c28634998e96c6521f4acb96d491894bb391c7f9a486ab53fe87bc924095e` matched `RELEASE_CERT_SHA256`, 16 KB PASS, R8 mapping artifact `16871433536`; mapping-verify job `152480672645` success). Pulse Instrumented Tests run `49525281071`, 16 KB runtime run `49525281072` attempt 1 (job `152475111278`, artifact `16871272363`: `PAGE_SIZE=16384`, 49 connected tests, process-death write/verify each `OK (1 test)` after force-stop), Governance Tests `49525281145`, Dependency and CVE Scan `49525281115` and Secret Scan `49525281148` all succeeded. Compose Metrics CI run `49525281101` attempt 1 failed at Gradle dependency resolution with Maven Central HTTP 429 (infrastructure, not source); attempt 2 succeeded (job `152481234263`).

**Status:** PASS (c) for "R8 runs, keeps the JNI surface, the release APK is signed, the signer certificate SHA-256 matches `RELEASE_CERT_SHA256`, and the APK is 16 KB aligned". **NOT VERIFIED:** running that release APK on a device.

## 9. Test, lint and build evidence

| Evidence | Run / artifact | Commit | Result |
|---|---|---|---|
| JVM unit tests | artifact `16751956235`, run `49288280926` | `2f7d15d` | **PASS**: 41 suites, 166 tests, 0 failures, 0 errors, 0 skipped |
| Instrumented tests | artifact `16702961387`, run `49176534380` | `48224f8` | **PASS**: 48 tests, 0 failures, 0 errors, 0 skipped. Emulator `emulator-5554`, API 33, `x86_64`, `google_apis` |
| Android Lint | artifact `16751841325`, run `49288280926` | `2f7d15d` | **PASS** for the gate: 0 errors, 58 warnings, 1 information. No finding names `zetetic` |
| R8 mapping | artifact `16751657198`, run `49288280926` | `2f7d15d` | **PASS**: mapping produced, JNI classes kept (§8) |
| Candidate validation workflow | run `49176532170` | `48224f8` | success |
| Instrumented workflow | run `49176534380` | `48224f8` | success |
| Pulse Consumer CI (debug + release jobs) | run `49288280926` | `2f7d15d` | success, both jobs |
| **Task C:** JVM unit tests | artifact `16835442139`, run `49444106307` | `69719ff` | **PASS**: 41 suites, 166 tests, 0 failures, 0 errors, 0 skipped |
| **Task C:** Instrumented tests, 16 KB emulator, attempt 1 | artifact `16835277739`, run `49444106450` attempt 1 | `69719ff` | **FAIL (infra/runtime flake):** 33 of 48 tests completed, 1 failed test case with an empty `<failure>`, then `Process crashed`; see §9.1 |
| **Task C:** Instrumented tests, 16 KB emulator, attempt 2 | artifact `16835404239`, run `49444106450` attempt 2 | `69719ff` | **PASS**: 48 tests, 0 failures, 0 errors, 0 skipped; API 35 x86_64, 16 KB pages |
| **Task C:** Android Lint | artifact `16835207375`, run `49444106307` | `69719ff` | **PASS** for the gate: 0 errors, 58 warnings, 1 information; no SQLCipher finding (the SQLCipher text match is a `GradleDependency` warning's source line for Room 2.6.1 → 2.8.5) |
| **Task C:** Debug APK alignment | artifact `16835212416`, run `49444106307` | `69719ff` | **PASS**: all four ABIs' `.so` first LOAD `0x4000`; libraries stored uncompressed (`compress_type=0`) |
| **Task C:** R8 mapping artifact | artifact `16835620048`, run `49444106307`; verify job `152204893574` | `69719ff` | **PASS**: mapping produced, three SQLCipher identity lines kept, no APK/AAB/signing file |
| **Task C:** Pulse Consumer CI (debug, release, mapping verify) | run `49444106307` | `69719ff` | success, all three jobs (`152200666648`, `152203042883`, `152204893574`) |
| **Task C:** 16 KB runtime workflow | run `49444106450` | `69719ff` | overall success on attempt 2; attempt 1 failed (§9.1) |
| **Task C:** Governance Tests | run `49444106193` | `69719ff` | success |
| **Task C follow-up:** JVM unit tests | artifact `16847684643`, run `49473682759` | `d7b2976` | **PASS**: 41 suites, 166 tests, 0 failures, 0 errors, 0 skipped |
| **Task C follow-up:** Pulse Consumer CI | run `49473682759` | `d7b2976` | debug job `152299984424` success (artifacts `16848487556`, `16847684643`, `16847539801`); release job `152302128062` **FAIL** at `Prepare release signing material` (`RELEASE_KEYSTORE_BASE64` length is not a multiple of four); mapping-verify job `152302196364` skipped |
| **Task C follow-up:** 16 KB runtime workflow, attempt 1 | run `49473682883` attempt 1, artifact `16848910113` | `d7b2976` | **FAIL (infrastructure):** `Capture resolved runtime dependency graph` failed with Maven Central HTTP 429; the emulator step did not run |
| **Task C follow-up:** 16 KB runtime workflow, attempt 2 | run `49473682883` attempt 2, job `152304002714`, artifact `16849086515` | `d7b2976` | **PASS**: `PAGE_SIZE=16384`, API 35 x86_64; 49 connected tests, 0 failures, 0 errors, 1 skipped; process-death write and verify phases each `OK (1 test)`; two cold launches with `secure_signal.db`; `sqlcipher-android:4.6.1` and `androidx.sqlite:sqlite:2.2.0 -> 2.4.0` in the resolved graph |
| **Task C follow-up:** Governance Tests, Secret Scan, Dependency and CVE Scan, Compose Metrics CI, Pulse Instrumented Tests | runs `49473682735`, `49473682741`, `49473682903`, `49473682803`, `49473682802` | `d7b2976` | success |
| **Task C follow-up:** Pulse Consumer CI, attempt 4 | run `49473682759` attempt 4, URL https://github.com/avignonbo-jpg/Signal-Gate-Pulse/actions/runs/49473682759 | `d7b2976` | **PASS**: debug job `152440513863` success; release job `152440511045` success; observed signer SHA-256 `d80c28634998e96c6521f4acb96d491894bb391c7f9a486ab53fe87bc924095e` matched `RELEASE_CERT_SHA256`; 16 KB alignment PASS; R8 mapping artifact `16865304946`; mapping-verify job `152442437759` success |
| **Security follow-up:** Pulse Consumer CI (debug, release, mapping verify) | run `49525281126` | `2a5bc3d` | **PASS**: debug job `152475111255` (action-pin gate, 166 JVM tests in artifact `16871213262`, lint `16871785817`); release job `152478455640` (cleanup log `Release signing material removed from the runner temp directory.`, signer `d80c28634998e96c6521f4acb96d491894bb391c7f9a486ab53fe87bc924095e` matched `RELEASE_CERT_SHA256`, 16 KB alignment PASS, mapping artifact `16871433536`); mapping-verify job `152480672645` success |
| **Security follow-up:** Pulse Instrumented Tests | run `49525281071`, artifact `16870518760` | `2a5bc3d` | success |
| **Security follow-up:** 16 KB runtime | run `49525281072` attempt 1, job `152475111278`, artifact `16871272363` | `2a5bc3d` | **PASS**: `PAGE_SIZE=16384`, API 35 x86_64, 49 connected tests with ProcessDeath skipped by its `Assume` guard; process-death write and verify phases each `OK (1 test)` after host force-stop |
| **Security follow-up:** Governance Tests, Dependency and CVE Scan, Secret Scan | runs `49525281145`, `49525281115`, `49525281148` | `2a5bc3d` | success (`check-action-pins.sh` and the signing-prep test are in Governance Tests) |
| **Security follow-up:** Compose Metrics CI | run `49525281101` | `2a5bc3d` | attempt 1 **FAIL (infrastructure):** Maven Central HTTP 429 during Gradle dependency resolution; attempt 2 **PASS** (job `152481234263`) |

Lint warning mix, for completeness: `UnusedResources` 37, `GradleDependency` 11, `LogNotTimber` 7, and four single findings. None concerns SQLCipher. In the Task C lint XML the one text match for SQLCipher is the `errorLine1` source line of the Room `GradleDependency` warning at `android/app/build.gradle:180`, not a SQLCipher finding.

### 9.1 16 KB emulator attempt 1 process crash (flake)

- Run `49444106450` attempt 1: job `152200666728`, artifact `16835277739`. The job started 48 tests; 33 completed. The XML reports `tests="33" failures="1"`; the failing test case is `SourceActivationTransactionTest.acceptedReplacement_persistsLifecycleMetadata` with an empty `<failure></failure>`, followed by `<system-err>Test run failed to complete. Instrumentation run failed due to Process crashed.</system-err>`.
- The test logcat shows the test started at `02:14:01.992`; at `02:14:02.004` the daemon thread `ReferenceQueueDaemon` (tid 5949) logged `java.lang.Error: Cleaner terminated abnormally`, caused by `java.lang.NullPointerException: Attempt to invoke interface method 'void java.lang.Runnable.run()' on a null object reference` at `sun.misc.Cleaner.clean(Cleaner.java:170)`, then `System.exit called, status: 1`. In the Android 15 `sun.misc.Cleaner` source, line 170 is `thunk.run()`; `clean()` catches a throwable from the cleanup thunk, prints this error and calls `System.exit(1)` (class (a), AOSP `libcore` source checked). The crash is in the Java reference-cleaner daemon, not a failed assertion in app or SQLCipher code.
- The preceding test logcat also contains `sqlcipher: ERROR MEMORY sqlcipher_mlock: mlock() returned -1 errno=12` during the SQLCipher wrong-passphrase test. The same message appears in 2 logcat files of attempt 1 and 2 files of attempt 2, so it is not unique to the failed attempt and no causal link is proven.
- Attempt 2 (job `152205817838`, artifact `16835404239`) ran after a `rerun-failed-jobs` call and passed all 48 tests; no source, test or workflow file changed between attempts. The exact cause of the null cleanup thunk is not proven. It is classified as an instrumentation/ART runtime flake, not a 4.6.1 compatibility failure. No retry, soft-fail or `continue-on-error` was added; the failed attempt and the passed rerun are both recorded.

The test counts above are observations. They are not a new authorised baseline, and this task did not touch the expected counts in any gate.

## 10. Status matrix

| # | Area | Status | Basis |
|---|---|---|---|
| 1 | Declared dependency is 4.6.1 | **PASS** | (a) `build.gradle:183` |
| 2 | 64-bit native libraries in the published AAR are 16 KB aligned | **PASS** | (b) `readelf` and `check-16kb-alignment.sh` on the Maven artifacts |
| 3 | Debug APK ships aligned, uncompressed native libraries | **PASS** | (c) artifacts `16702183123` and `16835212416` (run `49444106307`); local readelf confirms 0x4000 and stored entries |
| 4 | Release APK ships aligned native libraries and a real signer | **PASS** | (c) jobs `151651664423`, `152203042883` (run `49444106307`) and `152440511045` (run `49473682759` attempt 4); artifact `16865304946`; certificate SHA-256 matches `RELEASE_CERT_SHA256` (row 16) |
| 5 | Code loads and constructs the 4.6.1 API correctly | **PASS** | (a) `SecureDatabase.kt:23,57,59,96-97`; import unchanged |
| 6 | Room 2.6.1 + `androidx.sqlite` 2.4.0 are compatible with the library's 2.2.0 requirement | **PASS** | (a) declarations and POM; (c) resolved graph in run `49444106450` attempt 2, artifact `16835404239` (`sqlite:2.2.0 -> 2.4.0`) |
| 7 | Stepwise migrations 1→2, 2→3, 3→4 | **PASS** | (c) `MigrationTest` in artifacts `16702961387` and `16835404239` (run `49444106450` attempt 2) |
| 8 | Keystore invalidation reset path | **PASS (static)** | (a) `SecureDatabase.kt:36-46`; runtime **NOT VERIFIED** |
| 9 | R8 keeps the JNI surface and the release build succeeds | **PASS** | (c) runs `49288280926` and `49444106307`; mapping artifact verified by job `152204893574` |
| 10 | JVM unit test suite | **PASS** | (c) artifacts `16751956235` and `16835442139` (run `49444106307`): 41 suites, 166 tests |
| 11 | Instrumented suite | **PASS** for API 33 and API 35 16 KB x86_64 | (c) artifacts `16702961387`, `16835404239`, and `16849086515` (run `49473682883` attempt 2: 49 tests, 1 skipped, 0 failures); attempt 1 of run `49444106450` failed with a runtime crash (§9.1) |
| 12 | Lint gate | **PASS** with 58 warnings | (c) artifacts `16751841325` and `16835207375` (run `49444106307`); 0 errors, 1 information |
| 13 | Runtime on a 16 KB page emulator (API 35 x86_64) | **PASS on attempt 2; attempt 1 FAIL** | (c) run `49444106450` attempt 2, artifact `16835404239` (48/48 tests, smoke); run `49473682883` attempt 2, artifact `16849086515` (`PAGE_SIZE=16384`, 49 tests with 1 skipped, process-death harness, smoke); attempt 1 of both runs failed before the emulator step or in the ART cleaner thread (§9.1); physical/arm64 device **NOT VERIFIED** |
| 14 | Process-death persistence | **PASS for force-stop on the API 35 x86_64 16 KB emulator** | (c) run `49473682883` attempt 2, job `152304002714`, artifact `16849086515`: write phase `OK (1 test)`, host force-stop, new-process verify phase `OK (1 test)`; `SIGKILL`, power loss, upgraded database and physical/arm64 device **NOT VERIFIED** |
| 15 | Direct 1→4 upgrade, `PRAGMA integrity_check` | **NOT VERIFIED** | No test, no code path |
| 16 | Release signer certificate SHA-256 identity check | **PASS** | (c) run `49473682759` attempt 4, release job `152440511045`: observed SHA-256 `d80c28634998e96c6521f4acb96d491894bb391c7f9a486ab53fe87bc924095e` matches the non-secret `RELEASE_CERT_SHA256` variable (set 2026-12-15); attempts 2 and 3 failed before the check or on the unset variable (§8) |
| 17 | R8 mapping artifact retrieval and contents check | **PASS** | (c) run `49444106307` job `152204893574`, artifact `16835620048` |
| 18 | Security hardening follow-up (`signedAt` binding, log redaction, action pins, manifest flags, AAR checksum) | **PASS (c)** | (a) code and manifests read; (b) `scripts/tests/run-all.sh` and redaction self-test pass; (c) run `49525281126` debug/release/mapping verify success, run `49525281071` instrumented success, run `49525281072` 16 KB runtime success, Governance `49525281145`/Dependency `49525281115`/Secret `49525281148` success; Compose Metrics `49525281101` attempt 1 failed on Maven 429 (infrastructure); attempt 2 passed (job `152481234263`) |

**BLOCKED** items: none for this assessment. Local Gradle, lint and unit runs are **BLOCKED** in the sandbox (no Android SDK, no emulator), which is why class (c) runs are used instead.

**Failures found:** none in the declared version or its packaging. The only FAIL results in the baseline AAR checks are the 4.5.5 libraries, recorded to show the check discriminates. Task C attempt 1 failed with a process crash in the ART cleaner thread (§9.1) and attempt 2 passed; it is recorded as a flake, not hidden. The release signer certificate SHA-256 check passed in run `49473682759` attempt 4.

## 11. Recommendation

**CONDITIONAL.** Keep `net.zetetic:sqlcipher-android:4.6.1` declared and continue on this branch. The compatibility question for static, packaging and build evidence is answered positively: the library loads through the existing code path without source changes, its native libraries are 16 KB aligned in the AAR, the debug APK and the release APK, R8 keeps the JNI surface, and all existing gates pass on the dependency.

The recommendation is conditional because the runtime questions below still need evidence. They should be closed before this branch is merged into `consumer-v1` or shipped:

1. Run the app once on a 16 KB page device or Android 15 arm64 emulator image: install, open an existing encrypted database, read and write, restart. **Updated 2026-12-15:** the API 35 x86_64 16 KB emulator run `49444106450` attempt 2 covers the emulator case (48/48 tests, APK cold launch/relaunch); a physical 16 KB device or arm64 image is still not tested, and attempt 1 crashed in the ART cleaner thread (root cause not proven).
2. Prove that a pending write survives process death, given `SecurityUtils.kt:175` uses `apply()`. **Updated 2026-12-15:** `ProcessDeathPersistenceTest` and the two-phase force-stop harness passed in run `49473682883` attempt 2 on the API 35 x86_64 16 KB emulator (write phase `OK (1 test)`, force-stop, verify phase `OK (1 test)`). A `SIGKILL` or power-loss case and an upgraded database remain **NOT VERIFIED**.
3. Decide whether `PRAGMA integrity_check` belongs in the open path. If yes, add it; if no, record the decision.
4. Capture the resolved dependency graph (`:app:dependencies`) so the `androidx.sqlite` 2.4.0 vs 2.2.0 question is closed with a build output, not with version-number reasoning. **Closed 2026-12-15:** run `49444106450` attempt 2 artifact `16835404239` shows `androidx.sqlite:sqlite` 2.4.0 selected (`2.2.0 -> 2.4.0`).
5. Either refresh the stale ProGuard comment in `proguard-rules.pro:30` or remove the now-redundant blanket keep in a later code change — not in this documentation-only task. **Updated 2026-12-15:** the comment was fixed in commit `9a134c2`; removing the blanket keep remains a separate code change.

The 2026-12-15 follow-up condition is closed: the non-secret repository variable `RELEASE_CERT_SHA256` is set to the observed release signer certificate SHA-256 `d80c28634998e96c6521f4acb96d491894bb391c7f9a486ab53fe87bc924095e`, and the release signer check passed in run `49473682759` attempt 4. The check stays fail-closed; a future certificate rotation must update the variable in a reviewed change and record the old and new fingerprints in `PROJECT_LEDGER.md`.

The 2026-12-15 security follow-up adds one compatibility condition: the FTC mirror manifest producer must sign the domain-separated message that now includes `signedAt` and the payload. No producer exists in this repository, so live producer compatibility is **NOT VERIFIED**; verify it with a real mirror manifest before relying on FTC sync.

This document is advisory. It is not a merge approval, not a release approval, and it makes no claim about behaviour on devices that were never exercised.

---

## Observed, not actioned

Findings outside the scope of this assessment. They are recorded so they are not lost, and were not changed.

**Build-plan triage (2026-12-15):** build-relevant items from this list are tracked in `Build-Plan.md` Phase 10: AP-10.18 (`apply()`), AP-10.19 (remaining `|| true`), AP-10.20 (redundant 4.6.1 override), AP-10.21 (blanket ProGuard keep), AP-10.22 (`sqlcipher_mlock` observation), AP-10.23 (retention) and AP-10.24 (threat model). Items with no build reason stay out of scope; the per-item decision table is in `Build-Plan.md`.

- `SecurityUtils.kt:175` persists the wrapped passphrase marker with `apply()` (asynchronous). A process death can lose it and send the next start through the database reset path.
- The 16 KB emulator logs show `sqlcipher: ERROR MEMORY sqlcipher_mlock: mlock() returned -1 errno=12` on both attempts (2 logcat files per attempt); no proven link to the attempt-1 crash, not actioned.
- Pre-existing fail-open patterns outside this change: `device-capture.yml:38` and `generate-room-schema.yml:45,48` use `|| true`.
- The blanket `-keep,includedescriptorclasses class net.zetetic.database.** { *; }` rule prevents shrinking and obfuscating a whole third-party package. The 4.6.1 AAR now ships its own rules, so the blanket rule is redundant. Removing it would change release behaviour and needs its own evidence.
- `pulse-ci.yml` no longer triggers on `consumer-v1` (commit `3cd3c70`), so a real release branch needs its own trigger. The release APK produced on this branch uses the repository signing secrets when present, otherwise a throwaway keystore.
- `sqlcipher-461-candidate.yml` and `sqlcipher-461-instrumented.yml` still force 4.6.1 through a Gradle init script. It now matches the declaration, so the override is redundant rather than wrong.
- `docs/manifest-register.txt` records only the AndroidManifest surface. There is no document register, so this new file needs no register entry.
- The security review findings from 2026-12-15 (signing secrets in `GITHUB_ENV`, unsigned `signedAt`, raw log uploads, unpinned `dependency-scan.yml` actions, `allowBackup`, exported receivers, stale build comments, AAR checksum) are fixed and recorded in §8 above; they are no longer open findings.
- Compose Metrics CI run `49525281101` on `2a5bc3d` failed attempt 1 on Maven Central HTTP 429 during Gradle dependency resolution; that is an infrastructure failure, not a source failure. Attempt 2 (job `152481234263`) succeeded.

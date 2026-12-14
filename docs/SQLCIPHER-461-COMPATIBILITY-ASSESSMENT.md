# SQLCipher 4.6.1 Compatibility Assessment

**Branch:** `test/sqlcipher-4.6.1-candidate`
**Baseline commit:** `2f7d15d3f6bdc09944407e72b03f6118040522b7`
**Date:** 2026-12-14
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

### 3.1 Contradictions found between the premise and the observed state

1. **JVM test count.** The premise states 167 JVM tests. The test-results artifact `16751956235` reports **41 suites, 166 tests, 0 failures, 0 errors, 0 skipped**; a local count of `@Test` annotations in `android/app/src/test` also gives 166 across 41 files; `scripts/check-test-integrity.sh` and `.github/workflows/wp-2-build-gates.yml` both require exactly `tests: 166`. The observed value is 166. **No expected count was changed** to make any gate pass as part of this task.
2. **ProGuard comment.** `android/app/proguard-rules.pro:30` states that the AAR ships no `consumer-rules.pro` or `proguard.txt`. That is true for 4.5.5 and **false for 4.6.1**, which ships a 481-byte `proguard.txt`. The comment is stale. It was not edited, because this task is documentation only.
3. **Release APK availability.** A signed release APK is deliberately not uploaded as a CI artifact (commit `f5a51f3` uploads only the R8 mapping), and the owner reports that the local release APK is not reachable at the moment. Release-APK evidence in this document is therefore taken from the CI job log (class (c)) and from the mapping artifact, not from the APK file itself.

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

**Reading.** The library requires `androidx.sqlite:sqlite:2.2.0` at runtime; the app declares `2.4.0`. Gradle's normal conflict resolution picks the higher version, so the app should run against 2.4.0. That is the intended arrangement for Room 2.6.1, which is built on the 2.4.0 line. **However, no dependency report (`./gradlew :app:dependencies`) was produced in this environment**, so the resolved graph is **NOT VERIFIED**; only the declared versions are confirmed. This is not a defect, it is a gap in the evidence.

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

**Conclusion:** the 4.6.1 artifacts that were built, packaged and checked here are 16 KB compatible. **NOT VERIFIED:** actual execution on a device with 16 KB pages. No such device or system image is available in this environment, and no workflow run loads the app on one.

## 6. Library loading, database open and migrations

| Step | Code | Status |
|---|---|---|
| Load native library in `SecureDatabase` init block | `database/SecureDatabase.kt:23` `System.loadLibrary("sqlcipher")` | PASS (a) — required for this artifact; 4.6.1 does not auto-load |
| Second load immediately before factory construction | `SecureDatabase.kt:57` | PASS (a) — documented workaround for zetetic/sqlcipher-android issue #4; idempotent |
| Factory construction | `SecureDatabase.kt:59` `SupportOpenHelperFactory(passphrase)` | PASS (a) — class exists in 4.6.1 under `net.zetetic.database.sqlcipher` |
| Room builder wiring | `SecureDatabase.kt:96-97` `openHelperFactory(factory)` + `addMigrations(1_2, 2_3, 3_4)` | PASS (a) |
| Passphrase source | Android Keystore via `SecurityUtils.getDatabasePassphrase` | PASS (a) for wiring; runtime not exercised by this branch's evidence |

The import `net.zetetic.database.sqlcipher.SupportOpenHelperFactory` is unchanged between 4.5.5 and 4.6.1, so no source change was needed for the version bump. The `loadLibrary` calls matter more here than they did with the legacy `net.sqlcipher` artifact: missing them produces `UnsatisfiedLinkError` on every open.

**NOT VERIFIED:** a runtime open of an encrypted database on a device with this exact dependency set. The instrumented run in §9 does exercise open, migration and query paths on an API 33 x86_64 emulator, which is the closest available evidence.

## 7. Migrations, reset path and data durability

- Migrations exist for 1→2, 2→3 and 3→4 (`SecureDatabase.kt:97`). Instrumented `MigrationTest.kt` covers each step separately: `migrate1To2`, `migrate2To3_addsNullableSourceActivationTimestamps`, `migrate3To4_addsLifecycleMetadataWithSafeDefaults`, plus a schema-shape test. **PASS** (c) for the stepwise path.
- **NOT VERIFIED:** a single 1→4 upgrade of a real user database. No test performs that jump, and the branch has no evidence of one.
- Keystore invalidation path: on `KeystoreInvalidatedException` the code deletes `secure_signal.db`, `-wal` and `-shm`, signals `DatabaseResetEvent` and resets the passphrase (`SecureDatabase.kt:36-46`). Static reading is clear and the ordering is deliberate. **PASS** (a) for the logic; **NOT VERIFIED** at runtime, because no test forces a Keystore invalidation.
- **NOT VERIFIED:** `PRAGMA integrity_check`. No such call exists anywhere in the repository (searched `.kt`, `.sh`, `.yml`). A corrupted encrypted database would be reported to the user as empty data rather than as a corruption error.
- **NOT VERIFIED:** survival of app data across process death. No test kills the process.
- Observed, not caused by 4.6.1: `SecurityUtils.kt:175` persists with `apply()`, which is asynchronous. A process death before the write reaches disk can trigger the reset path on the next start. This is a pre-existing risk and is listed under "Observed, not actioned" below.

## 8. R8, ProGuard and release packaging

Two keep layers now protect the library:

1. **The app's rules**, `android/app/proguard-rules.pro:30-36`: blanket `-keep,includedescriptorclasses` on `net.zetetic.database.**` for classes and interfaces. The comment above it that says the AAR ships no `proguard.txt` is stale (§3.1).
2. **The library's own rules**, `proguard.txt` inside the 4.6.1 AAR: `-keep class net.zetetic.**` limited to native methods, constructors and `mNativeHandle`, plus `-keepclassmembers` for `SQLiteCustomFunction.name`, `.numArgs`, `.dispatchCallback(String[])` and `SQLiteDebug$PagerStats` fields.

The second layer is new relative to 4.5.5 and covers exactly the fields that JNI looks up by name. A failed lookup there aborts the process, so the keep rules are load-bearing; having both layers is redundancy, not a conflict.

**(c) Release build**, run `49288280926`, job `151651664423`, artifact `16751657198`:

- `Task :app:minifyPulseReleaseWithR8` ran; `mapping.txt` was produced.
- The mapping keeps identity lines for `net.zetetic.database.sqlcipher.SQLiteDatabase`, `…sqlcipher.SQLiteCustomFunction`, `…sqlcipher.SQLiteDebug` and `…sqlcipher.SupportOpenHelperFactory` — none renamed.
- `apksigner` reports `V2 Signer: certificate DN: CN=Christopher Boothe, OU=SignalGate, O=SignalGate, L=Seattle, ST=Washington, C=WA`, not the debug key.
- Only the mapping is uploaded; the signed APK is not an artifact.

**Status:** PASS (c) for "R8 runs, keeps the JNI surface, and the release APK is signed and 16 KB aligned". **NOT VERIFIED:** running that release APK on a device, so R8 runtime behaviour is proven by keep rules and a successful build, not by execution.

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

Lint warning mix, for completeness: `UnusedResources` 37, `GradleDependency` 11, `LogNotTimber` 7, and four single findings. None concerns SQLCipher.

The test counts above are observations. They are not a new authorised baseline, and this task did not touch the expected counts in any gate.

## 10. Status matrix

| # | Area | Status | Basis |
|---|---|---|---|
| 1 | Declared dependency is 4.6.1 | **PASS** | (a) `build.gradle:183` |
| 2 | 64-bit native libraries in the published AAR are 16 KB aligned | **PASS** | (b) `readelf` and `check-16kb-alignment.sh` on the Maven artifacts |
| 3 | Debug APK ships aligned, uncompressed native libraries | **PASS** | (c) artifact `16702183123` |
| 4 | Release APK ships aligned native libraries and a real signer | **PASS** | (c) job `151651664423` log, artifact `16751657198` |
| 5 | Code loads and constructs the 4.6.1 API correctly | **PASS** | (a) `SecureDatabase.kt:23,57,59,96-97`; import unchanged |
| 6 | Room 2.6.1 + `androidx.sqlite` 2.4.0 are compatible with the library's 2.2.0 requirement | **PASS (static only)** | (a) declarations and POM; resolved graph **NOT VERIFIED** |
| 7 | Stepwise migrations 1→2, 2→3, 3→4 | **PASS** | (c) `MigrationTest` in artifact `16702961387` |
| 8 | Keystore invalidation reset path | **PASS (static)** | (a) `SecureDatabase.kt:36-46`; runtime **NOT VERIFIED** |
| 9 | R8 keeps the JNI surface and the release build succeeds | **PASS** | (c) run `49288280926` |
| 10 | JVM unit test suite | **PASS** | (c) artifact `16751956235` |
| 11 | Instrumented suite | **PASS** for API 33 x86_64 | (c) artifact `16702961387` |
| 12 | Lint gate | **PASS** with 58 warnings | (c) artifact `16751841325` |
| 13 | Direct 1→4 upgrade, process-death persistence, `PRAGMA integrity_check`, runtime on a 16 KB device | **NOT VERIFIED** | No test, no code path, no device in any evidence class |

**BLOCKED** items: none for this assessment. Local Gradle, lint and unit runs are **BLOCKED** in the sandbox (no Android SDK, no emulator), which is why class (c) runs are used instead.

**Failures found:** none in the declared version or its packaging. The only FAIL results in this document are the 4.5.5 baseline libraries, recorded to show the check discriminates.

## 11. Recommendation

**CONDITIONAL.** Keep `net.zetetic:sqlcipher-android:4.6.1` declared and continue on this branch. The compatibility question for static, packaging and build evidence is answered positively: the library loads through the existing code path without source changes, its native libraries are 16 KB aligned in the AAR, the debug APK and the release APK, R8 keeps the JNI surface, and all existing gates pass on the dependency.

The recommendation is conditional because the runtime questions below have no evidence yet. They should be closed before this branch is merged into `consumer-v1` or shipped:

1. Run the app once on a 16 KB page device or Android 15 arm64 emulator image: install, open an existing encrypted database, read and write, restart.
2. Prove that a pending write survives process death, given `SecurityUtils.kt:175` uses `apply()`.
3. Decide whether `PRAGMA integrity_check` belongs in the open path. If yes, add it; if no, record the decision.
4. Capture the resolved dependency graph (`:app:dependencies`) so the `androidx.sqlite` 2.4.0 vs 2.2.0 question is closed with a build output, not with version-number reasoning.
5. Either refresh the stale ProGuard comment in `proguard-rules.pro:30` or remove the now-redundant blanket keep in a later code change — not in this documentation-only task.

This document is advisory. It is not a merge approval, not a release approval, and it makes no claim about behaviour on devices that were never exercised.

---

## Observed, not actioned

Findings outside the scope of this assessment. They are recorded so they are not lost, and were not changed.

- `SecurityUtils.kt:175` persists the wrapped passphrase marker with `apply()` (asynchronous). A process death can lose it and send the next start through the database reset path.
- Pre-existing fail-open patterns outside this change: `device-capture.yml:38` and `generate-room-schema.yml:45,48` use `|| true`.
- The blanket `-keep,includedescriptorclasses class net.zetetic.database.** { *; }` rule prevents shrinking and obfuscating a whole third-party package. The 4.6.1 AAR now ships its own rules, so the blanket rule is redundant. Removing it would change release behaviour and needs its own evidence.
- `pulse-ci.yml` no longer triggers on `consumer-v1` (commit `3cd3c70`), so a real release branch needs its own trigger. The release APK produced on this branch uses the repository signing secrets when present, otherwise a throwaway keystore.
- `sqlcipher-461-candidate.yml` and `sqlcipher-461-instrumented.yml` still force 4.6.1 through a Gradle init script. It now matches the declaration, so the override is redundant rather than wrong.
- `docs/manifest-register.txt` records only the AndroidManifest surface. There is no document register, so this new file needs no register entry.
- `android/app/build.gradle:136` points `room.schemaLocation` at `android/app/schemas`, and the comment there says schema versions 1-3 are exported, while `SecureDatabase.kt:97` registers migrations up to 3→4. The comment looks stale.

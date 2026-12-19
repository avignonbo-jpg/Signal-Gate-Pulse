# SG-0.2 declared-versus-resolved dependency comparison

**Agent-authored comparison.** The archived reports are immutable evidence from commit `5e87663e176e3f4e54b84334da32d134718c2986`, captured by Dependency Reports run `50320512922` on JDK 17 / x86_64. This comparison does not modify the archived reports or `android/app/build.gradle`. This file is agent-authored, is not part of artifact 17236747851, and is not one of the 34 hashed files listed in `run-metadata.json`.

The declared column is read from `android/build.gradle` and `android/app/build.gradle` at the G4 branch snapshot. The resolved column is read from the archived reports. `->` means a requested version was selected at another resolved version; `(c)` means Gradle constraint selection. Direct, transitive, upgraded, constrained, substituted, local-JAR, platform/BOM, and unknown cases are classified separately.

Release dependency coverage: **not-evaluated**. The owner-excluded `pulseDebugUnitTestRuntimeClasspath` and `pulseDebugAndroidTestRuntimeClasspath` reports are not represented as captured reports.

### Group: SQLCipher

| Coordinate | Declared | Resolved | Classification | Report |
|---|---|---|---|---|
| `net.zetetic:sqlcipher-android` | `4.6.1` (`android/app/build.gradle:185`) | `4.6.1` | direct; constraint also shown as `4.6.1 -> 4.6.1 (c)` | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-sqlcipher-android.txt` |

### Group: Room

| Coordinate | Declared | Resolved | Classification | Report |
|---|---|---|---|---|
| `androidx.room:room-runtime`, `room-ktx`, `room-testing` | `2.6.1` (`android/app/build.gradle:181-183,228,242`) | `2.6.1` | direct; atomic-group constraints retained at `2.6.1` | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-androidx.room.txt` |
| `androidx.room:room-compiler` | `2.6.1` (`android/app/build.gradle:184`) | not captured | coverage gap: declared as a `ksp` processor; processor configurations are not captured in the four archived reports | coverage gap: absent from the four archived reports |

Coverage gap: `androidx.room:room-compiler` is declared at `android/app/build.gradle:184` as `ksp "androidx.room:room-compiler:$room_version"`, but it is absent from all four archived reports (`pulseDebugCompileClasspath`, `pulseDebugRuntimeClasspath`, `pulseDebugUnitTestCompileClasspath`, `pulseDebugAndroidTestCompileClasspath`) because processor configurations are not captured. Its resolved version is therefore not verified by the archived reports.

### Group: SQLite

| Coordinate | Declared | Resolved | Classification | Report |
|---|---|---|---|---|
| `androidx.sqlite:sqlite` | `2.4.0` (`android/app/build.gradle:186`) | `2.4.0` (`sqlite-framework:2.4.0`) | direct; transitive request `2.3.0 -> 2.4.0` | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-androidx.sqlite.txt` |

### Group: Kotlin

| Coordinate | Declared | Resolved | Classification | Report |
|---|---|---|---|---|
| `org.jetbrains.kotlin:kotlin-gradle-plugin` | `1.9.24` (`android/build.gradle:19`) | `1.9.24` | direct buildscript plugin | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/pulseDebugCompileClasspath.txt` |
| `org.jetbrains.kotlin:kotlin-stdlib` | transitive | `1.9.24` | upgraded requests including `1.9.10`, `1.9.21`, `1.8.22 -> 1.9.24` | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-kotlin-stdlib.txt` |
| `org.jetbrains.kotlin:kotlin-stdlib-jdk7` | transitive | `1.9.10` | constrained; requests `1.8.0` and `1.8.22 -> 1.9.10 (c)` | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-kotlin-stdlib.txt` |
| `org.jetbrains.kotlin:kotlin-stdlib-jdk8` | transitive | `1.9.10` | constrained; requests `1.8.0` and `1.8.22 -> 1.9.10 (c)` | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-kotlin-stdlib.txt` |

### Group: Koin

| Coordinate | Declared | Resolved | Classification | Report |
|---|---|---|---|---|
| `io.insert-koin:koin-android`, `koin-androidx-compose` | `3.5.6` (`android/app/build.gradle:155,158-159`) | `3.5.6` | direct | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-io.insert-koin.txt` |

### Group: WorkManager

| Coordinate | Declared | Resolved | Classification | Report |
|---|---|---|---|---|
| `androidx.work:work-runtime-ktx` | `2.9.1` (`android/app/build.gradle:208-209`) | `2.9.1` | direct; transitive requests retained at selected version | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-androidx.work.txt` |

### Group: Compose

| Coordinate | Declared | Resolved | Classification | Report |
|---|---|---|---|---|
| `androidx.compose:compose-bom` | `2024.09.00` (`android/app/build.gradle:189-191`) | `2024.09.00` | direct platform/BOM | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-androidx.compose.txt` |
| Compose modules | versionless under BOM | `1.7.0` / `1.3.0` examples | platform/BOM-managed; transitive requests may differ | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-androidx.compose.txt` |

### Group: Test libraries

| Coordinate | Declared | Resolved | Classification | Report |
|---|---|---|---|---|
| `junit:junit` | `4.13.2` (`android/app/build.gradle:217`) | `4.13.2` | direct; constraint `4.13.2 -> 4.13.2 (c)` | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/dependencyInsight-junit.txt` |
| `org.robolectric:robolectric` | `4.13` (`android/app/build.gradle:245`) | `4.13` | direct; full report contains `org.robolectric:junit:4.13` | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/pulseDebugUnitTestCompileClasspath.txt` |
| `org.mockito:mockito-core`, `mockito-kotlin` | `5.11.0`, `5.3.1` (`android/app/build.gradle:218-219`) | `5.11.0`, `5.3.1` | direct; report-backed, no substitution identified; no separate insight file | `evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/pulseDebugUnitTestCompileClasspath.txt` |

## Substitutions, local inputs, repositories

`substitutions.txt` and `local-inputs.txt` were reviewed separately. The local input list contains the Gradle wrapper JAR and the app's `libs` file-tree input; no unversioned local JAR was identified as reaching a shipped dependency coordinate in the archived reports. Repository declarations are recorded in `repositories.txt`. No unreviewed dependency substitution was found in the captured shipped debug reports.

## A1 lineage note and limitations

The declared baseline is the `afaa165` source snapshot; the official Gradle wrapper JAR replacement is at `946b6a1`; the archived reports are captured at `5e87663`. The reports cover the four captured configurations only. They do not cover the two owner-excluded test runtime configurations, the release variant, or the `ksp` processor configuration for `room-compiler`. NV-001 therefore remains open pending owner review and confirmation; this artifact does not authorize a dependency edit.

## Test baseline and non-authoritative result provenance

The authoritative baseline is 166 JVM unit tests on JDK 17 / x86_64 CI. A separate 138-test / 33-failure result was recorded from branch `consumer-v1` at `27dc736`, task `:app:testPulseDebugUnitTest`, architecture `aarch64`, JDK `21.0.13.1`. That result is non-authoritative, and its result files are not in this repository.

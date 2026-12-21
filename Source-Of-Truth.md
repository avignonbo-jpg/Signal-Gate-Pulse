# SignalGate Pulse --- Source of Truth

**Audit mode:** READ-ONLY. **Repository root file contents:** excluded
from inspection. **Snapshot:** `test/sqlcipher-4.6.1-candidate` at
`afaa165a20bdcf12f17cfea16ba3fdb9613967ad`. **Inspection date:**
2026-12-09.

> Verification statuses used: `VERIFIED-BY-CODE`, `VERIFIED-BY-TEST`,
> `OBSERVED-IN-AUDIT` (observed during the audit run or supplied with the archive;
> not provable from repository files), `CLAIMED-IN-DOC-ONLY`, `UNVERIFIED`. Unknown items are explicitly
> marked `NOT VERIFIED`. This document records the inspected snapshot;
> it does not modify the repository.

> **SNAPSHOT NOTICE.** Every fact in sections S1 to S16 is as of commit
> `afaa165a20bdcf12f17cfea16ba3fdb9613967ad` on `test/sqlcipher-4.6.1-candidate`
> (inspected 2026-12-09). It does not update itself. Work done after that commit is
> recorded only in the append-only section "Changes since snapshot" at the end of
> this file, one row per `PROJECT_LEDGER.md` entry. Where a row there conflicts with
> an S-section, the row is newer. Corrections applied on adoption (2026-12): K-060 and
> K-102 package cells, the K-039 row, and the S1-001, S1-005 and S1-015 status cells.

## Table of contents

1.  [S1 Project snapshot](#s1-s1-project-snapshot)
2.  [S2 Kotlin inventory](#s2-s2-kotlin-inventory)
3.  [S3 Dependencies and plugins](#s3-s3-dependencies-and-plugins)
4.  [S4 Workflows](#s4-s4-workflows)
5.  [S5 Navigation](#s5-s5-navigation)
6.  [S6 Manifest](#s6-s6-manifest)
7.  [S7 DI and Room](#s7-s7-di-and-room)
8.  [S8 Source lifecycle matrix](#s8-s8-source-lifecycle-matrix)
9.  [S9 Screening pipeline](#s9-s9-screening-pipeline)
10. [S10 Workers, notifications and
    settings](#s10-s10-workers-notifications-and-settings)
11. [S11 Security surface
    inventory](#s11-s11-security-surface-inventory)
12. [S12 Tests](#s12-s12-tests)
13. [S13 Dead code and markers](#s13-s13-dead-code-and-markers)
14. [S14 Documentation/comment
    discrepancies](#s14-s14-documentationcomment-discrepancies)
15. [S15 Documentation inventory](#s15-s15-documentation-inventory)
16. [S16 Not Verified](#s16-s16-not-verified)

## S1 Project snapshot

  ---------------------------------------------------------------------------------------------------------------------------------------------
  ID       Field          Recorded value                             Status             Evidence
  -------- -------------- ------------------------------------------ ------------------ -------------------------------------------------------
  S1-001   Repository     avignonbo-jpg/Signal-Gate-Pulse            OBSERVED-IN-AUDIT  Uploaded archive origin; GitHub commit record

  S1-002   Branch         test/sqlcipher-4.6.1-candidate             VERIFIED-BY-CODE   Termux `git branch --show-current` output

  S1-003   Commit         afaa165a20bdcf12f17cfea16ba3fdb9613967ad   VERIFIED-BY-CODE   Termux `git rev-parse HEAD`; GitHub commit record

  S1-004   Commit         2026-12-02T16:57:34Z                       VERIFIED-BY-CODE   GitHub commit metadata for
           timestamp                                                                    afaa165a20bdcf12f17cfea16ba3fdb9613967ad

  S1-005   Working tree   Clean; `git status --short` emitted no     OBSERVED-IN-AUDIT  Termux command output supplied with archive
           before archive entries                                                       

  S1-006   Archive scope  191 nested files inspected; 16 root-level  VERIFIED-BY-CODE   `find . -type f | sort` against extracted nested
                          files excluded from content inspection                        archive; ZIP directory listing

  S1-007   Gradle project Android project directory `android/`;      VERIFIED-BY-CODE   `android/settings.gradle:1-5`
                          `settings.gradle` includes `:app`                             

  S1-008   Modules        `:app` (one included Gradle subproject)    VERIFIED-BY-CODE   `android/settings.gradle:5`

  S1-009   Gradle         8.9 (`gradle-wrapper.properties`);         VERIFIED-BY-CODE   `android/gradle/wrapper/gradle-wrapper.properties:3`;
           distribution   execution unavailable in this audit                           local bootstrap attempt
                          environment                                                   

  S1-010   Android Gradle 8.7.0                                      VERIFIED-BY-CODE   `android/build.gradle:17`
           Plugin                                                                       

  S1-011   Kotlin Gradle  1.9.24                                     VERIFIED-BY-CODE   `android/build.gradle:8,18`
           plugin                                                                       

  S1-012   KSP plugin     1.9.24-1.0.20                              VERIFIED-BY-CODE   `android/build.gradle:9,19`

  S1-013   KAPT           ABSENT in inspected Android build files    VERIFIED-BY-CODE   `grep -RInE 'kapt' android` produced no matches

  S1-014   Compose        1.5.14                                     VERIFIED-BY-CODE   `android/app/build.gradle:37-39`
           compiler                                                                     
           extension                                                                    

  S1-015   JDK in audit   OpenJDK 21.0.12.1                          OBSERVED-IN-AUDIT  `java -version`
           runtime                                                                      

  S1-016   JDK in CI      JDK 17 setup step                          VERIFIED-BY-CODE   `.github/workflows/pulse-ci.yml:24-29`; GitHub run step
                                                                                        3

  S1-017   compileSdk     35 (root-project property in               VERIFIED-BY-CODE   `android/build.gradle:5-9`;
                          android/build.gradle)                                         `android/app/build.gradle:8`

  S1-018   targetSdk      35                                         VERIFIED-BY-CODE   `android/build.gradle:6`; `android/app/build.gradle:14`

  S1-019   minSdk         29                                         VERIFIED-BY-CODE   `android/build.gradle:7`; `android/app/build.gradle:13`

  S1-020   Build tools    35.0.0                                     VERIFIED-BY-CODE   `android/build.gradle:8`; `android/app/build.gradle:9`

  S1-021   Namespace      com.signalgate.pulse                       VERIFIED-BY-CODE   `android/app/build.gradle:7`

  S1-022   Application ID defaultConfig `com.signalgate.multipoint`; VERIFIED-BY-CODE   `android/app/build.gradle:11-14,125-129`
                          `pulse` flavor overrides to                                   
                          `com.signalgate.multipoint.pulse`                             

  S1-023   Flavor         `version`                                  VERIFIED-BY-CODE   `android/app/build.gradle:123-129`
           dimensions                                                                   

  S1-024   Product        `pulse`                                    VERIFIED-BY-CODE   `android/app/build.gradle:125-129`
           flavors                                                                      

  S1-025   Build types    `debug`, `release`                         VERIFIED-BY-CODE   `android/app/build.gradle:85-94`

  S1-026   Debug flags    `debuggable true`; debug signing config    VERIFIED-BY-CODE   `android/app/build.gradle:85-88`

  S1-027   Release        `minifyEnabled true`;                      VERIFIED-BY-CODE   `android/app/build.gradle:89-93`
           shrinking      `shrinkResources true`                                        

  S1-028   R8/ProGuard    Default `proguard-android.txt` plus        VERIFIED-BY-CODE   `android/app/build.gradle:91-93`;
                          `android/app/proguard-rules.pro`                              `android/app/proguard-rules.pro`

  S1-029   Gradle command NOT VERIFIED: `./gradlew --version`        UNVERIFIED         Audit command output
           version output returned permission denied; Python                            
                          bootstrap attempted Gradle download and                       
                          DNS resolution failed                                         
  ---------------------------------------------------------------------------------------------------------------------------------------------

**Command --- included modules:**
`grep -n '^include' android/settings.gradle` Coverage: 1 listed / 1
found by command.

**Command --- Android build configuration files:**
`find android -maxdepth 3 -type f \( -name 'build.gradle' -o -name 'settings.gradle' -o -name 'gradle-wrapper.properties' \) | sort`
Coverage: 4 listed / 4 found by command.

## S2 Kotlin inventory

The purpose column uses the first descriptive KDoc line when present;
otherwise it is marked `(inferred)`. Main type is the first principal
top-level class/interface/object, or the first top-level
function/property for files without such a type. Evidence gives the
package/declaration line.

**Command:** `find android/app/src -type f -name '*.kt' | sort`

  -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID      File                                                                                                                    Package                                        Main type                                           One-sentence purpose                  Contract layer Status             Evidence
  ------- ----------------------------------------------------------------------------------------------------------------------- ---------------------------------------------- --------------------------------------------------- ------------------------------------- -------------- ------------------ --------------------------------------------------------------------------------------------------------------------------
  K-001   `android/app/src/androidTest/kotlin/com/signalgate/pulse/DrawerNavigationBackStackTest.kt`                              `com.signalgate.pulse`                         `DrawerNavigationBackStackTest`                     (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/DrawerNavigationBackStackTest.kt:18`

  K-002   `android/app/src/androidTest/kotlin/com/signalgate/pulse/GrayZoneReviewabilityTest.kt`                                  `com.signalgate.pulse`                         `GrayZoneReviewabilityTest`                         (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/GrayZoneReviewabilityTest.kt:45`

  K-003   `android/app/src/androidTest/kotlin/com/signalgate/pulse/StartupTimingTest.kt`                                          `com.signalgate.pulse`                         `StartupTimingTest`                                 Regression guard for the              test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/StartupTimingTest.kt:29`
                                                                                                                                                                                                                                     MainApplication.onCreate()                                              
                                                                                                                                                                                                                                     runBlocking DB-init cold                                                

  K-004   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/MigrationTest.kt`                                     `com.signalgate.pulse.database`                `MigrationTest`                                     MigrationTest --- validates Room      test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/MigrationTest.kt:40`
                                                                                                                                                                                                                                     schema migrations with                                                  
                                                                                                                                                                                                                                     MigrationTestHelper.                                                    

  K-005   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/SourceDeletionCascadeTest.kt`                         `com.signalgate.pulse.database`                `SourceDeletionCascadeTest`                         SourceDeletionCascadeTest ---         test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/SourceDeletionCascadeTest.kt:41`
                                                                                                                                                                                                                                     confirms the FK CASCADE declared on                                     

  K-006   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/SqlCipherInstrumentedTest.kt`                         `com.signalgate.pulse.database`                `SqlCipherInstrumentedTest`                         Exercises the actual SQLCipher-backed test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/SqlCipherInstrumentedTest.kt:31`
                                                                                                                                                                                                                                     Room open-helper path used by                                           

  K-007   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/repositories/BloomAuthoritativeDecisionTest.kt`       `com.signalgate.pulse.database.repositories`   `BloomAuthoritativeDecisionTest`                    (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/repositories/BloomAuthoritativeDecisionTest.kt:50`

  K-008   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/repositories/BloomPostCommitOrderingTest.kt`          `com.signalgate.pulse.database.repositories`   `BloomPostCommitOrderingTest`                       Verifies the write-side INV-001       test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/repositories/BloomPostCommitOrderingTest.kt:23`
                                                                                                                                                                                                                                     boundary: Room is authoritative and                                     
                                                                                                                                                                                                                                     Bloom is                                                                

  K-009   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/repositories/DecisionMatrixRepositoryTest.kt`         `com.signalgate.pulse.database.repositories`   `DecisionMatrixRepositoryTest`                      Phase 1.1 repository decision-matrix  test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/repositories/DecisionMatrixRepositoryTest.kt:25`
                                                                                                                                                                                                                                     coverage.                                                               

  K-010   `android/app/src/androidTest/kotlin/com/signalgate/pulse/logic/SourceActivationTransactionTest.kt`                      `com.signalgate.pulse.logic`                   `SourceActivationTransactionTest`                   Phase 0.4 / INV-002 regression        test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/logic/SourceActivationTransactionTest.kt:35`
                                                                                                                                                                                                                                     coverage.                                                               

  K-011   `android/app/src/androidTest/kotlin/com/signalgate/pulse/security/SecurityUtilsInstrumentedTest.kt`                     `com.signalgate.pulse.security`                `SecurityUtilsInstrumentedTest`                     (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/security/SecurityUtilsInstrumentedTest.kt:44`

  K-012   `android/app/src/main/java/com/signalgate/pulse/CallActionReceiver.kt`                                                  `com.signalgate.pulse`                         `CallActionReceiver`                                Handles notification action buttons   platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/CallActionReceiver.kt:40`
                                                                                                                                                                                                                                     fired from CallScreeningService's                                       

  K-013   `android/app/src/main/java/com/signalgate/pulse/CallInfo.kt`                                                            `com.signalgate.pulse`                         `CallTier`                                          CallTier represents which tier of the presentation   VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/CallInfo.kt:28`
                                                                                                                                                                                                                                     call handling architecture matched                                      

  K-014   `android/app/src/main/java/com/signalgate/pulse/MainActivity.kt`                                                        `com.signalgate.pulse`                         `MainActivity`                                      (inferred)                            platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/MainActivity.kt:22`

  K-015   `android/app/src/main/java/com/signalgate/pulse/MainApplication.kt`                                                     `com.signalgate.pulse`                         `MainApplication`                                   (inferred)                            platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/MainApplication.kt:91`

  K-016   `android/app/src/main/java/com/signalgate/pulse/PhoneStateReceiver.kt`                                                  `com.signalgate.pulse`                         `PhoneStateReceiver`                                PhoneStateReceiver --- INTENTIONALLY  platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/PhoneStateReceiver.kt:37`
                                                                                                                                                                                                                                     INERT (2026-06).                                                        

  K-017   `android/app/src/main/java/com/signalgate/pulse/SignalGateCallScreeningService.kt`                                      `com.signalgate.pulse`                         `SignalGateCallScreeningService`                    (inferred)                            platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/SignalGateCallScreeningService.kt:38`

  K-018   `android/app/src/main/java/com/signalgate/pulse/StartupDiagnostics.kt`                                                  `com.signalgate.pulse`                         `StartupDiagnostics`                                Debug startup timeline markers for    platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/StartupDiagnostics.kt:14`
                                                                                                                                                                                                                                     real-device cold-process diagnosis.                                     

  K-019   `android/app/src/main/java/com/signalgate/pulse/TelecomRoleDiagnostics.kt`                                              `com.signalgate.pulse`                         `TelecomRoleDiagnostics`                            Read-only diagnostics for Android     platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/TelecomRoleDiagnostics.kt:17`
                                                                                                                                                                                                                                     Telecom role selection.                                                 

  K-020   `android/app/src/main/java/com/signalgate/pulse/data/models/BenchmarkResult.kt`                                         `com.signalgate.pulse.data.models`             `BenchmarkResult`                                   (inferred)                            data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/models/BenchmarkResult.kt:3`

  K-021   `android/app/src/main/java/com/signalgate/pulse/data/models/CallLogItem.kt`                                             `com.signalgate.pulse.data.models`             `CallType`                                          (inferred)                            data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/models/CallLogItem.kt:3`

  K-022   `android/app/src/main/java/com/signalgate/pulse/data/models/PermissionStatus.kt`                                        `com.signalgate.pulse.data.models`             `PermissionStatus`                                  (inferred)                            data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/models/PermissionStatus.kt:3`

  K-023   `android/app/src/main/java/com/signalgate/pulse/data/models/ThreatSource.kt`                                            `com.signalgate.pulse.data.models`             `SourceStatus`                                      (inferred)                            data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/models/ThreatSource.kt:3`

  K-024   `android/app/src/main/java/com/signalgate/pulse/data/repositories/ContactsRepository.kt`                                `com.signalgate.pulse.data.repositories`       `ContactsRepository`                                Repository boundary for the platform  data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/repositories/ContactsRepository.kt:15`
                                                                                                                                                                                                                                     ContactsProvider.                                                       

  K-025   `android/app/src/main/java/com/signalgate/pulse/data/security/ArtifactAuthenticityVerifier.kt`                          `com.signalgate.pulse.data.security`           `ArtifactAuthenticityVerifier`                      Verifies a detached ECDSA P-256       platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/security/ArtifactAuthenticityVerifier.kt:20`
                                                                                                                                                                                                                                     signature over externally sourced                                       
                                                                                                                                                                                                                                     security                                                                

  K-026   `android/app/src/main/java/com/signalgate/pulse/data/security/BloomFilterEngine.kt`                                     `com.signalgate.pulse.data.security`           `BloomFilterEngine`                                 (inferred)                            platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/security/BloomFilterEngine.kt:5`

  K-027   `android/app/src/main/java/com/signalgate/pulse/data/security/PrecedenceEngine.kt`                                      `com.signalgate.pulse.data.security`           `PrecedenceEngine`                                  Evaluates incoming phone threat       platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/security/PrecedenceEngine.kt:5`
                                                                                                                                                                                                                                     matrices. Implements the absolute                                       
                                                                                                                                                                                                                                     rule:                                                                   

  K-028   `android/app/src/main/java/com/signalgate/pulse/data/security/SanitizationEngine.kt`                                    `com.signalgate.pulse.data.security`           `SanitizationEngine`                                Sanitizes raw incoming phone string   platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/security/SanitizationEngine.kt:3`
                                                                                                                                                                                                                                     data to strip out SQL injection                                         
                                                                                                                                                                                                                                     fragments or malformed buffer blocks.                                   

  K-029   `android/app/src/main/java/com/signalgate/pulse/data/security/SecureCsvParser.kt`                                       `com.signalgate.pulse.data.security`           `SecureCsvParser`                                   Streams incoming large target         platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/security/SecureCsvParser.kt:7`
                                                                                                                                                                                                                                     datasets line-by-line without                                           
                                                                                                                                                                                                                                     overloading the JVM heap.                                               

  K-030   `android/app/src/main/java/com/signalgate/pulse/data/security/SnapshotSanityValidator.kt`                               `com.signalgate.pulse.data.security`           `SnapshotSanityValidator`                           Validates a fully parsed source       platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/security/SnapshotSanityValidator.kt:10`
                                                                                                                                                                                                                                     candidate before application-level                                      
                                                                                                                                                                                                                                     snapshot                                                                

  K-031   `android/app/src/main/java/com/signalgate/pulse/data/security/SourceAuthenticityTrustAnchor.kt`                         `com.signalgate.pulse.data.security`           `SourceAuthenticityTrustAnchor`                     Public trust anchor for the           platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/security/SourceAuthenticityTrustAnchor.kt:9`
                                                                                                                                                                                                                                     FTC-via-owned-mirror source only.                                       

  K-032   `android/app/src/main/java/com/signalgate/pulse/data/security/SourceRecordValidator.kt`                                 `com.signalgate.pulse.data.security`           `SourceRecordValidator`                             Validates and canonicalizes one       platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/data/security/SourceRecordValidator.kt:11`
                                                                                                                                                                                                                                     externally supplied source record.                                      

  K-033   `android/app/src/main/java/com/signalgate/pulse/database/DatabaseInitializer.kt`                                        `com.signalgate.pulse.database`                `DatabaseInitializer`                               Idempotent first-install seeding for  data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/DatabaseInitializer.kt:16`
                                                                                                                                                                                                                                     required SourceEntity rows.                                             

  K-034   `android/app/src/main/java/com/signalgate/pulse/database/SecureDatabase.kt`                                             `com.signalgate.pulse.database`                `SecureDatabase`                                    (inferred)                            data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/SecureDatabase.kt:14`

  K-035   `android/app/src/main/java/com/signalgate/pulse/database/SignalGateDatabase.kt`                                         `com.signalgate.pulse.database`                `SignalGateDatabase`                                (inferred)                            data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/SignalGateDatabase.kt:54`

  K-036   `android/app/src/main/java/com/signalgate/pulse/database/daos/DatabaseDAOs.kt`                                          `com.signalgate.pulse.database.daos`           `SourceDao`                                         DAO for SourceEntity operations.      data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/daos/DatabaseDAOs.kt:21`

  K-037   `android/app/src/main/java/com/signalgate/pulse/database/entities/DatabaseEntities.kt`                                  `com.signalgate.pulse.database.entities`       `SourceType`                                        Source types with application-level   data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/entities/DatabaseEntities.kt:15`
                                                                                                                                                                                                                                     lifecycle semantics.                                                    

  K-038   `android/app/src/main/java/com/signalgate/pulse/database/repositories/BlocklistRepository.kt`                           `com.signalgate.pulse.database.repositories`   `BlocklistRepository`                               BlocklistRepository --- DEPRECATED,   data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/repositories/BlocklistRepository.kt:26`
                                                                                                                                                                                                                                     PENDING MIGRATION.                                                      

  K-039   `android/app/src/main/java/com/signalgate/pulse/database/repositories/CallLogRepository.kt`                             `com.signalgate.pulse.database.repositories`   `CallLogRepository`                                 Security-related audit note: this is  data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/repositories/CallLogRepository.kt:8`
                                                                                                                                                                                                                                     the write chokepoint for                                              
                                                                                                                                                                                                                                     CallLogEntry,                                                           

  K-040   `android/app/src/main/java/com/signalgate/pulse/database/repositories/DataSourceRepository.kt`                          `com.signalgate.pulse.database.repositories`   `DataSourceRepository`                              (inferred)                            data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/repositories/DataSourceRepository.kt:66`

  K-041   `android/app/src/main/java/com/signalgate/pulse/database/repositories/PendingCardRepository.kt`                         `com.signalgate.pulse.database.repositories`   `PendingCardRepository`                             PendingCardRepository (Phase 1.4) --- data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/repositories/PendingCardRepository.kt:12`
                                                                                                                                                                                                                                     Clean repository wrapper per §5.5.                                      

  K-042   `android/app/src/main/java/com/signalgate/pulse/database/repositories/SettingKeys.kt`                                   `com.signalgate.pulse.database.repositories`   `SettingKeys`                                       SettingKeys --- centralizes the       data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/repositories/SettingKeys.kt:28`
                                                                                                                                                                                                                                     SettingEntry key strings for values                                     
                                                                                                                                                                                                                                     migrated                                                                

  K-043   `android/app/src/main/java/com/signalgate/pulse/database/repositories/SettingRepository.kt`                             `com.signalgate.pulse.database.repositories`   `SettingRepository`                                 SettingRepository --- thin repository data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/repositories/SettingRepository.kt:16`
                                                                                                                                                                                                                                     wrapper over SettingDao (Contract                                       
                                                                                                                                                                                                                                     §5.5).                                                                  

  K-044   `android/app/src/main/java/com/signalgate/pulse/database/repositories/SyncHistoryRepository.kt`                         `com.signalgate.pulse.database.repositories`   `SyncHistoryRepository`                             SyncHistoryRepository wraps           data           VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/database/repositories/SyncHistoryRepository.kt:10`
                                                                                                                                                                                                                                     \[SyncHistoryDao\] and provides the                                     
                                                                                                                                                                                                                                     production data path                                                    

  K-045   `android/app/src/main/java/com/signalgate/pulse/di/AppModule.kt`                                                        `com.signalgate.pulse.di`                      `databaseModule`                                    (inferred)                            di             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/di/AppModule.kt:82`

  K-046   `android/app/src/main/java/com/signalgate/pulse/di/KoinWorkerFactory.kt`                                                `com.signalgate.pulse.di`                      `KoinWorkerFactory`                                 KoinWorkerFactory allows WorkManager  di             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/di/KoinWorkerFactory.kt:15`
                                                                                                                                                                                                                                     to create worker instances using                                        
                                                                                                                                                                                                                                     Koin's                                                                  

  K-047   `android/app/src/main/java/com/signalgate/pulse/diagnostics/AppDiagnosticsTree.kt`                                      `com.signalgate.pulse.diagnostics`             `AppLogEntry`                                       One Timber event held in the          presentation   VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/diagnostics/AppDiagnosticsTree.kt:18`
                                                                                                                                                                                                                                     debug-only in-app log buffer.                                           

  K-048   `android/app/src/main/java/com/signalgate/pulse/logic/CallRiskEvaluator.kt`                                             `com.signalgate.pulse.logic`                   `CallRiskEvaluator`                                 CallRiskEvaluator computes a          domain         VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/logic/CallRiskEvaluator.kt:29`
                                                                                                                                                                                                                                     composite risk score for an incoming                                    
                                                                                                                                                                                                                                     call.                                                                   

  K-049   `android/app/src/main/java/com/signalgate/pulse/logic/CallScreeningEngine.kt`                                           `com.signalgate.pulse.logic`                   `CallScreeningEngine`                               (inferred)                            domain         VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/logic/CallScreeningEngine.kt:45`

  K-050   `android/app/src/main/java/com/signalgate/pulse/logic/DataSyncEngine.kt`                                                `com.signalgate.pulse.logic`                   `DataSyncEngine`                                    (inferred)                            domain         VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/logic/DataSyncEngine.kt:73`

  K-051   `android/app/src/main/java/com/signalgate/pulse/logic/ReliableSourceManager.kt`                                         `com.signalgate.pulse.logic`                   `ReliableSourceManager`                             (inferred)                            domain         VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/logic/ReliableSourceManager.kt:81`

  K-052   `android/app/src/main/java/com/signalgate/pulse/logic/ScreeningAction.kt`                                               `com.signalgate.pulse.logic`                   `ScreeningAction`                                   ScreeningAction is the domain-level   domain         VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/logic/ScreeningAction.kt:28`
                                                                                                                                                                                                                                     outcome of                                                              
                                                                                                                                                                                                                                     \[CallScreeningEngine.screenCall\],                                     

  K-053   `android/app/src/main/java/com/signalgate/pulse/logic/ScreeningDecision.kt`                                             `com.signalgate.pulse.logic`                   `NotificationPolicy`                                Policy-semantic notification          domain         VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/logic/ScreeningDecision.kt:11`
                                                                                                                                                                                                                                     consequence. This names what the                                        
                                                                                                                                                                                                                                     decision calls                                                          

  K-054   `android/app/src/main/java/com/signalgate/pulse/logic/SecurityRuleRepository.kt`                                        `com.signalgate.pulse.logic`                   `SecurityRuleRepository`                            (inferred)                            domain         VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/logic/SecurityRuleRepository.kt:48`

  K-055   `android/app/src/main/java/com/signalgate/pulse/logic/SourceLifecycleState.kt`                                          `com.signalgate.pulse.logic`                   `SourceLifecycleState`                              Persisted lifecycle states for        domain         VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/logic/SourceLifecycleState.kt:10`
                                                                                                                                                                                                                                     externally managed security-data                                        
                                                                                                                                                                                                                                     sources.                                                                

  K-056   `android/app/src/main/java/com/signalgate/pulse/logic/SourceSyncUseCase.kt`                                             `com.signalgate.pulse.logic`                   `SourceSyncUseCase`                                 Phase 0.4 application boundary for    domain         VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/logic/SourceSyncUseCase.kt:15`
                                                                                                                                                                                                                                     source synchronization.                                                 

  K-057   `android/app/src/main/java/com/signalgate/pulse/security/DatabaseResetEvent.kt`                                         `com.signalgate.pulse.security`                `DatabaseResetEvent`                                Signals to the UI layer that the      platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/security/DatabaseResetEvent.kt:16`
                                                                                                                                                                                                                                     local database was just reset because                                   
                                                                                                                                                                                                                                     the                                                                     

  K-058   `android/app/src/main/java/com/signalgate/pulse/security/KeystoreInvalidatedException.kt`                               `com.signalgate.pulse.security`                `KeystoreInvalidatedException`                      Thrown when a wrapped database        platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/security/KeystoreInvalidatedException.kt:14`
                                                                                                                                                                                                                                     passphrase exists in                                                    
                                                                                                                                                                                                                                     SharedPreferences but cannot                                            

  K-059   `android/app/src/main/java/com/signalgate/pulse/security/SecurityUtils.kt`                                              `com.signalgate.pulse.security`                `SecurityUtils`                                     (inferred)                            platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/security/SecurityUtils.kt:20`

  K-060   `android/app/src/main/java/com/signalgate/pulse/ui/BlockedNumbersViewModel.kt`                                          `com.signalgate.pulse.ui`                      `BlockedNumbersViewModel`                           BlockedNumbersViewModel --- backs     ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/BlockedNumbersViewModel.kt:29`
                                                                                                                                                                                                                                     BlockAllowListScreen (Phase 4.2).                                       

  K-061   `android/app/src/main/java/com/signalgate/pulse/ui/RecentCallsViewModel.kt`                                             `com.signalgate.pulse.ui`                      `RecentCallsViewModel`                              Uses \[CallLogRepository\] and        ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/RecentCallsViewModel.kt:25`
                                                                                                                                                                                                                                     \[DataSourceRepository\] as the                                         
                                                                                                                                                                                                                                     production data path.                                                   

  K-062   `android/app/src/main/java/com/signalgate/pulse/ui/components/AdvancedGlassCard.kt`                                     `com.signalgate.pulse.ui.components`           `AdvancedGlassCard`                                 (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/components/AdvancedGlassCard.kt:17`

  K-063   `android/app/src/main/java/com/signalgate/pulse/ui/components/GlassCard.kt`                                             `com.signalgate.pulse.ui.components`           `GlassCard`                                         (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/components/GlassCard.kt:18`

  K-064   `android/app/src/main/java/com/signalgate/pulse/ui/components/GlassmorphicCard.kt`                                      `com.signalgate.pulse.ui.components`           `GlassmorphicCard`                                  (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/components/GlassmorphicCard.kt:17`

  K-065   `android/app/src/main/java/com/signalgate/pulse/ui/components/GlassmorphicDrawerContent.kt`                             `com.signalgate.pulse.ui.components`           `GlassmorphicDrawerContent`                         (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/components/GlassmorphicDrawerContent.kt:21`

  K-066   `android/app/src/main/java/com/signalgate/pulse/ui/components/NeonButton.kt`                                            `com.signalgate.pulse.ui.components`           `NeonButtonStyle`                                   (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/components/NeonButton.kt:17`

  K-067   `android/app/src/main/java/com/signalgate/pulse/ui/components/ShieldStatusGlow.kt`                                      `com.signalgate.pulse.ui.components`           `ShieldStatusGlow`                                  (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/components/ShieldStatusGlow.kt:20`

  K-068   `android/app/src/main/java/com/signalgate/pulse/ui/components/SourceIcon.kt`                                            `com.signalgate.pulse.ui.components`           `SourceIcon`                                        (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/components/SourceIcon.kt:19`

  K-069   `android/app/src/main/java/com/signalgate/pulse/ui/dashboard/DashboardViewModel.kt`                                     `com.signalgate.pulse.ui.dashboard`            `DashboardViewModel`                                DashboardViewModel --- Main dashboard ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/dashboard/DashboardViewModel.kt:32`
                                                                                                                                                                                                                                     state management.                                                       

  K-070   `android/app/src/main/java/com/signalgate/pulse/ui/digest/DigestScreen.kt`                                              `com.signalgate.pulse.ui.digest`               `DigestScreen`                                      (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/digest/DigestScreen.kt:47`

  K-071   `android/app/src/main/java/com/signalgate/pulse/ui/digest/PendingCardViewModel.kt`                                      `com.signalgate.pulse.ui.digest`               `PendingCardViewModel`                              ViewModel backing Screen.Digest ---   ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/digest/PendingCardViewModel.kt:31`
                                                                                                                                                                                                                                     the blocked call review queue.                                          

  K-072   `android/app/src/main/java/com/signalgate/pulse/ui/navigation/NavGraph.kt`                                              `com.signalgate.pulse.ui.navigation`           `initialRouteFor`                                   Resolves the app's first visible      ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/navigation/NavGraph.kt:35`
                                                                                                                                                                                                                                     destination only after persistent                                       
                                                                                                                                                                                                                                     completion                                                              

  K-073   `android/app/src/main/java/com/signalgate/pulse/ui/navigation/Screen.kt`                                                `com.signalgate.pulse.ui.navigation`           `Screen`                                            Blocked call digest --- swipeable     ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/navigation/Screen.kt:8`
                                                                                                                                                                                                                                     card list backed by PendingCardEntity                                   
                                                                                                                                                                                                                                     queue.                                                                  

  K-074   `android/app/src/main/java/com/signalgate/pulse/ui/notifications/NotificationChannelManager.kt`                         `com.signalgate.pulse.ui.notifications`        `NotificationChannelManager`                        NotificationChannelManager --- Phase  ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/notifications/NotificationChannelManager.kt:25`
                                                                                                                                                                                                                                     4.8.                                                                    

  K-075   `android/app/src/main/java/com/signalgate/pulse/ui/notifications/PulseHapticsController.kt`                             `com.signalgate.pulse.ui.notifications`        `PulseHapticsController`                            Phase 2.1 --- sole haptic dispatcher  ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/notifications/PulseHapticsController.kt:40`
                                                                                                                                                                                                                                     for screening decisions.                                                

  K-076   `android/app/src/main/java/com/signalgate/pulse/ui/notifications/PulseTriggerLimiter.kt`                                `com.signalgate.pulse.ui.notifications`        `PulseTriggerLimiter`                               (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/notifications/PulseTriggerLimiter.kt:43`

  K-077   `android/app/src/main/java/com/signalgate/pulse/ui/notifications/PulseVibration.kt`                                     `com.signalgate.pulse.ui.notifications`        `PulseVibration`                                    Vibration pattern definitions for     ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/notifications/PulseVibration.kt:29`
                                                                                                                                                                                                                                     Phase 2.1.                                                              

  K-078   `android/app/src/main/java/com/signalgate/pulse/ui/onboarding/OnboardingViewModel.kt`                                   `com.signalgate.pulse.ui.onboarding`           `PermissionItem`                                    (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/onboarding/OnboardingViewModel.kt:27`

  K-079   `android/app/src/main/java/com/signalgate/pulse/ui/onboarding/OnboardingWizardScreen.kt`                                `com.signalgate.pulse.ui.onboarding`           `CompletionAction`                                  (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/onboarding/OnboardingWizardScreen.kt:1287`

  K-080   `android/app/src/main/java/com/signalgate/pulse/ui/screens/BlockAllowListScreen.kt`                                     `com.signalgate.pulse.ui.screens`              `BlockAllowListScreen`                              BlockAllowListScreen --- Phase 4.2    ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/screens/BlockAllowListScreen.kt:35`
                                                                                                                                                                                                                                     (Contract §4 L7).                                                       

  K-081   `android/app/src/main/java/com/signalgate/pulse/ui/screens/CallLogScreen.kt`                                            `com.signalgate.pulse.ui.screens`              `CallLogScreen`                                     (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/screens/CallLogScreen.kt:20`

  K-082   `android/app/src/main/java/com/signalgate/pulse/ui/screens/ConsumerDashboardScreen.kt`                                  `com.signalgate.pulse.ui.screens`              `ConsumerDashboardScreen`                           (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/screens/ConsumerDashboardScreen.kt:61`

  K-083   `android/app/src/main/java/com/signalgate/pulse/ui/screens/LogcatViewerScreen.kt`                                       `com.signalgate.pulse.ui.screens`              `LogcatViewerScreen`                                (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/screens/LogcatViewerScreen.kt:49`

  K-084   `android/app/src/main/java/com/signalgate/pulse/ui/screens/PermissionSettingsScreen.kt`                                 `com.signalgate.pulse.ui.screens`              `PermissionSettingsScreen`                          (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/screens/PermissionSettingsScreen.kt:52`

  K-085   `android/app/src/main/java/com/signalgate/pulse/ui/screens/SettingsScreens.kt`                                          `com.signalgate.pulse.ui.screens`              `SettingsScreen`                                    SettingsScreen --- Application        ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/screens/SettingsScreens.kt:43`
                                                                                                                                                                                                                                     configuration and customization.                                        

  K-086   `android/app/src/main/java/com/signalgate/pulse/ui/screens/SettingsViewModel.kt`                                        `com.signalgate.pulse.ui.screens`              `SettingsViewModel`                                 SettingsViewModel --- owns            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/screens/SettingsViewModel.kt:35`
                                                                                                                                                                                                                                     shield-color persistence for                                            
                                                                                                                                                                                                                                     SettingsScreen.                                                         

  K-087   `android/app/src/main/java/com/signalgate/pulse/ui/screens/SourceRowControls.kt`                                        `com.signalgate.pulse.ui.screens`              `SourceRowControlsState`                            (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/screens/SourceRowControls.kt:6`

  K-088   `android/app/src/main/java/com/signalgate/pulse/ui/screens/SourcesScreen.kt`                                            `com.signalgate.pulse.ui.screens`              `SourcesScreen`                                     SourcesScreen --- Phase 3.4 (Contract ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/screens/SourcesScreen.kt:33`
                                                                                                                                                                                                                                     §4 L7).                                                                 

  K-089   `android/app/src/main/java/com/signalgate/pulse/ui/screens/SourcesViewModel.kt`                                         `com.signalgate.pulse.ui.screens`              `SourcesViewModel`                                  SourcesViewModel --- backs            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/screens/SourcesViewModel.kt:33`
                                                                                                                                                                                                                                     SourcesScreen (Contract §4 L7, Phase                                    
                                                                                                                                                                                                                                     3.3/3.4).                                                               

  K-090   `android/app/src/main/java/com/signalgate/pulse/ui/theme/Color.kt`                                                      `com.signalgate.pulse.ui.theme`                `DeepSpaceBackground`                               (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/theme/Color.kt:5`

  K-091   `android/app/src/main/java/com/signalgate/pulse/ui/theme/Effects.kt`                                                    `com.signalgate.pulse.ui.theme`                `SignalGateGlow`                                    (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/theme/Effects.kt:45`

  K-092   `android/app/src/main/java/com/signalgate/pulse/ui/theme/SignalGateTheme.kt`                                            `com.signalgate.pulse.ui.theme`                `BackgroundDark`                                    Custom Colors for SignalGate Pulse    ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/theme/SignalGateTheme.kt:19`

  K-093   `android/app/src/main/java/com/signalgate/pulse/ui/viewmodels/ContactsViewModel.kt`                                     `com.signalgate.pulse.ui.viewmodels`           `ContactItem`                                       (inferred)                            ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/viewmodels/ContactsViewModel.kt:14`

  K-094   `android/app/src/main/java/com/signalgate/pulse/ui/viewmodels/LogcatViewModel.kt`                                       `com.signalgate.pulse.ui.viewmodels`           `LogcatViewModel`                                   Exposes both diagnostic sources at    ui             VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/ui/viewmodels/LogcatViewModel.kt:19`
                                                                                                                                                                                                                                     once:                                                                   

  K-095   `android/app/src/main/java/com/signalgate/pulse/utils/DateUtils.kt`                                                     `com.signalgate.pulse.utils`                   `Long`                                              Formats an epoch-millis timestamp for platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/utils/DateUtils.kt:17`
                                                                                                                                                                                                                                     display in source health rows, sync                                     

  K-096   `android/app/src/main/java/com/signalgate/pulse/utils/PhoneNumberUtils.kt`                                              `com.signalgate.pulse.utils`                   `PhoneNumberUtils`                                  Formats a phone number for display    platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/utils/PhoneNumberUtils.kt:3`
                                                                                                                                                                                                                                     (e.g., +1234567890 -\> (123)                                            
                                                                                                                                                                                                                                     456-7890)                                                               

  K-097   `android/app/src/main/java/com/signalgate/pulse/workers/CommunitySyncWorker.kt`                                         `com.signalgate.pulse.workers`                 `CommunitySyncWorker`                               CommunitySyncWorker --- Phase 2.5     platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/workers/CommunitySyncWorker.kt:30`
                                                                                                                                                                                                                                     (Contract §5.3).                                                        

  K-098   `android/app/src/main/java/com/signalgate/pulse/workers/SyncBootReceiver.kt`                                            `com.signalgate.pulse.workers`                 `SyncBootReceiver`                                  SyncBootReceiver --- Phase 4.11.      platform       VERIFIED-BY-CODE   `android/app/src/main/java/com/signalgate/pulse/workers/SyncBootReceiver.kt:21`

  K-099   `android/app/src/test/kotlin/com/signalgate/pulse/CallActionReceiverBehaviorTest.kt`                                    `com.signalgate.pulse`                         `CallActionReceiverBehaviorTest`                    Phase 0.7 / 0.8 regression coverage.  test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/CallActionReceiverBehaviorTest.kt:20`

  K-100   `android/app/src/test/kotlin/com/signalgate/pulse/NotificationPrivacyTest.kt`                                           `com.signalgate.pulse`                         `NotificationPrivacyTest`                           (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/NotificationPrivacyTest.kt:16`

  K-101   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceCallResponseMappingTest.kt`                           `com.signalgate.pulse`                         `ScreeningServiceCallResponseMappingTest`           (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceCallResponseMappingTest.kt:6`

  K-102   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceDeadlineTest.kt`                                      `com.signalgate.pulse`                         `ScreeningServiceDeadlineTest`                      (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceDeadlineTest.kt:23`

  K-103   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceEdgeExecutionTest.kt`                                 `com.signalgate.pulse`                         `ScreeningServiceEdgeExecutionTest`                 (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceEdgeExecutionTest.kt:61`

  K-104   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceTimingBudgetTest.kt`                                  `com.signalgate.pulse`                         `ScreeningServiceTimingBudgetTest`                  (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceTimingBudgetTest.kt:18`

  K-105   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/ArtifactAuthenticityVerifierTest.kt`                    `com.signalgate.pulse.data.security`           `ArtifactAuthenticityVerifierTest`                  (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/ArtifactAuthenticityVerifierTest.kt:13`

  K-106   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/BloomFilterEngineTest.kt`                               `com.signalgate.pulse.data.security`           `BloomFilterEngineTest`                             (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/BloomFilterEngineTest.kt:7`

  K-107   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/PrecedenceEngineTest.kt`                                `com.signalgate.pulse.data.security`           `PrecedenceEngineTest`                              (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/PrecedenceEngineTest.kt:8`

  K-108   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SanitizationEngineTest.kt`                              `com.signalgate.pulse.data.security`           `SanitizationEngineTest`                            (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SanitizationEngineTest.kt:6`

  K-109   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SecureCsvParserLimitTest.kt`                            `com.signalgate.pulse.data.security`           `SecureCsvParserLimitTest`                          Phase 0.5 regression coverage: a CSV  test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SecureCsvParserLimitTest.kt:13`
                                                                                                                                                                                                                                     candidate that exceeds the hard                                         
                                                                                                                                                                                                                                     valid-row                                                               

  K-110   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SnapshotSanityValidatorTest.kt`                         `com.signalgate.pulse.data.security`           `SnapshotSanityValidatorTest`                       (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SnapshotSanityValidatorTest.kt:7`

  K-111   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SourceRecordValidatorTest.kt`                           `com.signalgate.pulse.data.security`           `SourceRecordValidatorTest`                         (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SourceRecordValidatorTest.kt:8`

  K-112   `android/app/src/test/kotlin/com/signalgate/pulse/database/DatabaseInitializerTest.kt`                                  `com.signalgate.pulse.database`                `DatabaseInitializerTest`                           (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/database/DatabaseInitializerTest.kt:16`

  K-113   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/CallLogRepositoryTest.kt`                       `com.signalgate.pulse.database.repositories`   `CallLogRepositoryTest`                             (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/CallLogRepositoryTest.kt:15`

  K-114   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/DataSourceRepositoryDeletionTest.kt`            `com.signalgate.pulse.database.repositories`   `DataSourceRepositoryDeletionTest`                  Phase 0.3 (Security Control-Plane     test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/DataSourceRepositoryDeletionTest.kt:33`
                                                                                                                                                                                                                                     Integrity --- source lifecycle                                          
                                                                                                                                                                                                                                     semantics,                                                              

  K-115   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/DataSourceRepositoryPersistedDeletionTest.kt`   `com.signalgate.pulse.database.repositories`   `DataSourceRepositoryPersistedDeletionTest`         (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/DataSourceRepositoryPersistedDeletionTest.kt:22`

  K-116   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/SettingRepositoryTest.kt`                       `com.signalgate.pulse.database.repositories`   `SettingRepositoryTest`                             (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/SettingRepositoryTest.kt:18`

  K-117   `android/app/src/test/kotlin/com/signalgate/pulse/di/KoinModuleTest.kt`                                                 `com.signalgate.pulse.di`                      `KoinModuleTest`                                    (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/di/KoinModuleTest.kt:64`

  K-118   `android/app/src/test/kotlin/com/signalgate/pulse/diagnostics/AppDiagnosticsTreeTest.kt`                                `com.signalgate.pulse.diagnostics`             `AppDiagnosticsTreeTest`                            (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/diagnostics/AppDiagnosticsTreeTest.kt:7`

  K-119   `android/app/src/test/kotlin/com/signalgate/pulse/logic/CallScreeningEngineDecisionMatrixTest.kt`                       `com.signalgate.pulse.logic`                   `CallScreeningEngineDecisionMatrixTest`             Phase 1.1 deterministic               test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/CallScreeningEngineDecisionMatrixTest.kt:21`
                                                                                                                                                                                                                                     decision-matrix coverage.                                               

  K-120   `android/app/src/test/kotlin/com/signalgate/pulse/logic/CallScreeningEngineSecurityFailureTest.kt`                      `com.signalgate.pulse.logic`                   `CallScreeningEngineSecurityFailureTest`            Phase 0.6 / INV-003 regression        test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/CallScreeningEngineSecurityFailureTest.kt:20`
                                                                                                                                                                                                                                     coverage.                                                               

  K-121   `android/app/src/test/kotlin/com/signalgate/pulse/logic/DataSyncEngineXlsxLimitTest.kt`                                 `com.signalgate.pulse.logic`                   `DataSyncEngineXlsxLimitTest`                       Phase 0.5 / 0.8 regression coverage.  test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/DataSyncEngineXlsxLimitTest.kt:19`

  K-122   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerDisabledSourceTest.kt`                     `com.signalgate.pulse.logic`                   `ReliableSourceManagerDisabledSourceTest`           (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerDisabledSourceTest.kt:17`

  K-123   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerEnsureFederalRowsTest.kt`                  `com.signalgate.pulse.logic`                   `ReliableSourceManagerEnsureFederalRowsTest`        (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerEnsureFederalRowsTest.kt:34`

  K-124   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerPolicyTest.kt`                             `com.signalgate.pulse.logic`                   `ReliableSourceManagerPolicyTest`                   (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerPolicyTest.kt:8`

  K-125   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerRowBranchTest.kt`                          `com.signalgate.pulse.logic`                   `ReliableSourceManagerRowBranchTest`                (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerRowBranchTest.kt:22`

  K-126   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerSyncStateTest.kt`                          `com.signalgate.pulse.logic`                   `ReliableSourceManagerSyncStateTest`                (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerSyncStateTest.kt:41`

  K-127   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ScreeningDecisionConsequencesTest.kt`                           `com.signalgate.pulse.logic`                   `ScreeningDecisionConsequencesTest`                 Phase 1.2 consequence contract tests. test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ScreeningDecisionConsequencesTest.kt:16`

  K-128   `android/app/src/test/kotlin/com/signalgate/pulse/logic/SecurityRuleRepositoryContactImportBoundaryTest.kt`             `com.signalgate.pulse.logic`                   `SecurityRuleRepositoryContactImportBoundaryTest`   Phase 0.1 regression coverage for the test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/SecurityRuleRepositoryContactImportBoundaryTest.kt:21`
                                                                                                                                                                                                                                     contacts-import mutation boundary.                                      

  K-129   `android/app/src/test/kotlin/com/signalgate/pulse/logic/SecurityRuleRepositoryMutationBoundaryTest.kt`                  `com.signalgate.pulse.logic`                   `SecurityRuleRepositoryMutationBoundaryTest`        Phase 0.1 / 0.8 regression coverage.  test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/SecurityRuleRepositoryMutationBoundaryTest.kt:23`

  K-130   `android/app/src/test/kotlin/com/signalgate/pulse/logic/SourceSyncUseCaseTest.kt`                                       `com.signalgate.pulse.logic`                   `SourceSyncUseCaseTest`                             (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/SourceSyncUseCaseTest.kt:17`

  K-131   `android/app/src/test/kotlin/com/signalgate/pulse/security/SecurityUtilsTest.kt`                                        `com.signalgate.pulse.security`                `SecurityUtilsTest`                                 SecurityUtilsTest --- unit tests for  test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/security/SecurityUtilsTest.kt:21`
                                                                                                                                                                                                                                     SecurityUtils.                                                          

  K-132   `android/app/src/test/kotlin/com/signalgate/pulse/ui/navigation/NavGraphRoutePolicyTest.kt`                             `com.signalgate.pulse.ui.navigation`           `NavGraphRoutePolicyTest`                           (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/navigation/NavGraphRoutePolicyTest.kt:7`

  K-133   `android/app/src/test/kotlin/com/signalgate/pulse/ui/notifications/PulseTriggerLimiterTest.kt`                          `com.signalgate.pulse.ui.notifications`        `PulseTriggerLimiterTest`                           (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/notifications/PulseTriggerLimiterTest.kt:10`

  K-134   `android/app/src/test/kotlin/com/signalgate/pulse/ui/onboarding/OnboardingViewModelEulaTest.kt`                         `com.signalgate.pulse.ui.onboarding`           `OnboardingViewModelEulaTest`                       Hand-rolled fake instead of a Mockito test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/onboarding/OnboardingViewModelEulaTest.kt:64`
                                                                                                                                                                                                                                     mock, deliberately. SettingRepository                                   

  K-135   `android/app/src/test/kotlin/com/signalgate/pulse/ui/screens/SourceRowControlsTest.kt`                                  `com.signalgate.pulse.ui.screens`              `SourceRowControlsTest`                             (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/screens/SourceRowControlsTest.kt:7`

  K-136   `android/app/src/test/kotlin/com/signalgate/pulse/ui/screens/SourcesViewModelDeletionTest.kt`                           `com.signalgate.pulse.ui.screens`              `SourcesViewModelDeletionTest`                      (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/screens/SourcesViewModelDeletionTest.kt:47`

  K-137   `android/app/src/test/kotlin/com/signalgate/pulse/ui/viewmodels/ContactsViewModelTest.kt`                               `com.signalgate.pulse.ui.viewmodels`           `ContactsViewModelTest`                             (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/viewmodels/ContactsViewModelTest.kt:28`

  K-138   `android/app/src/test/kotlin/com/signalgate/pulse/utils/PhoneNumberUtilsTest.kt`                                        `com.signalgate.pulse.utils`                   `PhoneNumberUtilsTest`                              (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/utils/PhoneNumberUtilsTest.kt:6`

  K-139   `android/app/src/test/kotlin/com/signalgate/pulse/workers/CommunitySyncWorkerTest.kt`                                   `com.signalgate.pulse.workers`                 `CommunitySyncWorkerTest`                           (inferred)                            test           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/workers/CommunitySyncWorkerTest.kt:27`
  -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 139 listed / 139 found by command.

## S3 Dependencies and plugins

### S3.1 Plugins and buildscript classpath

  ---------------------------------------------------------------------------------------------------------------------
  ID      Plugin/classpath                            Version         Status             Evidence
  ------- ------------------------------------------- --------------- ------------------ ------------------------------
  P-001   com.android.application (AGP classpath)     8.7.0           VERIFIED-BY-CODE   `android/build.gradle:17`;
                                                                                         applied
                                                                                         `android/app/build.gradle:1`

  P-002   kotlin-android /                            1.9.24          VERIFIED-BY-CODE   `android/build.gradle:8,18`;
          org.jetbrains.kotlin:kotlin-gradle-plugin                                      applied
                                                                                         `android/app/build.gradle:2`

  P-003   com.google.devtools.ksp                     1.9.24-1.0.20   VERIFIED-BY-CODE   `android/build.gradle:9,19`;
                                                                                         applied
                                                                                         `android/app/build.gradle:4`

  P-004   kotlin-parcelize                            plugin ID       VERIFIED-BY-CODE   `android/app/build.gradle:3`
                                                      applied;                           
                                                      version follows                    
                                                      Kotlin plugin                      
                                                      classpath                          
  ---------------------------------------------------------------------------------------------------------------------

Coverage: 4 listed / 4 found by command.

### S3.2 Declared dependencies

Version-catalog aliases: ABSENT in inspected `android/` tree.
Dependencies are declared directly in `android/app/build.gradle`; local
variables `koin_version`, `room_version`, and `work_version` resolve to
the literal values shown below.

**Command:**
`grep -nE '^\s*(implementation|testImplementation|androidTestImplementation|debugImplementation|ksp)\s+' android/app/build.gradle`

  ----------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID        Configuration                 Declared coordinate/version                                Catalog   Status             Evidence
                                                                                                     alias                        
  --------- ----------------------------- ---------------------------------------------------------- --------- ------------------ --------------------------------
  DEP-001   `implementation`              `io.insert-koin:koin-android:3.5.6`                        ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:156`

  DEP-002   `implementation`              `io.insert-koin:koin-androidx-compose:3.5.6`               ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:157`

  DEP-003   `implementation`              `Local JAR fileTree (libs/*.jar); version not specified`   ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:158`

  DEP-004   `implementation`              `androidx.core:core-ktx:1.13.1`                            ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:161`

  DEP-005   `implementation`              `androidx.appcompat:appcompat:1.7.0`                       ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:162`

  DEP-006   `implementation`              `com.google.android.material:material:1.12.0`              ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:163`

  DEP-007   `implementation`              `androidx.core:core-splashscreen:1.0.1`                    ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:169`

  DEP-008   `implementation`              `com.squareup.okhttp3:okhttp:4.12.0`                       ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:172`

  DEP-009   `implementation`              `com.jakewharton.timber:timber:5.0.1`                      ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:176`

  DEP-010   `implementation`              `androidx.room:room-runtime:2.6.1`                         ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:180`

  DEP-011   `implementation`              `androidx.room:room-ktx:2.6.1`                             ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:181`

  DEP-012   `ksp`                         `androidx.room:room-compiler:2.6.1`                        ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:182`

  DEP-013   `implementation`              `net.zetetic:sqlcipher-android:4.5.5`                      ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:183`

  DEP-014   `implementation`              `androidx.sqlite:sqlite:2.4.0`                             ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:184`

  DEP-015   `implementation`              `platform(androidx.compose:compose-bom:2024.09.00)`        ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:188`

  DEP-016   `androidTestImplementation`   `platform(androidx.compose:compose-bom:2024.09.00)`        ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:189`

  DEP-017   `implementation`              `androidx.compose.ui:ui`                                   ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:190`

  DEP-018   `implementation`              `androidx.compose.material3:material3`                     ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:191`

  DEP-019   `implementation`              `androidx.compose.material:material-icons-extended`        ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:192`

  DEP-020   `implementation`              `androidx.compose.ui:ui-tooling-preview`                   ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:193`

  DEP-021   `implementation`              `androidx.activity:activity-compose:1.9.1`                 ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:194`

  DEP-022   `implementation`              `androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4`     ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:195`

  DEP-023   `implementation`              `androidx.lifecycle:lifecycle-runtime-compose:2.8.4`       ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:196`

  DEP-024   `androidTestImplementation`   `androidx.compose.ui:ui-test-junit4`                       ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:199`

  DEP-025   `debugImplementation`         `androidx.compose.ui:ui-test-manifest`                     ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:200`

  DEP-026   `implementation`              `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1`   ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:203`

  DEP-027   `implementation`              `androidx.work:work-runtime-ktx:2.9.1`                     ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:207`

  DEP-028   `implementation`              `androidx.navigation:navigation-fragment-ktx:2.7.7`        ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:210`

  DEP-029   `implementation`              `androidx.navigation:navigation-ui-ktx:2.7.7`              ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:211`

  DEP-030   `implementation`              `androidx.navigation:navigation-compose:2.7.7`             ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:212`

  DEP-031   `testImplementation`          `junit:junit:4.13.2`                                       ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:215`

  DEP-032   `testImplementation`          `org.mockito:mockito-core:5.11.0`                          ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:216`

  DEP-033   `testImplementation`          `org.mockito.kotlin:mockito-kotlin:5.3.1`                  ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:217`

  DEP-034   `testImplementation`          `org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1`      ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:218`

  DEP-035   `testImplementation`          `io.insert-koin:koin-test:3.5.6`                           ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:221`

  DEP-036   `testImplementation`          `io.insert-koin:koin-test-junit4:3.5.6`                    ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:222`

  DEP-037   `testImplementation`          `io.insert-koin:koin-android-test:3.5.6`                   ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:223`

  DEP-038   `testImplementation`          `androidx.room:room-testing:2.6.1`                         ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:226`

  DEP-039   `testImplementation`          `androidx.test:core:1.5.0`                                 ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:227`

  DEP-040   `androidTestImplementation`   `androidx.test.ext:junit:1.1.5`                            ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:230`

  DEP-041   `androidTestImplementation`   `androidx.test:core:1.5.0`                                 ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:231`

  DEP-042   `androidTestImplementation`   `androidx.test.espresso:espresso-core:3.5.1`               ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:232`

  DEP-043   `androidTestImplementation`   `androidx.test:runner:1.5.2`                               ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:233`

  DEP-044   `androidTestImplementation`   `androidx.test:rules:1.5.0`                                ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:234`

  DEP-045   `androidTestImplementation`   `androidx.navigation:navigation-testing:2.7.7`             ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:235`

  DEP-046   `androidTestImplementation`   `androidx.room:room-testing:2.6.1`                         ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:240`

  DEP-047   `testImplementation`          `org.robolectric:robolectric:4.13`                         ABSENT    VERIFIED-BY-CODE   `android/app/build.gradle:243`
  ----------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 47 listed / 47 found by command.

### S3.3 Resolution and dependency controls

  -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID          Item                  Finding                     Status             Evidence
  ----------- --------------------- --------------------------- ------------------ --------------------------------------------------------------------------------------------------------------------------------
  DEP-R-001   Resolved              NOT VERIFIED; no            UNVERIFIED         Local `python3 ./gradlew --version` bootstrap failed before Gradle execution; CI workflow does not invoke `:app:dependencies`
              `:app:dependencies`   dependency-report task                         
              output                output in archive or                           
                                    retrieved CI logs                              

  DEP-R-002   Version conflicts /   No `resolutionStrategy`,    VERIFIED-BY-CODE   `grep -RInE 'resolutionStrategy|dependencySubstitution|failOnVersionConflict|strictly\(|force\s*\(' android` produced no matches
              forced resolutions    `dependencySubstitution`,                      
                                    `failOnVersionConflict`,                       
                                    `strictly(...)`, or                            
                                    `force(...)` occurrence in                     
                                    inspected Android tree                         

  DEP-R-003   Dependency lockfiles  ABSENT under `android/`     VERIFIED-BY-CODE   `find android -type f \( -name 'gradle.lockfile' -o -name 'verification-metadata.xml' -o -name 'libs.versions.toml' \) -print`
                                                                                   produced no output

  DEP-R-004   Dependency            ABSENT under `android/`;    VERIFIED-BY-CODE   Same `find` command; scope limited to `android/`
              verification metadata repository-root                                
                                    configuration was excluded                     

  DEP-R-005   Resolved runtime      NOT VERIFIED                UNVERIFIED         No `:app:dependencies` report was present in retrieved workflow output
              graph                                                                
  -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

## S4 Workflows

**Command:** `find .github/workflows -maxdepth 1 -type f | sort`

  --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID      Workflow                         Triggers                         Jobs                         Job conditions                                               Secrets referenced (names    Scripts/checks invoked                      Action pinning
                                                                                                                                                                      only)                                                                    
  ------- -------------------------------- -------------------------------- ---------------------------- ------------------------------------------------------------ ---------------------------- ------------------------------------------- -----------------------------------------------------
  W-001   crash-diagnostic.yml             workflow_dispatch                crash-diagnostic;            Both require                                                 RELEASE_KEYSTORE_BASE64;     debug/release assemble; emulator run;       SHA-pinned
                                                                            crash-diagnostic-release     `github.ref == refs/heads/test/sqlcipher-4.6.1-candidate`;   RELEASE_KEYSTORE_PASSWORD;   logcat/crash capture; artifact uploads      checkout/setup-java/emulator-runner/upload-artifact
                                                                                                         artifact steps `always()`                                    RELEASE_KEY_ALIAS;                                                       
                                                                                                                                                                      RELEASE_KEY_PASSWORD                                                     

  W-002   dependency-scan.yml              push and pull_request to         dependency-scan              artifact/SARIF upload steps `always()`                       none                         OWASP Dependency-Check; SARIF upload        checkout@v4 and CodeQL upload@v3 unpinned tags;
                                           consumer-v1                                                                                                                                                                                         Dependency-Check action SHA-pinned;
                                                                                                                                                                                                                                               upload-artifact@v4 unpinned

  W-003   device-capture.yml               pull_request path filter;        validate; emulator           emulator job needs validate and requires workflow_dispatch;  none                         shellcheck install; bash -n; script         SHA-pinned
                                           workflow_dispatch                                             artifact upload `always()`                                                                validation;                                 checkout/setup-java/emulator-runner/upload-artifact
                                                                                                                                                                                                   `capture-device-behavior.sh --self-test`;   
                                                                                                                                                                                                   assemble debug; emulator capture            

  W-004   generate-room-schema.yml         workflow_dispatch                generate-schema              none stated                                                  none                         Gradle/schema generation and artifact       SHA-pinned checkout/setup-java/upload-artifact
                                                                                                                                                                                                   upload                                      

  W-005   metrics.yml                      workflow_dispatch; pull_request; compose-metrics              none stated                                                  none                         Compose compiler reports/metrics;           SHA-pinned
                                           push (branch filters in file)                                                                                                                           `scripts/analyze-compose-metrics.sh`;       checkout/setup-java/setup-android/upload-artifact
                                                                                                                                                                                                   artifact upload                             

  W-006   pulse-ci.yml                     push and pull_request to         build-and-test;              release requires push AND ref `refs/heads/consumer-v1`;      RELEASE_KEYSTORE_BASE64;     architecture drift; ledger update; test     SHA-pinned checkout/setup-java/upload-artifact
                                           test/sqlcipher-4.6.1-candidate   build-release                artifact steps `always()`                                    RELEASE_KEYSTORE_PASSWORD;   integrity; assemble debug; unit tests;      
                                                                                                                                                                      RELEASE_KEY_ALIAS;           lint; compose metrics gate; release         
                                                                                                                                                                      RELEASE_KEY_PASSWORD         assemble                                    

  W-007   pulse-instrumented-tests.yml     push and pull_request to         instrumented-tests           artifact upload `always()`                                   none                         connected instrumented tests via Android    SHA-pinned
                                           consumer-v1                                                                                                                                             emulator runner                             checkout/setup-java/emulator-runner/upload-artifact

  W-008   secret-scan.yml                  push and pull_request to         gitleaks                     none stated                                                  GITHUB_TOKEN                 Gitleaks action                             checkout SHA-pinned; Gitleaks SHA-pinned
                                           consumer-v1                                                                                                                                                                                         

  W-009   sqlcipher-461-candidate.yml      pull_request to consumer-v1;     sqlcipher-461-candidate      artifact upload `always()`                                   none                         candidate dependency/build checks;          SHA-pinned
                                           workflow_dispatch                                                                                                                                       test/assemble; 16 KB alignment checks;      checkout/setup-java/setup-android/upload-artifact
                                                                                                                                                                                                   artifact upload                             

  W-010   sqlcipher-461-instrumented.yml   pull_request to consumer-v1;     sqlcipher-461-instrumented   artifact upload `always()`                                   none                         candidate instrumented tests via Android    SHA-pinned
                                           workflow_dispatch                                                                                                                                       emulator runner                             checkout/setup-java/emulator-runner/upload-artifact

  W-011   wp-2-build-gates.yml             workflow_dispatch; pull_request  wp2-build-gates              artifact upload `always()`                                   none                         architecture/ledger/test-integrity gates;   SHA-pinned
                                           to configured target branch                                                                                                                             `git diff --check`;                         checkout/setup-java/setup-android/upload-artifact
                                                                                                                                                                                                   `:app:testPulseDebugUnitTest`;              
                                                                                                                                                                                                   `:app:assemblePulseDebug`; artifacts        
  --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 11 listed / 11 found by command.

### S4.1 Workflow evidence register

Each workflow row above has the following source evidence and status.

  ----------------------------------------------------------------------------------------------------------
  ID                      Status                  Evidence
  ----------------------- ----------------------- ----------------------------------------------------------
  W-001                   VERIFIED-BY-CODE        `.github/workflows/crash-diagnostic.yml:1-219`

  W-002                   VERIFIED-BY-CODE        `.github/workflows/dependency-scan.yml:1-45`

  W-003                   VERIFIED-BY-CODE        `.github/workflows/device-capture.yml:1-107`

  W-004                   VERIFIED-BY-CODE        `.github/workflows/generate-room-schema.yml:1-54`

  W-005                   VERIFIED-BY-CODE        `.github/workflows/metrics.yml:1-76`

  W-006                   VERIFIED-BY-CODE        `.github/workflows/pulse-ci.yml:1-173`

  W-007                   VERIFIED-BY-CODE        `.github/workflows/pulse-instrumented-tests.yml:1-84`

  W-008                   VERIFIED-BY-CODE        `.github/workflows/secret-scan.yml:1-27`

  W-009                   VERIFIED-BY-CODE        `.github/workflows/sqlcipher-461-candidate.yml:1-120`

  W-010                   VERIFIED-BY-CODE        `.github/workflows/sqlcipher-461-instrumented.yml:1-101`

  W-011                   VERIFIED-BY-CODE        `.github/workflows/wp-2-build-gates.yml:1-130`
  ----------------------------------------------------------------------------------------------------------

Coverage: 11 listed / 11 workflow files found by command.

Action version details: the workflows use full commit-SHA references for
`actions/checkout`, `actions/setup-java`,
`reactivecircus/android-emulator-runner`,
`android-actions/setup-android`, `actions/upload-artifact`,
`gitleaks/gitleaks-action`, and the Dependency-Check action in the
SHA-pinned workflows. The unpinned tag references identified above are
retained exactly as tags in their respective workflow files.

CI result for this commit: GitHub Actions run `46930190184`
(`Pulse Consumer CI`) completed with conclusion `success`. Its
`Pulse Debug — Build, Test, Lint` job completed successfully; the
`Pulse Release — Build` job was skipped. The successful job steps
included architecture drift, production ledger update, test integrity,
debug APK build, `testPulseDebugUnitTest`, `lintPulseDebug`, and Compose
metrics gate. Evidence: GitHub run/job records and job logs for commit
`afaa165a20bdcf12f17cfea16ba3fdb9613967ad`.

## S5 Navigation

**Commands:**
`grep -nE 'Screen\.[A-Za-z]+\.route|composable\(|startDestination|uriPattern|STARTUP_ROUTE' android/app/src/main/java/com/signalgate/pulse/ui/navigation/NavGraph.kt android/app/src/main/java/com/signalgate/pulse/ui/navigation/Screen.kt`;
`find android/app/src -type f -path '*/res/navigation/*' -print`

  ---------------------------------------------------------------------------------------------------------------------------------------------------
  ID      Route                 Registration / access       Arguments   Deep link               Status             Evidence
  ------- --------------------- --------------------------- ----------- ----------------------- ------------------ ----------------------------------
  N-001   startup               NavHost start destination;  none        none                    VERIFIED-BY-CODE   `NavGraph.kt:28,47-54,126-139`
                                FirstInstallRoute redirects                                                        
                                when onboarding state known                                                        

  N-002   dashboard             registered; initial         none        none                    VERIFIED-BY-CODE   `NavGraph.kt:35-37,56-68`;
                                destination when                                                                   `Screen.kt:9`
                                onboardingComplete=true                                                            

  N-003   sources               registered                  none        none                    VERIFIED-BY-CODE   `NavGraph.kt:70-72`;
                                                                                                                   `Screen.kt:10`

  N-004   call_log              registered                  none        none                    VERIFIED-BY-CODE   `NavGraph.kt:74-76`;
                                                                                                                   `Screen.kt:11`

  N-005   block_list            registered                  none        none                    VERIFIED-BY-CODE   `NavGraph.kt:78-80`;
                                                                                                                   `Screen.kt:12`

  N-006   settings              registered                  none        none                    VERIFIED-BY-CODE   `NavGraph.kt:82-86`;
                                                                                                                   `Screen.kt:13`

  N-007   logcat                registered from Settings    none        none                    VERIFIED-BY-CODE   `NavGraph.kt:82-90`;
                                callback                                                                           `Screen.kt:14`

  N-008   onboarding            registered; initial         none        none                    VERIFIED-BY-CODE   `NavGraph.kt:35-38,62-66,92-94`;
                                destination when                                                                   `Screen.kt:15`
                                onboardingComplete=false;                                                          
                                dashboard callback also                                                            
                                navigates                                                                          

  N-009   permission_settings   registered; dashboard       none        none                    VERIFIED-BY-CODE   `NavGraph.kt:56-60,100-102`;
                                callback navigates                                                                 `Screen.kt:16`

  N-010   digest                registered;                 none        `signalgate://digest`   VERIFIED-BY-CODE   `NavGraph.kt:104-121`;
                                notification/drawer access                                                         `Screen.kt:18-31`; manifest:86-92
                                described in code                                                                  
  ---------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 10 listed / 10 route entries found by command.

Nav graph files: ABSENT. `SignalGateNavGraph` is a Compose `NavHost`;
`find android/app/src -type f -path '*/res/navigation/*' -print`
returned no paths. Unresolved references: no `R.id.*` or `R.string.*`
references were found in Kotlin source by
`grep -RInE 'R\.id\.|R\.string\.' android/app/src/main/java`. Manifest
`@string/app_name` is present and `app_name` is declared in
`android/app/src/main/res/values/strings.xml` and flavor resource
`android/app/src/pulse/res/values/strings.xml`. No route arguments are
declared in the inspected NavGraph. Reachability: every `Screen` route
listed above has a `composable` registration in `NavGraph.kt`. This
statement concerns registration, not a runtime UI navigation test.

## S6 Manifest

**Commands:**
`grep -nE '^\s*<uses-permission' android/app/src/main/AndroidManifest.xml`;
`grep -nE '^\s*<(activity|service|receiver)\b' android/app/src/main/AndroidManifest.xml`;
`find android/app/src -type f -name 'AndroidManifest.xml' -print`

  ----------------------------------------------------------------------------------------------
  ID        Permission                             Status             Evidence
  --------- -------------------------------------- ------------------ --------------------------
  M-001     READ_PHONE_STATE                       VERIFIED-BY-CODE   `AndroidManifest.xml:5`

  M-002     READ_PHONE_NUMBERS                     VERIFIED-BY-CODE   `AndroidManifest.xml:6`

  M-003     ANSWER_PHONE_CALLS                     VERIFIED-BY-CODE   `AndroidManifest.xml:7`

  M-004     READ_CALL_LOG                          VERIFIED-BY-CODE   `AndroidManifest.xml:8`

  M-005     WRITE_CALL_LOG                         VERIFIED-BY-CODE   `AndroidManifest.xml:9`

  M-006     POST_NOTIFICATIONS                     VERIFIED-BY-CODE   `AndroidManifest.xml:15`

  M-007     VIBRATE                                VERIFIED-BY-CODE   `AndroidManifest.xml:16`

  M-008     REQUEST_IGNORE_BATTERY_OPTIMIZATIONS   VERIFIED-BY-CODE   `AndroidManifest.xml:20`

  M-009     INTERNET                               VERIFIED-BY-CODE   `AndroidManifest.xml:23`

  M-010     READ_CONTACTS                          VERIFIED-BY-CODE   `AndroidManifest.xml:26`

  M-011     RECEIVE_BOOT_COMPLETED                 VERIFIED-BY-CODE   `AndroidManifest.xml:55`
  ----------------------------------------------------------------------------------------------

Coverage: 11 listed / 11 found by command.

  -------------------------------------------------------------------------------------------------------------------------------------------------------
  ID        Component                        Exported   Permission / intent filters                    Status             Evidence
  --------- -------------------------------- ---------- ---------------------------------------------- ------------------ -------------------------------
  CMP-001   MainActivity                     true       MAIN/LAUNCHER; VIEW DEFAULT with               VERIFIED-BY-CODE   `AndroidManifest.xml:74-94`
                                                        `signalgate://digest`; `singleTask`                               

  CMP-002   SignalGateCallScreeningService   true       `android.permission.BIND_SCREENING_SERVICE`;   VERIFIED-BY-CODE   `AndroidManifest.xml:96-103`
                                                        `android.telecom.CallScreeningService`                            

  CMP-003   PhoneStateReceiver               true       `android.permission.READ_PHONE_STATE`;         VERIFIED-BY-CODE   `AndroidManifest.xml:105-112`
                                                        `android.intent.action.PHONE_STATE`                               

  CMP-004   CallActionReceiver               false      no intent filter                               VERIFIED-BY-CODE   `AndroidManifest.xml:114-116`

  CMP-005   SyncBootReceiver                 true       BOOT_COMPLETED; MY_PACKAGE_REPLACED            VERIFIED-BY-CODE   `AndroidManifest.xml:122-129`
  -------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 5 listed / 5 found by command.

Application attributes: `allowBackup=true`;
`fullBackupContent=@xml/backup_rules`;
`dataExtractionRules=@xml/data_extraction_rules`;
`networkSecurityConfig=@xml/network_security_config`; `MainApplication`
application class. Evidence: `AndroidManifest.xml:57-68`. Backup rules
exclude the database domain and `signalgate_secure_prefs.xml`; data
extraction rules exclude those same items for cloud backup and device
transfer. Evidence: `res/xml/backup_rules.xml:6-10`;
`res/xml/data_extraction_rules.xml:4-24`. Network security configuration
sets `cleartextTrafficPermitted=false` and system certificates as trust
anchors. Evidence: `res/xml/network_security_config.xml:1-8`. Debug
build type explicitly sets `debuggable=true`; release build type does
not explicitly set the `debuggable` property in the inspected Gradle
file. Evidence: `android/app/build.gradle:85-94`. Merged per-variant
manifests: NOT VERIFIED; only one source manifest exists in the archive.

## S7 DI and Room

### S7.1 Koin modules

**Command:**
`grep -nE '^val (databaseModule|repositoryModule|engineModule|viewModelModule|notificationModule|workerModule)' android/app/src/main/java/com/signalgate/pulse/di/AppModule.kt`

  -----------------------------------------------------------------------------------------------------------------------------------------
  ID       Module               Scope/bindings                 Principal consumers              Status             Evidence
  -------- -------------------- ------------------------------ -------------------------------- ------------------ ------------------------
  DI-001   databaseModule       single SignalGateDatabase via  repositoryModule;                VERIFIED-BY-CODE   `AppModule.kt:82-93`
                                SecureDatabase; six DAO        initializeDatabase                                  
                                singletons;                                                                        
                                PendingCardRepository                                                              
                                singleton                                                                          

  DI-002   repositoryModule     single DataSourceRepository,   ViewModels; engines; service     VERIFIED-BY-CODE   `AppModule.kt:115-152`
                                CallLogRepository,                                                                 
                                SyncHistoryRepository,                                                             
                                ContactsRepository,                                                                
                                SecurityRuleRepository,                                                            
                                BlocklistRepository,                                                               
                                SettingRepository                                                                  

  DI-003   engineModule         single BloomFilterEngine;      DataSourceRepository,            VERIFIED-BY-CODE   `AppModule.kt:166-199`
                                qualified                      CallScreeningEngine, sync use                       
                                `named("patternBloom")`        cases, worker                                       
                                BloomFilterEngine;                                                                 
                                SecureCsvParser;                                                                   
                                SnapshotSanityValidator;                                                           
                                PrecedenceEngine;                                                                  
                                ReliableSourceManager;                                                             
                                SourceSyncUseCase;                                                                 
                                CallRiskEvaluator;                                                                 
                                CallScreeningEngine;                                                               
                                DataSyncEngine                                                                     

  DI-004   viewModelModule      nine `viewModel {}` bindings   Compose screens / Koin ViewModel VERIFIED-BY-CODE   `AppModule.kt:213-227`
                                                               resolution                                          

  DI-005   notificationModule   single PulseHapticsController  SignalGateCallScreeningService   VERIFIED-BY-CODE   `AppModule.kt:234-237`
                                and PulseTriggerLimiter                                                            

  DI-006   workerModule         factory                        KoinWorkerFactory / WorkManager  VERIFIED-BY-CODE   `AppModule.kt:256-265`
                                CommunitySyncWorker(context,                                                       
                                WorkerParameters)                                                                  
  -----------------------------------------------------------------------------------------------------------------------------------------

Coverage: 6 listed / 6 found by command.

Qualifier: `named("patternBloom")` is the only explicit qualifier found
in the Koin module source. No Koin scopes are declared in
`AppModule.kt`; bindings use `single`, `viewModel`, and `factory`.
`appModule` order is database, repository, engine, ViewModel,
notification, worker (`AppModule.kt:274-281`).

### S7.2 Room inventory

**Commands:**
`grep -nE '^\s*data class (SourceEntity|UnifiedEntryEntity|CallLogEntry|SettingEntry|SyncHistoryEntry|PendingCardEntity)' android/app/src/main/java/com/signalgate/pulse/database/entities/DatabaseEntities.kt`;
`grep -nE '^\s*interface (SourceDao|UnifiedEntryDao|CallLogDao|SettingDao|SyncHistoryDao|PendingCardDao)' android/app/src/main/java/com/signalgate/pulse/database/daos/DatabaseDAOs.kt`

  -------------------------------------------------------------------------------------------------------
  ID        Entity/table         Indexes / foreign     Status             Evidence
                                 keys                                     
  --------- -------------------- --------------------- ------------------ -------------------------------
  DBE-001   SourceEntity /       unique name; type     VERIFIED-BY-CODE   `DatabaseEntities.kt:29-63`
            sources                                                       

  DBE-002   UnifiedEntryEntity / phoneNumber+action;   VERIFIED-BY-CODE   `DatabaseEntities.kt:68-98`
            unified_entries      sourceId; isPattern;                     
                                 action; FK                               
                                 sourceId→sources.id                      
                                 ON DELETE CASCADE                        

  DBE-003   CallLogEntry /       phoneNumber;          VERIFIED-BY-CODE   `DatabaseEntities.kt:105-127`
            call_log             timestamp; decision                      

  DBE-004   SettingEntry /       unique key            VERIFIED-BY-CODE   `DatabaseEntities.kt:133-146`
            settings                                                      

  DBE-005   SyncHistoryEntry /   sourceId; timestamp;  VERIFIED-BY-CODE   `DatabaseEntities.kt:151-177`
            sync_history         FK                                       
                                 sourceId→sources.id                      
                                 ON DELETE CASCADE                        

  DBE-006   PendingCardEntity /  dismissed; timestamp  VERIFIED-BY-CODE   `DatabaseEntities.kt:191-207`
            pending_cards                                                 
  -------------------------------------------------------------------------------------------------------

Coverage: 6 listed / 6 found by command.

  -----------------------------------------------------------------------------------------------------------------
  ID        DAO               Principal operations                   Status             Evidence
  --------- ----------------- -------------------------------------- ------------------ ---------------------------
  DAO-001   SourceDao         source create/update/delete, enabled   VERIFIED-BY-CODE   `DatabaseDAOs.kt:20-77`
                              rows, toggle, sync lifecycle metadata                     

  DAO-002   UnifiedEntryDao   entry CRUD, exact/pattern lookups,     VERIFIED-BY-CODE   `DatabaseDAOs.kt:87-200`
                              paged Bloom projection                                    

  DAO-003   CallLogDao        call log                               VERIFIED-BY-CODE   `DatabaseDAOs.kt:205-232`
                              insert/query/update/delete/retention                      

  DAO-004   SettingDao        setting insert/query/update            VERIFIED-BY-CODE   `DatabaseDAOs.kt:235-257`

  DAO-005   SyncHistoryDao    sync history insert/query/retention    VERIFIED-BY-CODE   `DatabaseDAOs.kt:259-277`

  DAO-006   PendingCardDao    review-card                            VERIFIED-BY-CODE   `DatabaseDAOs.kt:280-310`
                              insert/observe/dismiss/delete                             
  -----------------------------------------------------------------------------------------------------------------

Coverage: 6 listed / 6 found by command.

Database: `SignalGateDatabase`, version 4, `exportSchema=true`; entities
above. Migrations declared: `MIGRATION_1_2`, `MIGRATION_2_3`,
`MIGRATION_3_4`. Schema JSON files: versions 1, 2, 3, 4. Evidence:
`SignalGateDatabase.kt:42-60,71-125`;
`find android/app/schemas -type f -name '*.json' | sort`. Encryption:
`SecureDatabase` opens `secure_signal.db` with SQLCipher
`SupportOpenHelperFactory(passphrase)` and calls
`System.loadLibrary("sqlcipher")`; passphrase obtained from
`SecurityUtils.getDatabasePassphrase`. Evidence:
`SecureDatabase.kt:14-60,89-100`; dependency declaration
`app/build.gradle:183`.

## S8 Source lifecycle matrix

**Commands:**
`grep -nE 'name =|type =|isEnabled =|fun ensureSourceRow|fun syncSource|fun syncAllFederalSources|fun deleteSource|fun toggleSourceEnabled|fun addManual|fun addContact|fun removeRule' android/app/src/main/java/com/signalgate/pulse/database/DatabaseInitializer.kt android/app/src/main/java/com/signalgate/pulse/logic/ReliableSourceManager.kt android/app/src/main/java/com/signalgate/pulse/database/repositories/DataSourceRepository.kt android/app/src/main/java/com/signalgate/pulse/logic/SecurityRuleRepository.kt android/app/src/main/java/com/signalgate/pulse/ui/screens/SourcesViewModel.kt android/app/src/main/java/com/signalgate/pulse/ui/viewmodels/ContactsViewModel.kt`

  --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID        Source       Create path                                  Enable/disable path                          Delete path                           Sync path                                        Status             Evidence
  --------- ------------ -------------------------------------------- -------------------------------------------- ------------------------------------- ------------------------------------------------ ------------------ -----------------------------------------------------
  SRC-001   Manual User  `DatabaseInitializer.seedRequiredSources`;   `DataSourceRepository.toggleSourceEnabled`   source deletion rejected as           network sync rejected by                         VERIFIED-BY-CODE   `DatabaseInitializer.kt:23-30,42-59`;
            Rules        initial enabled=true, priority=100           exposed through `DashboardViewModel` and     protected; individual manual entries  `SourceSyncUseCase`/`ReliableSourceManager` as                      `DataSourceRepository.kt:146-164`;
            (`MANUAL`)                                                `SourcesViewModel`; Sources screen presents  removed by                            non-federal; local add block/allow                                  `SecurityRuleRepository.kt:81-111,178-183`;
                                                                      read-only enabled state for this row         `SecurityRuleRepository.removeRule`                                                                       `SourceSyncUseCase.kt:45-55`;
                                                                                                                                                                                                                             `SourcesScreen.kt:26-29`

  SRC-002   Contacts     `DatabaseInitializer.seedRequiredSources`;   `SourcesViewModel.toggleSourceEnabled`;      source deletion rejected as           not remotely synchronized; imported entries are  VERIFIED-BY-CODE   `DatabaseInitializer.kt:32-39`;
            Allow List   initial enabled=true, priority=100; ID       Sources screen exposes switch for contacts   protected; no dedicated contact-entry written via                                                         `SourcesViewModel.kt:94-104,123-135`;
            (`MANUAL`)   stored as `contacts_source_id`               row                                          delete method found in                `SecurityRuleRepository.addContactsAllowBatch`                      `ContactsViewModel.kt:110-140`;
                                                                                                                   ContactsViewModel; generic entry DAO                                                                      `SecurityRuleRepository.kt:114-165`;
                                                                                                                   deletion exists                                                                                           `SourcesScreen.kt:26-29`

  SRC-003   FTC Do Not   `ReliableSourceManager.ensureFederalRows` →  `SourcesViewModel.toggleSourceEnabled`;      protected source type;                automatic `syncAllFederalSources`; explicit sync VERIFIED-BY-CODE   `ReliableSourceManager.kt:103-135,214-240,559-583`;
            Call         `ensureSourceRow`; created lazily if         `SourceDao.updateSourceEnabled` persists     `DataSourceRepository.deleteSource`   via `syncSource`; FTC mirror JSON + manifest;                       `DataSourceRepository.kt:146-164`;
            Registry     missing, enabled=true, priority=90           toggle                                       rejects                               snapshot activation                                                 `SourceSyncUseCase.kt:45-69`
            (`FTC`)                                                                                                                                                                                                          

  SRC-004   FCC Consumer `ReliableSourceManager.ensureFederalRows` →  `SourcesViewModel.toggleSourceEnabled`;      protected source type;                automatic `syncAllFederalSources`; explicit sync VERIFIED-BY-CODE   `ReliableSourceManager.kt:107-144,214-240,559-583`;
            Complaints   `ensureSourceRow`; created lazily if         `SourceDao.updateSourceEnabled` persists     `DataSourceRepository.deleteSource`   via `syncSource`; CSV endpoint and fallback;                        `DataSourceRepository.kt:146-164`;
            (`FCC`)      missing, enabled=true, priority=85           toggle                                       rejects                               snapshot activation                                                 `SourceSyncUseCase.kt:45-69`
  --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 4 listed / 4 source definitions found by command.

Source enum: `MANUAL`, `FTC`, `FCC`; the four persisted rows are two
MANUAL rows plus one FTC and one FCC row. Evidence:
`DatabaseEntities.kt:15-23`; `DatabaseInitializer.kt:23-39`;
`ReliableSourceManager.kt:112-144`. Protected deletion types are derived
from `SourceType` values; source deletion uses a conditional DAO delete
and re-reads persisted row to classify refusal. Evidence:
`DataSourceRepository.kt:146-160`; `DatabaseDAOs.kt:36-38`.

## S9 Screening pipeline

  ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID        Step           Inputs / operation                                `isEnabled` application      Output / failure behavior       Status             Evidence
  --------- -------------- ------------------------------------------------- ---------------------------- ------------------------------- ------------------ -----------------------------------------------------
  SCR-001   Telecom entry  `onScreenCall(details)` delegates to              not applied at entry         Call.Details accepted           VERIFIED-BY-CODE   `SignalGateCallScreeningService.kt:67-69`
                           `handleScreeningRequest`                                                                                                          

  SCR-002   Handle         extract `details.handle.schemeSpecificPart`;      not applied                  malformed handle invokes        VERIFIED-BY-CODE   `SignalGateCallScreeningService.kt:87-95`
            validation     reject null/blank                                                              explicit SECURITY_FAILURE                          
                                                                                                          response and returns                               

  SCR-003   Service        launch serviceScope work; resolve                 not applied                  dependency resolution before    VERIFIED-BY-CODE   `SignalGateCallScreeningService.kt:97-124`
            coroutine      engine/repositories and diagnostic markers                                     timed decision                                     

  SCR-004   Outer failure  `executeScreeningSafely` catches                  not applied                  calls security-failure callback VERIFIED-BY-CODE   `SignalGateCallScreeningService.kt:129-149`
            boundary       TimeoutCancellationException and Exception                                                                                        

  SCR-005   Decision       `withTimeout(3_500) { screen() }`                 not applied                  timeout propagates to outer     VERIFIED-BY-CODE   `SignalGateCallScreeningService.kt:161-172`
            deadline                                                                                      failure handler                                    

  SCR-006   Input          `SanitizationEngine.sanitizePhoneNumber`;         not applied                  sanitized original and          VERIFIED-BY-CODE   `CallScreeningEngine.kt:73-76`
            sanitization   normalization                                                                  normalized number                                  

  SCR-007   Bloom          Bloom exact and prefix filters checked only when  Bloom contains all rows and  possible-match flags;           VERIFIED-BY-CODE   `DataSourceRepository.kt:267-280,392-414`
            fast-pass      `bloomReady`; negative from both returns default  is only a pre-query gate; no false-positive Bloom hit only                      
                           ALLOW                                             source enabled filtering at  permits Room query                                 
                                                                             Bloom construction                                                              

  SCR-008   Exact-match    `findEntriesByPhoneNumberWithPriority` joins      SQL predicate                priority-ordered entries; first VERIFIED-BY-CODE   `DatabaseDAOs.kt:173-180`;
            Room lookup    sources and orders priority desc, entry ID asc    `s.isEnabled = 1`            recognized ALLOW/BLOCK                             `DataSourceRepository.kt:283-307`
                                                                                                          determines action                                  

  SCR-009   Pattern lookup `findMatchingBlockPatternsWithPriority`           SQL predicate                highest-priority matching BLOCK VERIFIED-BY-CODE   `DatabaseDAOs.kt:190-199`;
                                                                             `s.isEnabled = 1`            pattern; otherwise default                         `DataSourceRepository.kt:309-327`
                                                                                                          ALLOW                                              

  SCR-010   Gray-zone      If no source entry matches, read                  source enabled filtering     score \>= threshold yields      VERIFIED-BY-CODE   `CallScreeningEngine.kt:160-220`;
            heuristic      `heuristics_mode`; evaluate STIR/SHAKEN signal    already occurred in Room     SCREEN/review; below threshold                     `SettingKeys.kt:62-70`
                           unless OFF                                        queries                      yields default ALLOW; setting                      
                                                                                                          read failure falls back                            
                                                                                                          BALANCED                                           

  SCR-011   Decision       CallInfo tier/action mapped to Android            not applied                  ALLOW/SCREEN/SECURITY_FAILURE   VERIFIED-BY-CODE   `SignalGateCallScreeningService.kt:223-260`
            mapping        CallResponse                                                                   ring through; BLOCK silences                       
                                                                                                          and skips call log/notification                    

  SCR-012   Telecom        `respond(responseFactory(decision.callAction))`   not applied                  response emitted before         VERIFIED-BY-CODE   `SignalGateCallScreeningService.kt:171-177`
            response                                                                                      persistence and UX                                 

  SCR-013   Audit/review   persist decision consequences under               not applied                  timeout logs                    VERIFIED-BY-CODE   `SignalGateCallScreeningService.kt:178-213`
            persistence    `NonCancellable`, bounded by 2,000 ms                                          `AUDIT_PERSIST_TIMEOUT`;                           
                                                                                                          success logs                                       
                                                                                                          `AUDIT_PERSIST_SUCCESS`;                           
                                                                                                          exception logged without second                    
                                                                                                          Telecom response                                   

  SCR-014   UX dispatch    notification and haptic policies; notification    not applied                  best-effort UX; errors logged   VERIFIED-BY-CODE   `SignalGateCallScreeningService.kt:215-220,316-345`
                           limiter                                                                                                                           

  SCR-015   Source sync    automatic bulk sync filters disabled rows; source `syncAllFederalSources`      disabled source fails sync      VERIFIED-BY-CODE   `ReliableSourceManager.kt:154-155,228-240,252-268`;
            enablement     attempt DAO update requires enabled row           calls                        before fetch; automatic sync                       `DatabaseDAOs.kt:56-68`;
                                                                             `shouldSyncAutomatically`;   omits disabled rows                                `SecurityRuleRepository.kt:314-321`
                                                                             `recordSyncAttempt` SQL has                                                     
                                                                             `WHERE isEnabled=1`;                                                            
                                                                             explicit `syncSource` is                                                        
                                                                             rejected at                                                                     
                                                                             begin-source-sync when                                                          
                                                                             update count is not 1                                                           
  ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 15 listed / 15 pipeline stages found by source inspection.

## S10 Workers, notifications and settings

### S10.1 WorkManager

  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID       Item                    Value                             Status             Evidence
  -------- ----------------------- --------------------------------- ------------------ ----------------------------------------------------------------------------------
  WK-001   Worker class            CommunitySyncWorker extends       VERIFIED-BY-CODE   `CommunitySyncWorker.kt:30-38`
                                   CoroutineWorker                                      

  WK-002   Work name               community_sync                    VERIFIED-BY-CODE   `CommunitySyncWorker.kt:63-65`

  WK-003   Periodic interval       24 hours                          VERIFIED-BY-CODE   `CommunitySyncWorker.kt:66,84-87`

  WK-004   Constraints             NetworkType.CONNECTED; battery    VERIFIED-BY-CODE   `CommunitySyncWorker.kt:92-97`
                                   not low                                              

  WK-005   Backoff                 EXponential; 10 minutes           VERIFIED-BY-CODE   `CommunitySyncWorker.kt:67,88-91`

  WK-006   Unique work policy      ExistingPeriodicWorkPolicy.KEEP   VERIFIED-BY-CODE   `CommunitySyncWorker.kt:100-104`

  WK-007   Success/retry/failure   all source results success →      VERIFIED-BY-CODE   `CommunitySyncWorker.kt:38-57`
                                   success; partial → retry;                            
                                   exception → failure; cancellation                    
                                   rethrown                                             

  WK-008   Boot/update reschedule  SyncBootReceiver handles          VERIFIED-BY-CODE   `SyncBootReceiver.kt`; `AndroidManifest.xml:122-129`
                                   BOOT_COMPLETED and                                   
                                   MY_PACKAGE_REPLACED                                  

  WK-009   Foreground execution    No setForeground/ForegroundInfo   VERIFIED-BY-CODE   `CommunitySyncWorker.kt:22-28`;
                                   use found in worker; KDoc                            `grep -RInE 'setForeground|ForegroundInfo|startForeground' android/app/src/main`
                                   describes ordinary constrained                       no matches
                                   background execution                                 
  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 9 listed / 9 worker configuration facts found by
command/source inspection.

### S10.2 Notification channels

  ---------------------------------------------------------------------------------------------------------------------
  ID        Channel ID            Name       Importance   Status             Evidence
  --------- --------------------- ---------- ------------ ------------------ ------------------------------------------
  NTF-001   blocked_call_review   Blocked    HIGH         VERIFIED-BY-CODE   `NotificationChannelManager.kt:27,43-48`
                                  Call                                       
                                  Review                                     

  NTF-002   sync_status           Sync       DEFAULT      VERIFIED-BY-CODE   `NotificationChannelManager.kt:28,50-55`
                                  Status                                     

  NTF-003   security_alert        Security   HIGH         VERIFIED-BY-CODE   `NotificationChannelManager.kt:29,57-62`
                                  Alert                                      
  ---------------------------------------------------------------------------------------------------------------------

Coverage: 3 listed / 3 channel declarations found by command.

### S10.3 Settings keys and defaults

**Command:**
`grep -nE '^\s*const val [A-Z_]+\s*=' android/app/src/main/java/com/signalgate/pulse/database/repositories/SettingKeys.kt`

  ----------------------------------------------------------------------------------------------------------------------------
  ID        Key                    Default / value    Storage        Status             Evidence
                                   behavior           backend                           
  --------- ---------------------- ------------------ -------------- ------------------ --------------------------------------
  SET-001   onboarding_complete    Dashboard reads    Room           VERIFIED-BY-CODE   `SettingKeys.kt:29`;
                                   null as false;     `settings`                        `DashboardViewModel.kt:96-97`;
                                   onboarding writes  table                             `OnboardingViewModel.kt:187-188`
                                   true on completion                                   

  SET-002   eula_accepted          initial ViewModel  Room           VERIFIED-BY-CODE   `SettingKeys.kt:30`;
                                   state false;       `settings`                        `OnboardingViewModel.kt:159,167-175`
                                   written `true` on  table                             
                                   acceptance                                           

  SET-003   eula_version           no stored default  Room           VERIFIED-BY-CODE   `SettingKeys.kt:31`;
                                   shown; written     `settings`                        `OnboardingViewModel.kt:169-173`
                                   with current       table                             
                                   version on                                           
                                   acceptance                                           

  SET-004   EULA_CURRENT_VERSION   constant value     compile-time   VERIFIED-BY-CODE   `SettingKeys.kt:32`;
                                   `placeholder-v0`   constant;                         `OnboardingWizardScreen.kt:188`
                                                      acceptance                        
                                                      version                           
                                                      persisted to                      
                                                      Room                              

  SET-005   eula_accepted_at       written as current Room           VERIFIED-BY-CODE   `SettingKeys.kt:33`;
                                   timestamp when     `settings`                        `OnboardingViewModel.kt:171-175`
                                   EULA accepted      table                             

  SET-006   shield_red             default 66         Room           VERIFIED-BY-CODE   `SettingKeys.kt:34`;
                                                      `settings`                        `SettingsViewModel.kt:39-48,65-69`
                                                      table;                            
                                                      in-memory                         
                                                      default until                     
                                                      persisted                         

  SET-007   shield_green           default 133        Room           VERIFIED-BY-CODE   `SettingKeys.kt:35`;
                                                      `settings`                        `SettingsViewModel.kt:39-53,65-69`
                                                      table;                            
                                                      in-memory                         
                                                      default until                     
                                                      persisted                         

  SET-008   shield_blue            default 244        Room           VERIFIED-BY-CODE   `SettingKeys.kt:36`;
                                                      `settings`                        `SettingsViewModel.kt:39-54,65-69`
                                                      table;                            
                                                      in-memory                         
                                                      default until                     
                                                      persisted                         

  SET-009   heuristics_mode        default BALANCED;  Room           VERIFIED-BY-CODE   `SettingKeys.kt:45,62-70`;
                                   thresholds         `settings`                        `OnboardingViewModel.kt:113-124`;
                                   OFF=null,          table                             `CallScreeningEngine.kt:188-203`
                                   CONSERVATIVE=70,                                     
                                   BALANCED=55,                                         
                                   AGGRESSIVE=40                                        

  SET-010   manual_source_id       source row ID      Room           VERIFIED-BY-CODE   `DatabaseInitializer.kt:30,62-68`;
                                   stored during      `settings`                        `SecurityRuleRepository.kt:58-65`
                                   required-source    table                             
                                   seeding                                              

  SET-011   contacts_source_id     source row ID      Room           VERIFIED-BY-CODE   `DatabaseInitializer.kt:39,62-68`;
                                   stored during      `settings`                        `ContactsViewModel.kt:110`
                                   required-source    table                             
                                   seeding                                              
  ----------------------------------------------------------------------------------------------------------------------------

Coverage: 11 listed / 11 persisted setting identifiers found by source
inspection (9 constants plus 2 seeded IDs).

## S11 Security surface inventory

  ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID        Surface          Observed implementation / absence        Status             Evidence
  --------- ---------------- ---------------------------------------- ------------------ ------------------------------------------------------------------------------------------------------
  SEC-001   Release signing  Release signing reads                    VERIFIED-BY-CODE   `android/app/build.gradle:73-82`; `.github/workflows/pulse-ci.yml:130-164`;
                             `RELEASE_KEYSTORE_PATH`,                                    `crash-diagnostic.yml:133-163`
                             `RELEASE_KEYSTORE_PASSWORD`,                                
                             `RELEASE_KEY_ALIAS`,                                        
                             `RELEASE_KEY_PASSWORD`; release config                      
                             has no debug-signing fallback. Workflow                     
                             also references base64 keystore secret                      
                             name. Secret values not inspected or                        
                             printed.                                                    

  SEC-002   Debug keystore   `android/app/debug.keystore` exists in   VERIFIED-BY-CODE   Nested file inventory
                             nested archive; binary contents not                         
                             inspected.                                                  

  SEC-003   Database         32-byte random passphrase generated with VERIFIED-BY-CODE   `SecurityUtils.kt:22-30,60-87,166-177,184-234`
            passphrase       SecureRandom; encrypted/decrypted with                      
                             AES/GCM/NoPadding and AndroidKeyStore                       
                             AES key; ciphertext and IV stored in                        
                             SharedPreferences.                                          

  SEC-004   Database         SQLCipher SupportOpenHelperFactory;      VERIFIED-BY-CODE   `SecureDatabase.kt:14-60,89-100`; `app/build.gradle:183`
            encryption       encrypted Room database file                                
                             `secure_signal.db`.                                         

  SEC-005   Source           FTC mirror payload uses SHA-256 hash and VERIFIED-BY-CODE   `ArtifactAuthenticityVerifier.kt:13-23,54-115`; `SourceAuthenticityTrustAnchor.kt:4-10`;
            authenticity     detached `SHA256withECDSA` signature                        `ReliableSourceManager.kt:377-433`
                             with embedded public trust anchor;                          
                             manifest age/future skew bounded. FCC is                    
                             HTTPS transport only; no artifact                           
                             signature verification path shown.                          

  SEC-006   Network client   OkHttpClient with 10-second connect and  VERIFIED-BY-CODE   `ReliableSourceManager.kt:98-110`
                             60-second read timeouts; URLs shown are                     
                             HTTPS.                                                      

  SEC-007   TLS              Network security config denies cleartext VERIFIED-BY-CODE   `res/xml/network_security_config.xml:3-6`;
            configuration    and trusts system certificates; no                          `grep -RInE 'CertificatePinner|HostnameVerifier|TrustManager|sslSocketFactory' android/app/src/main`
                             CertificatePinner/custom trust                              no matches
                             manager/hostname verifier found in                          
                             source scan.                                                

  SEC-008   WebView          No WebView occurrence in inspected       VERIFIED-BY-CODE   `grep -RInE 'WebView' android/app/src/main` produced no matches
                             production source.                                          

  SEC-009   Exported         Activity, call screening service, phone  VERIFIED-BY-CODE   `AndroidManifest.xml:74-129`
            components       state receiver, and sync boot receiver                      
                             exported=true; CallActionReceiver                           
                             exported=false; service protected by                        
                             BIND_SCREENING_SERVICE.                                     

  SEC-010   Sensitive        CallScreeningEngine debug log includes   VERIFIED-BY-CODE   `CallScreeningEngine.kt:73-76`; `PendingCardRepository.kt:22`; `BlockedNumbersViewModel.kt:155`;
            logging          sanitized original and normalized phone                     `MainApplication.kt:138-147,247-254`
                             number; PendingCardRepository debug log                     
                             includes card phone number;                                 
                             BlockedNumbersViewModel error log                           
                             includes entry phone number. ReleaseTree                    
                             forwards WARN and above; debug uses                         
                             DebugTree.                                                  

  SEC-011   Clipboard        Logcat viewer copies visible app/system  VERIFIED-BY-CODE   `LogcatViewerScreen.kt:162-176`
                             log text using                                              
                             ClipboardManager.setPrimaryClip.                            

  SEC-012   Screenshot       Release and release-like builds apply   VERIFIED-BY-CODE   `MainActivity.kt`: `FLAG_SECURE` is applied when `BuildConfig.DEBUG` is false; debug-only design capture uses synthetic/non-production data
            protection       FLAG_SECURE; debug-only design capture is
                             the documented exception.

  SEC-013   Biometric        No BiometricPrompt/FingerprintManager    VERIFIED-BY-CODE   `grep -RInE 'BiometricPrompt|FingerprintManager' android/app/src/main` produced no matches
            authentication   occurrence in inspected production                          
                             source.                                                     

  SEC-014   Root/tamper      No root-detection/SafetyNet/Play         VERIFIED-BY-CODE   `grep -RInE 'rootbeer|SafetyNet|PlayIntegrity|isDeviceRooted|/system/xbin/su' android/app/src/main`
            checks           Integrity occurrence in inspected                           produced no matches
                             production source scan.                                     

  SEC-015   Permission       Permission launchers and ON_RESUME       VERIFIED-BY-CODE   `PermissionSettingsScreen.kt:63-101`; `OnboardingWizardScreen.kt:417-454`; grep scan
            rationale        rechecks exist;                                             
                             `shouldShowRequestPermissionRationale`                      
                             was not found in production source scan.                    

  SEC-016   Data at rest     Room/SQLCipher DB in app database path;  VERIFIED-BY-CODE   `SecureDatabase.kt:14-15`; `SecurityUtils.kt:22-30`; `backup_rules.xml:6-10`;
                             wrapped passphrase ciphertext/IV in                         `data_extraction_rules.xml:4-24`
                             `signalgate_secure_prefs`; Android                          
                             Keystore key alias                                          
                             `SignalGateDatabaseKey`; backup rules                       
                             exclude database and secure prefs.                          
  ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 16 listed / 16 security surfaces enumerated by source
inspection.

## S12 Tests

**Command:**
`find android/app/src/test android/app/src/androidTest -type f -name '*.kt' | sort`

  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID      Test class/file                                     Purpose                        `@Test` Type           Status             Evidence
                                                                                               count                                   
  ------- --------------------------------------------------- ---------------------------- --------- -------------- ------------------ -----------------------------------------------------------------------------------------------------------------------
  T-001   `DrawerNavigationBackStackTest`                     (inferred from test                  3 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/DrawerNavigationBackStackTest.kt`
                                                              class/file name)                                                         

  T-002   `GrayZoneReviewabilityTest`                         (inferred from test                  2 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/GrayZoneReviewabilityTest.kt`
                                                              class/file name)                                                         

  T-003   `StartupTimingTest`                                 Regression guard for the             2 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/StartupTimingTest.kt`
                                                              MainApplication.onCreate()                                               
                                                              runBlocking DB-init cold                                                 

  T-004   `MigrationTest`                                     (inferred from test                  4 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/MigrationTest.kt`
                                                              class/file name)                                                         

  T-005   `SourceDeletionCascadeTest`                         (inferred from test                  3 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/SourceDeletionCascadeTest.kt`
                                                              class/file name)                                                         

  T-006   `SqlCipherInstrumentedTest`                         Exercises the actual                 2 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/SqlCipherInstrumentedTest.kt`
                                                              SQLCipher-backed Room                                                    
                                                              open-helper path used by                                                 

  T-007   `BloomAuthoritativeDecisionTest`                    (inferred from test                  7 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/repositories/BloomAuthoritativeDecisionTest.kt`
                                                              class/file name)                                                         

  T-008   `BloomPostCommitOrderingTest`                       Verifies the write-side              2 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/repositories/BloomPostCommitOrderingTest.kt`
                                                              INV-001 boundary: Room is                                                
                                                              authoritative and Bloom is                                               

  T-009   `DecisionMatrixRepositoryTest`                      Phase 1.1 repository                 6 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/database/repositories/DecisionMatrixRepositoryTest.kt`
                                                              decision-matrix coverage.                                                

  T-010   `SourceActivationTransactionTest`                   Phase 0.4 / INV-002                  6 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/logic/SourceActivationTransactionTest.kt`
                                                              regression coverage.                                                     

  T-011   `SecurityUtilsInstrumentedTest`                     (inferred from test                 11 instrumented   VERIFIED-BY-CODE   `android/app/src/androidTest/kotlin/com/signalgate/pulse/security/SecurityUtilsInstrumentedTest.kt`
                                                              class/file name)                                                         

  T-012   `CallActionReceiverBehaviorTest`                    Phase 0.7 / 0.8 regression           4 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/CallActionReceiverBehaviorTest.kt`
                                                              coverage.                                                                

  T-013   `NotificationPrivacyTest`                           (inferred from test                  2 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/NotificationPrivacyTest.kt`
                                                              class/file name)                                                         

  T-014   `ScreeningServiceCallResponseMappingTest`           (inferred from test                  1 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceCallResponseMappingTest.kt`
                                                              class/file name)                                                         

  T-015   `ScreeningServiceDeadlineTest`                      (inferred from test                  6 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceDeadlineTest.kt`
                                                              class/file name)                                                         

  T-016   `ScreeningServiceEdgeExecutionTest`                 (inferred from test                 22 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceEdgeExecutionTest.kt`
                                                              class/file name)                                                         

  T-017   `ScreeningServiceTimingBudgetTest`                  (inferred from test                  1 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ScreeningServiceTimingBudgetTest.kt`
                                                              class/file name)                                                         

  T-018   `ArtifactAuthenticityVerifierTest`                  (inferred from test                  5 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/ArtifactAuthenticityVerifierTest.kt`
                                                              class/file name)                                                         

  T-019   `BloomFilterEngineTest`                             (inferred from test                  4 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/BloomFilterEngineTest.kt`
                                                              class/file name)                                                         

  T-020   `PrecedenceEngineTest`                              (inferred from test                  6 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/PrecedenceEngineTest.kt`
                                                              class/file name)                                                         

  T-021   `SanitizationEngineTest`                            (inferred from test                  6 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SanitizationEngineTest.kt`
                                                              class/file name)                                                         

  T-022   `SecureCsvParserLimitTest`                          Phase 0.5 regression                 2 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SecureCsvParserLimitTest.kt`
                                                              coverage: a CSV candidate                                                
                                                              that exceeds the hard                                                    
                                                              valid-row                                                                

  T-023   `SnapshotSanityValidatorTest`                       (inferred from test                  5 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SnapshotSanityValidatorTest.kt`
                                                              class/file name)                                                         

  T-024   `SourceRecordValidatorTest`                         (inferred from test                  2 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/data/security/SourceRecordValidatorTest.kt`
                                                              class/file name)                                                         

  T-025   `DatabaseInitializerTest`                           (inferred from test                  1 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/database/DatabaseInitializerTest.kt`
                                                              class/file name)                                                         

  T-026   `CallLogRepositoryTest`                             (inferred from test                  6 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/CallLogRepositoryTest.kt`
                                                              class/file name)                                                         

  T-027   `DataSourceRepositoryDeletionTest`                  Phase 0.3 (Security                  6 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/DataSourceRepositoryDeletionTest.kt`
                                                              Control-Plane Integrity ---                                              
                                                              source lifecycle semantics,                                              

  T-028   `DataSourceRepositoryPersistedDeletionTest`         (inferred from test                  3 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/DataSourceRepositoryPersistedDeletionTest.kt`
                                                              class/file name)                                                         

  T-029   `SettingRepositoryTest`                             (inferred from test                  6 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/database/repositories/SettingRepositoryTest.kt`
                                                              class/file name)                                                         

  T-030   `KoinModuleTest`                                    (inferred from test                  4 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/di/KoinModuleTest.kt`
                                                              class/file name)                                                         

  T-031   `AppDiagnosticsTreeTest`                            (inferred from test                  4 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/diagnostics/AppDiagnosticsTreeTest.kt`
                                                              class/file name)                                                         

  T-032   `CallScreeningEngineDecisionMatrixTest`             Phase 1.1 deterministic              7 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/CallScreeningEngineDecisionMatrixTest.kt`
                                                              decision-matrix coverage.                                                

  T-033   `CallScreeningEngineSecurityFailureTest`            Phase 0.6 / INV-003                  1 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/CallScreeningEngineSecurityFailureTest.kt`
                                                              regression coverage.                                                     

  T-034   `DataSyncEngineXlsxLimitTest`                       Phase 0.5 / 0.8 regression           6 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/DataSyncEngineXlsxLimitTest.kt`
                                                              coverage.                                                                

  T-035   `ReliableSourceManagerDisabledSourceTest`           (inferred from test                  3 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerDisabledSourceTest.kt`
                                                              class/file name)                                                         

  T-036   `ReliableSourceManagerEnsureFederalRowsTest`        (inferred from test                  6 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerEnsureFederalRowsTest.kt`
                                                              class/file name)                                                         

  T-037   `ReliableSourceManagerPolicyTest`                   (inferred from test                  2 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerPolicyTest.kt`
                                                              class/file name)                                                         

  T-038   `ReliableSourceManagerRowBranchTest`                (inferred from test                  4 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerRowBranchTest.kt`
                                                              class/file name)                                                         

  T-039   `ReliableSourceManagerSyncStateTest`                (inferred from test                  5 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ReliableSourceManagerSyncStateTest.kt`
                                                              class/file name)                                                         

  T-040   `ScreeningDecisionConsequencesTest`                 Phase 1.2 consequence                7 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/ScreeningDecisionConsequencesTest.kt`
                                                              contract tests.                                                          

  T-041   `SecurityRuleRepositoryContactImportBoundaryTest`   Phase 0.1 regression                 1 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/SecurityRuleRepositoryContactImportBoundaryTest.kt`
                                                              coverage for the                                                         
                                                              contacts-import mutation                                                 
                                                              boundary.                                                                

  T-042   `SecurityRuleRepositoryMutationBoundaryTest`        Phase 0.1 / 0.8 regression           3 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/SecurityRuleRepositoryMutationBoundaryTest.kt`
                                                              coverage.                                                                

  T-043   `SourceSyncUseCaseTest`                             (inferred from test                  2 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/logic/SourceSyncUseCaseTest.kt`
                                                              class/file name)                                                         

  T-044   `SecurityUtilsTest`                                 SecurityUtilsTest --- unit           2 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/security/SecurityUtilsTest.kt`
                                                              tests for SecurityUtils.                                                 

  T-045   `NavGraphRoutePolicyTest`                           (inferred from test                  3 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/navigation/NavGraphRoutePolicyTest.kt`
                                                              class/file name)                                                         

  T-046   `PulseTriggerLimiterTest`                           (inferred from test                  4 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/notifications/PulseTriggerLimiterTest.kt`
                                                              class/file name)                                                         

  T-047   `OnboardingViewModelEulaTest`                       Hand-rolled fake instead of          3 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/onboarding/OnboardingViewModelEulaTest.kt`
                                                              a Mockito mock,                                                          
                                                              deliberately.                                                            
                                                              SettingRepository                                                        

  T-048   `SourceRowControlsTest`                             (inferred from test                  2 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/screens/SourceRowControlsTest.kt`
                                                              class/file name)                                                         

  T-049   `SourcesViewModelDeletionTest`                      (inferred from test                  2 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/screens/SourcesViewModelDeletionTest.kt`
                                                              class/file name)                                                         

  T-050   `ContactsViewModelTest`                             (inferred from test                  2 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/ui/viewmodels/ContactsViewModelTest.kt`
                                                              class/file name)                                                         

  T-051   `PhoneNumberUtilsTest`                              (inferred from test                  2 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/utils/PhoneNumberUtilsTest.kt`
                                                              class/file name)                                                         

  T-052   `CommunitySyncWorkerTest`                           (inferred from test                  3 unit           VERIFIED-BY-CODE   `android/app/src/test/kotlin/com/signalgate/pulse/workers/CommunitySyncWorkerTest.kt`
                                                              class/file name)                                                         
  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 52 listed / 52 found by command.

Source-annotation totals: 166 JVM unit-test annotations across 41 files;
48 instrumented-test annotations across 11 files; 214 combined. These
are source counts, not a runtime pass count.

Commands present in workflows: `:app:testPulseDebugUnitTest`;
`:app:assemblePulseDebug`; `:app:lintPulseDebug`; emulator workflows
invoke connected instrumented test tasks. Evidence:
`.github/workflows/pulse-ci.yml:57-67`;
`.github/workflows/pulse-instrumented-tests.yml`;
`.github/workflows/sqlcipher-461-instrumented.yml`. Last retrieved CI
result for this commit: debug build/test/lint job success;
`testPulseDebugUnitTest` step completed successfully; lint completed
successfully; release job skipped. GitHub run `46930190184`, job
`143636351610`, dated 2026-12-02. Instrumented test execution for this
commit: NOT VERIFIED by the retrieved `Pulse Consumer CI` run; its
successful job did not include an emulator instrumented-test step. No
`connectedPulseDebugAndroidTest` result for this commit was retrieved.

## S13 Dead code and markers

### S13.1 Textual zero-reference candidates

**Command pattern:**
`grep -Rnw android/app/src/main/java -e '<TypeName>'` with the defining
file excluded when counting references outside the declaration.

  -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID       Symbol                                    Production-source Finding                                    Status             Evidence
                                                    references outside                                                               
                                                           declaration                                                               
  -------- --------------------------------------- ------------------- ------------------------------------------ ------------------ ------------------------------------------------------------
  DC-001   BenchmarkResult                                           0 Declaration only in inspected production   VERIFIED-BY-CODE   `data/models/BenchmarkResult.kt:3-9`;
                                                                       Kotlin tree                                                   `grep -Rnw android/app/src/main/java -e BenchmarkResult`

  DC-002   PermissionStatus                                          0 Declaration only in inspected production   VERIFIED-BY-CODE   `data/models/PermissionStatus.kt:3-9`;
                                                                       Kotlin tree                                                   `grep -Rnw android/app/src/main/java -e PermissionStatus`

  DC-003   ThreatSource                                              0 Declaration only in inspected production   VERIFIED-BY-CODE   `data/models/ThreatSource.kt:3-15`;
                                                                       Kotlin tree                                                   `grep -Rnw android/app/src/main/java -e ThreatSource`

  DC-004   PhoneNumberUtils                                          0 No production-source reference to object   VERIFIED-BY-CODE   `utils/PhoneNumberUtils.kt:3-38`;
                                                                       name; unit tests reference it                                 `grep -Rnw android/app/src/main/java -e PhoneNumberUtils`;
                                                                                                                                     test file `PhoneNumberUtilsTest.kt`

  DC-005   PrecedenceEngine.evaluateIncomingCall    0 call sites found Class is registered in Koin but no         VERIFIED-BY-CODE   `data/security/PrecedenceEngine.kt:5-37`;
                                                                       production call site invokes                                  `AppModule.kt:178-184`; `CallScreeningEngine.kt:73-92`;
                                                                       `evaluateIncomingCall`; live call decision                    `DataSourceRepository.kt:267-327`
                                                                       path uses                                                     
                                                                       CallScreeningEngine/DataSourceRepository                      
  -----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 5 listed / 5 zero-reference candidates checked by command.

These are textual reference findings, not compiler reachability or
reflection-aware dead-code proofs.

### S13.2 TODO/FIXME/@Deprecated/@Suppress

**Command:**
`grep -RInE 'TODO|FIXME|@Deprecated|@Suppress' android/app/src/main android/app/src/test android/app/src/androidTest`

  -------------------------------------------------------------------------------------------------
  ID       Location                            Marker                            Status
  -------- ----------------------------------- --------------------------------- ------------------
  MK-001   `PermissionSettingsScreen.kt:259`   `@SuppressLint("BatteryLife")`    VERIFIED-BY-CODE

  MK-002   `PulseHapticsController.kt:61`      `@Suppress("DEPRECATION")`        VERIFIED-BY-CODE

  MK-003   `ContactsViewModel.kt:59`           `@Suppress("UNUSED_PARAMETER")`   VERIFIED-BY-CODE

  MK-004   `NavGraph.kt:45`                    `@Suppress("UNUSED_PARAMETER")`   VERIFIED-BY-CODE

  MK-005   `SignalGateTheme.kt:105`            `@Suppress("UNUSED_PARAMETER")`   VERIFIED-BY-CODE

  MK-006   `DatabaseInitializer.kt:19`         `@Suppress("UNUSED_PARAMETER")`   VERIFIED-BY-CODE
  -------------------------------------------------------------------------------------------------

Coverage: 6 listed / 6 grep matches. TODO markers: ABSENT. FIXME
markers: ABSENT. `@Deprecated` annotations: ABSENT. The grep output
contains only the six suppression matches above.

## S14 Documentation/comment discrepancies

  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID      Claim/comment                Documentation location                                                                     Code evidence                        Factual difference                           Status
  ------- ---------------------------- ------------------------------------------------------------------------------------------ ------------------------------------ -------------------------------------------- ------------------
  D-001   Room schema versions         `android/app/build.gradle:134-136`                                                         `SignalGateDatabase.kt:51-52`;       Build comment refers to versions 1--3;       VERIFIED-BY-CODE
          described as 1--3                                                                                                       schema files `1.json` through        current database version and checked-in      
                                                                                                                                  `4.json`                             schema set include version 4.                

  D-002   Migration helper comment     `android/app/build.gradle:235-237`                                                         `SignalGateDatabase.kt:116-125`;     The code also declares and registers         VERIFIED-BY-CODE
          names only MIGRATION_1_2 and                                                                                            `SecureDatabase.kt:97`               MIGRATION_3_4.                               
          MIGRATION_2_3                                                                                                                                                                                             

  D-003   Bloom rehydration comment    `android/app/src/main/java/com/signalgate/pulse/di/AppModule.kt:315-320`                   `DataSourceRepository.kt:383-410`;   The current rehydration implementation reads VERIFIED-BY-CODE
          says it reads                                                                                                           `DatabaseDAOs.kt:150-151`            paged                                        
          `entryDao.getAllEntries()`                                                                                                                                   `getPhoneNumberPatternPage(limit, offset)`   
                                                                                                                                                                       results, not `getAllEntries()`.              

  D-004   Database initialization      `android/app/src/main/java/com/signalgate/pulse/di/AppModule.kt:283-289`                   `MainApplication.kt:163-198`         `MainApplication` wraps initialization in a  VERIFIED-BY-CODE
          completion is described as                                                                                                                                   2,000 ms timeout and continues after timeout 
          preceding                                                                                                                                                    with possible incomplete seeding; therefore  
          Activity/WorkManager startup                                                                                                                                 completion is not unconditional.             

  D-005   TRUTH-CF-3 test inventory    `docs/audit/TRUTH-CF-3-Audit-Register.md:3-6,22-23`                                        Current source scan: 166 JVM `@Test` The audit register identifies an earlier     VERIFIED-BY-CODE
          records 117 JVM and 46                                                                                                  annotations and 48 instrumented      snapshot (`a3bae8a…`, refreshed 2026-10-03); 
          instrumented tests                                                                                                      annotations                          its counts differ from the current archived  
                                                                                                                                                                       source snapshot.                             

  D-006   PrecedenceEngine KDoc        `android/app/src/main/java/com/signalgate/pulse/data/security/PrecedenceEngine.kt:10-36`   `CallScreeningEngine.kt:73-92`;      The current service decision path calls      VERIFIED-BY-CODE
          describes the incoming-call                                                                                             `DataSourceRepository.kt:267-327`;   CallScreeningEngine/DataSourceRepository; no 
          evaluation path                                                                                                         Koin binding `AppModule.kt:178-184`  production call site of                      
                                                                                                                                                                       `PrecedenceEngine.evaluateIncomingCall` was  
                                                                                                                                                                       found, although the class is bound in Koin.  
  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 6 listed / 6 discrepancies identified by code/comment
comparison.

## S15 Documentation inventory

**Command:** `find . -type f -name '*.md' | sort` (run against inspected
nested archive tree; repository-root Markdown files excluded).

  ---------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID        Markdown file                                          Subject/claims           Claim status          Evidence
  --------- ------------------------------------------------------ ------------------------ --------------------- -----------------------------------------------------
  DOC-001   `artifacts/crash-diagnostic-log-trace-2026-08-17.md`   Records interpretation   CLAIMED-IN-DOC-ONLY   File headings and body; source timestamp in title
                                                                   of an emulator Crash                           
                                                                   Diagnostic log, package                        
                                                                   identity, and                                  
                                                                   classification of                              
                                                                   system/Google subsystem                        
                                                                   messages.                                      

  DOC-002   `compose_metrics/ANALYSIS_GUIDE.md`                    Describes Compose        CLAIMED-IN-DOC-ONLY   File headings; workflow `metrics.yml`
                                                                   compiler metrics reports                       
                                                                   and a procedure for                            
                                                                   analyzing                                      
                                                                   stability/skippability                         
                                                                   outputs.                                       

  DOC-003   `compose_metrics/QUICK_REFERENCE.md`                   Lists commands and       CLAIMED-IN-DOC-ONLY   File headings
                                                                   thresholds for Compose                         
                                                                   metrics inspection.                            

  DOC-004   `docs/audit/TRUTH-CF-1-Inventory.md`                   Earlier inventory audit  CLAIMED-IN-DOC-ONLY   File headings; historical audit
                                                                   covering identity,                             
                                                                   build, CI, navigation,                         
                                                                   dependencies and module                        
                                                                   graph; its own title                           
                                                                   marks it generated.                            

  DOC-005   `docs/audit/TRUTH-CF-2-Behavior.md`                    Earlier behavior audit   CLAIMED-IN-DOC-ONLY   File headings; historical audit
                                                                   covering screening,                            
                                                                   decision precedence,                           
                                                                   startup, sources, sync,                        
                                                                   workers, notifications                         
                                                                   and settings.                                  

  DOC-006   `docs/audit/TRUTH-CF-3-Audit-Register.md`              Earlier audit register   CLAIMED-IN-DOC-ONLY   `docs/audit/TRUTH-CF-3-Audit-Register.md:3-6,22-23`
                                                                   containing invariants,                         
                                                                   historical test                                
                                                                   inventory, named                               
                                                                   coverage, dead-code                            
                                                                   notes and discrepancies;                       
                                                                   identifies snapshot                            
                                                                   a3bae8a and 2026-10-03                         
                                                                   refresh.                                       

  DOC-007   `tools/metrics-analysis/README.md`                     Explains the Compose     CLAIMED-IN-DOC-ONLY   File headings
                                                                   metrics analysis tool                          
                                                                   and report                                     
                                                                   inputs/outputs.                                
  ---------------------------------------------------------------------------------------------------------------------------------------------------------------------

Coverage: 7 listed / 7 Markdown files found by command.

Repository-root Markdown files were excluded from content inspection as
requested; their filenames are visible in the ZIP directory but their
contents are not used in this document.

## S16 Not Verified

  -------------------------------------------------------------------------------------------------------------------------
  ID       Item not verified                      Reason                      Access/command required to verify
  -------- -------------------------------------- --------------------------- ---------------------------------------------
  NV-001   Current resolved dependency graph for  Gradle distribution could   Working Gradle 8.9 environment;
           compile/runtime/unitTest/androidTest   not be obtained in audit    `cd android && ./gradlew :app:dependencies`
           configurations                         runtime; CI logs did not    and configuration-specific reports.
                                                  run `:app:dependencies`.    

  NV-002   Merged debug/release/pulse manifests   Only source manifest was in Run `:app:processPulseDebugMainManifest` and
                                                  archive; no merged manifest `:app:processPulseReleaseMainManifest`;
                                                  build outputs were          inspect merged manifest outputs.
                                                  supplied.                   

  NV-003   Instrumented test results for commit   Retrieved successful Pulse  A workflow run for this commit invoking
           afaa165                                Consumer CI job ran JVM     `:app:connectedPulseDebugAndroidTest` or
                                                  unit tests and lint; no     equivalent emulator job.
                                                  emulator test step in that  
                                                  job.                        

  NV-004   Physical-device behavior, telecom      No device session or device Device/emulator test session with relevant
           callback timing and Android            logs were supplied with the Android versions and logcat capture.
           version/OEM differences                archive.                    

  NV-005   Runtime SQLCipher encryption and       Source code declares        Instrumented/device runtime verification and
           Keystore hardware backing on target    SQLCipher/AndroidKeyStore   Keystore key security-level inspection.
           devices                                use; this audit did not     
                                                  inspect a running device or 
                                                  hardware-backed key         
                                                  attestation.                

  NV-006   Actual network endpoint availability   Source URLs and fallback    Controlled network retrieval of FTC mirror
           and remote source freshness            logic were inspected; no    manifest/payload and FCC endpoint, with
                                                  endpoint requests were made response metadata.
                                                  in this read-only archive   
                                                  audit.                      

  NV-007   Branch protection and required-check   Workflow files show job     GitHub repository rulesets/branch protection
           settings                               definitions but not         read access.
                                                  repository rulesets or      
                                                  branch protection state.    

  NV-008   Repository-root files and any          Explicitly excluded by the  Separate explicit authorization to inspect
           root-level build/dependency            user's root-file inspection the named root-level configuration files.
           configuration                          constraint.                 

  NV-009   Full semantic dead-code analysis       Textual grep was used;      Successful compilation plus IDE/compiler
                                                  reflection, generated       reference analysis or static-analysis report.
                                                  references and compiler     
                                                  reachability were not       
                                                  analyzed.                   

  NV-010   Exact user-facing permission rationale Request launchers and       Instrumented UI/device permission-flow
           behavior on device                     lifecycle rechecks are      execution.
                                                  present; UI behavior and OS 
                                                  permission dialogs were not 
                                                  exercised.                  

  NV-011   Per-variant release debuggable flag in Gradle source sets          Merged release manifest from a successful
           final merged manifest                  debug=true; merged release  Gradle build.
                                                  output was not generated in 
                                                  this audit environment.     

  NV-012   All root-level documentation claims    Root-level Markdown         Explicit permission to inspect
                                                  contents were not           repository-root Markdown files.
                                                  inspected.                  
  -------------------------------------------------------------------------------------------------------------------------

Coverage: 12 listed / 12 unresolved verification items enumerated.

All twelve rows in this section carry status `UNVERIFIED`; each row
records the reason and the access or command required for verification.

### Completeness statement

This SoT records the supplied committed snapshot at
`afaa165a20bdcf12f17cfea16ba3fdb9613967ad`, with repository-root file
contents excluded. All 16 sections are present. Kotlin, workflow,
manifest, DI, Room, source-lifecycle, screening, settings, security,
test-source and nested-document inventories were derived from the
inspected archive and cited with paths/lines or commands. The exact
commit's GitHub debug build, JVM unit-test task, lint and listed static
CI checks completed successfully on 2026-12-02; the release job was
skipped. Resolved dependency graphs, merged manifests, instrumented
runtime results for this commit, physical-device behavior, root-level
configuration/documentation, and other items in S16 remain explicitly
NOT VERIFIED. This document is a factual snapshot, not a claim that
every runtime or repository-level property was verified.

## Changes since snapshot

Append-only. Rows are added by `scripts/termux/pulse-record.sh` (or the automated
build process that calls it), one per `PROJECT_LEDGER.md` entry. Never edit or remove a row.

| Date | Ledger entry title | Commit | Files |
|---|---|---|---|
| 2026-12-13 | Governance consolidation on the test bed: contract, source of truth and build plan adopted, root documents archived, workflows retargeted, recording tools added | 2facd35 | Architecture-Contract.md, Source-Of-Truth.md, Build-Plan.md, README.md, docs/archive/ (moved files, index, lineage-b/), .github/workflows/ (eight edited, governance-tests.yml added), scripts/check-workflow-branches.sh, scripts/check-contract.sh, scripts/termux/, scripts/tests/, docs/manifest-register.txt (created by the hook as a baseline; AndroidManifest.xml itself is not changed) |
| 2026-12-13 | 16 KB page-size check of sqlcipher-android 4.5.5 and 4.6.1 | b135999 | PROJECT_LEDGER.md, Source-Of-Truth.md (record only) |
| 2026-12-13 | Adopt sqlcipher-android 4.6.1 as the declared dependency (16 KB page support) | 48224f8 | android/app/build.gradle; scripts/check-16kb-alignment.sh; PROJECT_LEDGER.md; Source-Of-Truth.md (record row only) |
| 2026-12-13 | CI green on sqlcipher-android 4.6.1 (commit 48224f8) | 48224f8 | PROJECT_LEDGER.md; Source-Of-Truth.md (record row only) |
| 2026-12-13 | Gate the packaged APK on 16 KB page support in Pulse Consumer CI | 6c93768 | .github/workflows/pulse-ci.yml; PROJECT_LEDGER.md; Source-Of-Truth.md (record row only) |
| 2026-12-13 | Pulse Consumer CI fails on a 16 KB regression (commit 6c93768) | 6c93768 | PROJECT_LEDGER.md; Source-Of-Truth.md (record row only) |
| 2026-12-13 | Release build runs on the test bed with R8 and the 16 KB check (commit 3cd3c70) | 3cd3c70 | .github/workflows/pulse-ci.yml; PROJECT_LEDGER.md; Source-Of-Truth.md (record row only) |
| 2026-12-15 | Follow-up push d7b2976: process-death CI PASS, release signing blocker, security review | b9de8bf | docs/SQLCIPHER-461-COMPATIBILITY-ASSESSMENT.md; PROJECT_LEDGER.md; Source-Of-Truth.md (record row only) |
| 2026-12-15 | Release run 49473682759 attempt 4 PASS and release-signing secret handling hardened | b7dbade | scripts/prepare-release-signing.sh; scripts/tests/test_signing_prep.sh; .github/workflows/pulse-ci.yml; .github/workflows/crash-diagnostic.yml; docs/SQLCIPHER-461-COMPATIBILITY-ASSESSMENT.md; Build-Plan.md; Source-Of-Truth.md; PROJECT_LEDGER.md |
| 2026-12-15 | Security review fixes: signed manifest timestamp, log redaction, action pins, manifest hardening, AAR checksum | 2a5bc3d | android/app/src/main/java/com/signalgate/pulse/data/security/ArtifactAuthenticityVerifier.kt; android/app/src/test/kotlin/com/signalgate/pulse/data/security/ArtifactAuthenticityVerifierTest.kt; android/app/src/main/java/com/signalgate/pulse/database/repositories/PendingCardRepository.kt; scripts/redact-phone-numbers.sh; scripts/capture-device-behavior.sh; scripts/verify-launch-and-capture.sh; scripts/tests/test_redaction.sh; .github/workflows/dependency-scan.yml; .github/workflows/governance-tests.yml; .github/workflows/pulse-ci.yml; scripts/check-action-pins.sh; scripts/tests/test_action_pins.sh; android/app/src/main/AndroidManifest.xml; android/app/src/main/java/com/signalgate/pulse/PhoneStateReceiver.kt; docs/manifest-register.txt; android/app/build.gradle; scripts/check-16kb-alignment.sh; scripts/tests/test_16kb_checksum.sh; docs/SQLCIPHER-461-COMPATIBILITY-ASSESSMENT.md; Build-Plan.md; Source-Of-Truth.md; PROJECT_LEDGER.md |
| 2026-12-15 | Actions evidence for 2a5bc3d: security fixes pass JVM, lint, release, emulator and mapping checks | 2a5bc3d | PROJECT_LEDGER.md; docs/SQLCIPHER-461-COMPATIBILITY-ASSESSMENT.md; Build-Plan.md; Source-Of-Truth.md |
| 2026-12-15 | R-1 AC citation mapping, R-4 repository protection check, out-of-scope triage and open owner decisions | c1a9d29 | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md; docs/SQLCIPHER-461-COMPATIBILITY-ASSESSMENT.md; scripts/check-contract.sh; .github/workflows/governance-tests.yml |
| 2026-12-15 | Committed c1a9d29, read its Actions runs, started SG-0.1 baseline evidence manifest and scope gate | c38923f | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md; evidence/sg-0.1/evidence-manifest.json; scripts/check-evidence-scope.sh; scripts/tests/test_evidence_scope.sh; .github/workflows/governance-tests.yml |
| 2026-12-16 | Committed c38923f and read its Actions runs: SG-0.1 scope step passes in CI, 166 JVM tests pass | c38923f | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-16 | Owner confirms SG-0.1 closure; gate statuses updated | 352925a | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-16 | SG-0.1 SoT closure commit fixed to 352925a; Pulse Consumer CI 49703133717 attempt 2 PASS | 352925a | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-16 | Actions runs for 83305f6 all PASS; seven workflow runs recorded | 83305f6 | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-16 | Deleted 25 branches contained in consumer-v1; protected consumer-v1 and test branch with rulesets | dff4829 | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md (record row only) |
| 2026-12-17 | Actions runs for 1958605 all PASS; seven workflow runs recorded | 1958605 | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-17 | Applied D-7 policy on consumer-v1 and protected dnc-mirror-pulse | d294e24 | .github/workflows/governance-tests.yml; .github/workflows/secret-scan.yml; .github/workflows/dependency-scan.yml; .github/workflows/pulse-ci.yml; scripts/check-workflow-branches.sh; scripts/tests/test_workflow_branches.sh; Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-17 | Actions runs for caf51db all PASS; eleven workflow runs recorded | caf51db | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | Actions runs for 03fe3f4 all PASS; 50072744150 PASS; FTC mirror sync passes under ruleset 29811103 | 03fe3f4 | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | Actions runs for cb64890 all PASS; eleven workflow runs recorded | cb64890 | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | Actions runs for 446f592 all PASS; eleven workflow runs recorded | 446f592 | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | Actions runs for 290d414: ten PASS, one FAIL (Pulse Consumer CI PR run 50266289116, Maven Central HTTP 429) | 290d414 | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | Actions runs for 7ce138d all PASS; eleven workflow runs recorded; PR 26 required checks pass on 7ce138d | 7ce138d | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | Actions runs for dc040a8 and c096718 all PASS; 22 workflow runs recorded; PR 26 checks pass on c096718 | dc040a8; c096718 | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | Replace empty gradle-wrapper.jar with the official Gradle 8.9 wrapper JAR | this commit | android/gradle/wrapper/gradle-wrapper.jar; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | SG-0.2 G2 amendment: dependency report configuration names corrected from the resolvable-configuration listing | this commit | .github/workflows/dependency-reports.yml; scripts/check-dependency-reports.sh; scripts/tests/test_dependency_reports.sh; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | SG-0.2 G2 pre-G3 checks recorded: no stale old configuration name in workflow, scripts or fixtures; unit-test/androidTest runtime classpaths not captured; androidTest report has real dependency tree; G2 gate attempt count 3; A1 delta note covers afaa165, 946b6a1 and 5e87663 | this commit | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | Push d7866b8: all 12 Actions runs PASS attempt 1; 16 KB Page Runtime external 429 on e1e963f recorded as open item and passed on d7866b8 with no rerun; evidence-scope does not cover the build-gates whitespace check | d7866b8 | PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-18 | SG-0.2 whitespace plan amendment: root .gitattributes sets evidence/sg-0.2/** -whitespace; git diff --check passes against e1e963f; evidence hashes re-verified from a fresh clone | this commit | .gitattributes; Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-19 | 9c619d4 runs recorded (12 PASS attempt 1); 9c619d4 is the verified head for G3; artifact 17280360109 is not SG-0.2 evidence; later records-only commits trigger runs not individually logged; G3 closed on owner confirmation | 9c619d4 | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-19 | SG-0.1 closure restated on owner confirmation; empty Gradle wrapper JAR note recorded; runtime-classpath exclusion and post-G4 manual Dependency Reports decision recorded | this commit | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |
| 2026-12-19 | SG-0.2 G4 declared-versus-resolved comparison prepared; 34 evidence hashes verified; mandatory red-then-green comparison test passed; 12 runs for 4866027 recorded; NV-001 remains open | this commit | Build-Plan.md; PROJECT_LEDGER.md; scripts/tests/test_sg02_comparison.sh; evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/declared-resolved-comparison.md |
| 2026-12-19 | SG-0.2 G4 corrections: room-compiler coverage gap recorded; 138-test/33-failure result provenance recorded as non-authoritative with result files not in this repo; authoritative baseline 166 tests on JDK 17 / x86_64 CI; 12 runs for 4866027 named; mutation cases added; agent-authored label confirmed | this commit | PROJECT_LEDGER.md; Source-Of-Truth.md; scripts/tests/test_sg02_comparison.sh; evidence/sg-0.2/5e87663e176e3f4e54b84334da32d134718c2986/declared-resolved-comparison.md |
| 2026-12-19 | SG-0.2 G4 CLOSED and NV-001 CLOSED on owner confirmation, effective 2026-12-19; NV-008 stays open; accepted limits: debug variant only, release coverage not-evaluated; eight groups only (19 of 222 coordinates classified); room-compiler and kotlin-gradle-plugin not captured by the reports; test runtime classpaths excluded by owner decision | this commit | Build-Plan.md; PROJECT_LEDGER.md; Source-Of-Truth.md |

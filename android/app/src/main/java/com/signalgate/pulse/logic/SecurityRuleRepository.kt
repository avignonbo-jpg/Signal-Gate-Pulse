// Keep the Pulse flavor's applicationId (com.signalgate.multipoint.pulse)
// distinct from the Kotlin package (com.signalgate.pulse). Do not let this
// file's Kotlin package or imports revert to the pre-rename com.signalgate.multipoint
// form. This file was added to consumer-v1 independently of the 2026-08-14/15
// pulse-package-rename merge, so it was never run through that rename script.
// A prior CI run caught it still declaring the old Kotlin package, which broke
// compilation for every file that depends on this one (see PROJECT_LEDGER.md,
// 2026-08-14/15 entry). If this file is ever regenerated, restored from a
// backup/snapshot, or reintroduced via a future merge, verify that its Kotlin
// package and every import still say com.signalgate.pulse before trusting it,
// even if it lands with no conflict markers — "no conflict" is not the same as
// "correct," as this incident showed.
package com.signalgate.pulse.logic

import androidx.room.withTransaction
import com.signalgate.pulse.data.security.PhoneCanonicalizer
import com.signalgate.pulse.data.security.RulePatternValidator
import com.signalgate.pulse.database.SignalGateDatabase
import com.signalgate.pulse.database.daos.UnifiedEntryDao
import com.signalgate.pulse.database.entities.UnifiedEntryEntity
import com.signalgate.pulse.database.repositories.DataSourceRepository
import com.signalgate.pulse.database.repositories.SettingRepository
import kotlinx.coroutines.CancellationException
import timber.log.Timber

/**
 * SecurityRuleRepository — Layer 5 (Application). The single authoritative
 * entry point for every decision-affecting mutation in the app, per
 * Architecture Contract §5.2 / INV-001 (Authoritative Security State).
 *
 * Phase 0.1 (Security Control-Plane Integrity): introduced to close the
 * divergence tracked as Known Violation §11.7. BlocklistRepository previously
 * wrote UnifiedEntryEntity rows directly via UnifiedEntryDao, bypassing the
 * DataSourceRepository authoritative-write and derived-index boundary used by
 * other write paths. That meant a manual block/allow could silently diverge
 * from the Bloom filter's view of the world — a direct INV-001 violation.
 *
 * All manual mutation now routes through DataSourceRepository's explicit
 * authoritative-write and post-commit rebuild APIs. SecurityRuleRepository
 * does not duplicate that pairing — it is a thin, explicit application-boundary
 * wrapper around it, so "which classes may write decision-affecting state" has
 * exactly one answer instead of two.
 *
 * Call flow (§5.2): UI → ViewModel → SecurityRuleRepository →
 * DataSourceRepository → authoritative DAO write → committed-state Bloom rebuild.
 * No repository, ViewModel, receiver, or worker outside this class should call
 * UnifiedEntryDao.insertEntry() directly for a manual/user-facing rule.
 */
class SecurityRuleRepository(
    private val dataSourceRepository: DataSourceRepository,
    private val database: SignalGateDatabase,
    private val unifiedEntryDao: UnifiedEntryDao,
    private val settingRepository: SettingRepository
) {

    @Volatile
    private var cachedManualSourceId: Int? = null

    private suspend fun manualSourceId(): Int {
        cachedManualSourceId?.let { return it }
        val resolved = settingRepository.getSettingValue("manual_source_id")?.toIntOrNull()
            ?: throw IllegalStateException(
                "manual_source_id not found in settings — DatabaseInitializer.seedRequiredSources() " +
                    "must run before SecurityRuleRepository is used."
            )
        cachedManualSourceId = resolved
        return resolved
    }

    /**
     * Adds a manual block rule through the authoritative-write boundary, then
     * rebuilds Bloom-derived indexes after the write completes.
     *
     * `reason` is passed RAW. DataSourceRepository's authoritative insert sanitizes
     * category/metadata internally via SanitizationEngine.sanitizeTextField(),
     * which is NOT idempotent (its quote-escaping doubles up on repeat
     * application). Do not pre-sanitize here — that would double-escape and
     * corrupt the stored reason text. This mirrors the exact caveat
     * BlocklistRepository used to document for its own (now-removed) direct
     * DAO write.
     */
    suspend fun addManualBlock(phoneNumber: String, reason: String = "Manual Block") {
        val canonical = requireCanonical(phoneNumber)
        removeConflictingRules(canonical, oppositeAction = "ALLOW")
        dataSourceRepository.insertEntriesAuthoritative(
            listOf(
                UnifiedEntryEntity(
                    phoneNumber = canonical,
                    action = "BLOCK",
                    sourceId = manualSourceId(),
                    category = "Manual",
                    confidence = 100,
                    metadata = reason
                )
            )
        )
        dataSourceRepository.rebuildDerivedIndexes()
    }

    /**
     * Adds a manual prefix BLOCK rule. The prefix is validated as a canonical
     * E.164 prefix (4–15 digits, no wildcards or whitespace) before it reaches
     * the authoritative write boundary. Confidence >= 70 maps to
     * HEURISTIC_BLOCK; lower confidence maps to HEURISTIC_FLAG/SCREEN.
     */
    suspend fun addManualBlockPattern(
        prefix: String,
        reason: String = "Manual Block Pattern",
        confidence: Int = 100
    ) {
        val canonicalPrefix = RulePatternValidator.canonicalPrefixOrNull(prefix)
            ?: throw IllegalArgumentException("Invalid block pattern prefix")
        dataSourceRepository.insertEntriesAuthoritative(
            listOf(
                UnifiedEntryEntity(
                    phoneNumber = canonicalPrefix,
                    action = "BLOCK",
                    sourceId = manualSourceId(),
                    isPattern = true,
                    category = "Manual",
                    confidence = confidence,
                    metadata = reason
                )
            )
        )
        dataSourceRepository.rebuildDerivedIndexes()
    }

    /** See addManualBlock() doc — same authoritative-write / raw-reason rules apply. */
    suspend fun addManualAllow(phoneNumber: String, reason: String = "Manual Allow") {
        val canonical = requireCanonical(phoneNumber)
        removeConflictingRules(canonical, oppositeAction = "BLOCK")
        dataSourceRepository.insertEntriesAuthoritative(
            listOf(
                UnifiedEntryEntity(
                    phoneNumber = canonical,
                    action = "ALLOW",
                    sourceId = manualSourceId(),
                    category = "Manual",
                    confidence = 100,
                    metadata = reason
                )
            )
        )
        dataSourceRepository.rebuildDerivedIndexes()
    }

    private fun requireCanonical(raw: String): String =
        PhoneCanonicalizer.canonicalE164OrNull(raw)
            ?: throw IllegalArgumentException("Invalid phone number for a manual rule")

    /**
     * A new explicit manual decision replaces any earlier manual or contacts
     * decision for the same number in the opposite direction. The exact-match
     * query also ranks BLOCK ahead of ALLOW at equal source priority.
     */
    private suspend fun removeConflictingRules(canonicalNumber: String, oppositeAction: String) {
        val contactsId = settingRepository.getSettingValue("contacts_source_id")?.toIntOrNull()
        val sourceIds = listOfNotNull(manualSourceId(), contactsId)
        unifiedEntryDao.deleteEntriesByNumberActionAndSources(
            phoneNumber = canonicalNumber,
            action = oppositeAction,
            sourceIds = sourceIds
        )
    }

    /**
     * Adds an allow rule imported from the contacts provider while preserving
     * the dedicated contacts source attribution. The write still passes through
     * DataSourceRepository's authoritative insert, followed by an explicit
     * post-commit derived-index rebuild.
     */
    suspend fun addContactAllow(phoneNumber: String, sourceId: Int, displayName: String) {
        val canonical = requireCanonical(phoneNumber)
        dataSourceRepository.insertEntriesAuthoritative(
            listOf(
                UnifiedEntryEntity(
                    phoneNumber = canonical,
                    action = "ALLOW",
                    sourceId = sourceId,
                    category = "Contact",
                    confidence = 100,
                    metadata = displayName
                )
            )
        )
        dataSourceRepository.rebuildDerivedIndexes()
    }

    /**
     * Batched counterpart to [addContactAllow] for bulk contact import (onboarding's
     * "Select All" / multi-select path). [addContactAllow] rebuilds both bloom
     * filters via a full-table rescan on every call — correct for a single
     * occasional action, but calling it once per contact in a loop means N full
     * table rescans for N contacts, which is what made onboarding's contact import
     * silently take many seconds with no visible error. This inserts the whole
     * batch in one authoritative write and rebuilds the derived indexes exactly
     * once afterward, matching the pattern replaceSourceSnapshot() already uses
     * for external-source imports.
     */
    suspend fun addContactsAllowBatch(
        contacts: List<Pair<String, String>>, // phoneNumber to displayName
        sourceId: Int
    ) {
        if (contacts.isEmpty()) return
        val canonicalContacts = contacts.mapNotNull { (phoneNumber, displayName) ->
            val canonical = PhoneCanonicalizer.canonicalE164OrNull(phoneNumber) ?: return@mapNotNull null
            canonical to displayName
        }
        if (canonicalContacts.isEmpty()) return
        dataSourceRepository.insertEntriesAuthoritative(
            canonicalContacts.map { (phoneNumber, displayName) ->
                UnifiedEntryEntity(
                    phoneNumber = phoneNumber,
                    action = "ALLOW",
                    sourceId = sourceId,
                    category = "Contact",
                    confidence = 100,
                    metadata = displayName
                )
            }
        )
        dataSourceRepository.rebuildDerivedIndexes()
    }

    /**
     * Removes a manual rule. This is the one path that legitimately bypasses
     * DataSourceRepository's insertion boundary: BloomFilterEngine supports insertion only, not
     * deletion (a normal Bloom filter property, not a bug — see
     * DataSourceRepository.rehydrateBloomFilters()). A deleted rule simply
     * lingers as a possible false-positive in the Bloom filter until the
     * next rehydration; that's safe because a Bloom false positive only ever
     * triggers an extra, correct Room read — it can never produce a false
     * ALLOW/BLOCK. So INV-001 (no derived-index divergence may change a
     * decision) still holds even though this write skips insertEntry().
     */
    suspend fun removeRule(phoneNumber: String) {
        val canonical = PhoneCanonicalizer.canonicalE164OrNull(phoneNumber) ?: return
        unifiedEntryDao.deleteEntryByNumberAndSource(canonical, manualSourceId())
    }

    suspend fun getAllUserRules(): List<UnifiedEntryEntity> =
        unifiedEntryDao.getAllBySource(manualSourceId())

    /**
     * Phase 0.4 / INV-002: replace one external source as an atomic snapshot.
     *
     * The attempt timestamp is deliberately recorded before the transaction so
     * a failed candidate is observable as attempted. The active entries and
     * accepted timestamp change only inside the Room transaction; any failure
     * rolls the replacement back and preserves the last-known-good entry set.
     * Bloom filters are rebuilt only after commit, so a failed transaction never
     * replaces the derived view of the prior active snapshot.
     */
    suspend fun replaceSourceSnapshot(
        sourceId: Int,
        entries: List<UnifiedEntryEntity>,
        metadata: SnapshotMetadata = SnapshotMetadata(acceptedRecordCount = entries.size),
        attemptTimestamp: Long? = null
    ): SnapshotActivationResult {
        val attemptTime = attemptTimestamp ?: System.currentTimeMillis()
        return try {
            if (attemptTimestamp == null) {
                val updatedRows = database.sourceDao().recordSyncAttempt(sourceId, attemptTime)
                check(updatedRows == 1) {
                    "Sync attempt was not recorded for source $sourceId (updatedRows=$updatedRows)"
                }
            }
            check(entries.isNotEmpty()) {
                "Snapshot activation rejected: candidate contains no accepted records"
            }
            database.withTransaction {
                unifiedEntryDao.deleteEntriesBySourceId(sourceId)
                dataSourceRepository.insertEntriesAuthoritative(entries)
                database.sourceDao().recordSnapshotAccepted(
                    id = sourceId,
                    timestamp = attemptTime,
                    entriesCount = metadata.acceptedRecordCount,
                    snapshotVersion = metadata.version,
                    snapshotHash = metadata.hash
                )
            }

            // This call is intentionally outside the transaction. The Room commit
            // above establishes authoritative state before any Bloom mutation.
            try {
                dataSourceRepository.rebuildDerivedIndexes()
            } catch (e: Exception) {
                Timber.e(e, "Snapshot accepted but Bloom rebuild deferred for source $sourceId")
            }
            SnapshotActivationResult.Accepted
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            database.sourceDao().recordSyncFailure(
                id = sourceId,
                state = if (e.message?.startsWith("Snapshot activation rejected") == true) {
                    SourceLifecycleState.REJECTED.name
                } else {
                    SourceLifecycleState.FAILED.name
                },
                reason = e.message ?: "Snapshot activation failed",
                timestamp = System.currentTimeMillis()
            )
            Timber.e(e, "Snapshot replace failed for source $sourceId — last-known-good preserved")
            SnapshotActivationResult.Failed(e)
        }
    }

    /**
     * Replaces an external source from bounded parser batches inside one
     * authoritative Room transaction. The producer may suspend between batches,
     * but no batch is committed independently and any producer/parser failure
     * rolls back the complete candidate. Bloom is rebuilt only after commit.
     */
    suspend fun replaceSourceSnapshotBatched(
        sourceId: Int,
        snapshotVersion: String? = null,
        snapshotHash: String? = null,
        attemptTimestamp: Long? = null,
        produceBatches: suspend (suspend (List<UnifiedEntryEntity>) -> Unit) -> Unit
    ): SnapshotActivationResult {
        val attemptTime = attemptTimestamp ?: System.currentTimeMillis()
        return try {
            if (attemptTimestamp == null) {
                val updatedRows = database.sourceDao().recordSyncAttempt(sourceId, attemptTime)
                check(updatedRows == 1) {
                    "Sync attempt was not recorded for source $sourceId (updatedRows=$updatedRows)"
                }
            }
            var acceptedCount = 0
            database.withTransaction {
                unifiedEntryDao.deleteEntriesBySourceId(sourceId)
                produceBatches { batch ->
                    check(batch.isNotEmpty()) { "Snapshot activation rejected: empty batch" }
                    dataSourceRepository.insertEntriesAuthoritative(batch)
                    acceptedCount += batch.size
                }
                check(acceptedCount > 0) {
                    "Snapshot activation rejected: candidate contains no accepted records"
                }
                database.sourceDao().recordSnapshotAccepted(
                    id = sourceId,
                    timestamp = attemptTime,
                    entriesCount = acceptedCount,
                    snapshotVersion = snapshotVersion,
                    snapshotHash = snapshotHash
                )
            }
            try {
                dataSourceRepository.rebuildDerivedIndexes()
            } catch (e: Exception) {
                Timber.e(e, "Batched snapshot accepted but Bloom rebuild deferred for source $sourceId")
            }
            SnapshotActivationResult.Accepted
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            database.sourceDao().recordSyncFailure(
                id = sourceId,
                state = if (e.message?.startsWith("Snapshot activation rejected") == true) {
                    SourceLifecycleState.REJECTED.name
                } else {
                    SourceLifecycleState.FAILED.name
                },
                reason = e.message ?: "Batched snapshot activation failed",
                timestamp = System.currentTimeMillis()
            )
            Timber.e(e, "Batched snapshot replace failed for source $sourceId — last-known-good preserved")
            SnapshotActivationResult.Failed(e)
        }
    }

    /** Last accepted signed-manifest timestamp for a source, used as a replay floor. */
    suspend fun getLastAcceptedSignedAt(sourceId: Int): String? =
        settingRepository.getSettingValue("source_${sourceId}_last_signed_at")

    /** Stores the signed-manifest timestamp after the signed snapshot is accepted. */
    suspend fun recordAcceptedSignedAt(sourceId: Int, signedAt: String) {
        settingRepository.setSetting("source_${sourceId}_last_signed_at", signedAt)
    }

    /** Marks a source as syncing before any network or parser work begins. */
    suspend fun beginSourceSync(sourceId: Int): Long {
        val timestamp = System.currentTimeMillis()
        val updatedRows = database.sourceDao().recordSyncAttempt(sourceId, timestamp)
        check(updatedRows == 1) {
            "Sync could not begin for source $sourceId (updatedRows=$updatedRows)"
        }
        return timestamp
    }

    /** Restores a source to healthy after a valid unchanged signed snapshot is accepted as a no-op. */
    suspend fun recordSourceUnchanged(sourceId: Int) {
        val timestamp = System.currentTimeMillis()
        val updatedRows = database.sourceDao().recordSyncUnchanged(sourceId, timestamp)
        check(updatedRows == 1) {
            "Unchanged sync could not be recorded for source $sourceId (updatedRows=$updatedRows)"
        }
    }

    /** Records a pre-activation rejection or fetch failure without touching entries. */
    suspend fun recordSourceFailure(
        sourceId: Int,
        state: SourceLifecycleState,
        reason: String
    ) {
        database.sourceDao().recordSyncFailure(
            id = sourceId,
            state = state.name,
            reason = reason,
            timestamp = System.currentTimeMillis()
        )
    }

}

sealed interface SnapshotActivationResult {
    data object Accepted : SnapshotActivationResult
    data class Failed(val cause: Exception) : SnapshotActivationResult
}

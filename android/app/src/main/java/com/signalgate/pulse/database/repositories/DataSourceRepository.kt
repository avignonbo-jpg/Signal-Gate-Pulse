package com.signalgate.pulse.database.repositories

import com.signalgate.pulse.StartupDiagnostics
import com.signalgate.pulse.data.security.BloomFilterEngine
import com.signalgate.pulse.data.security.PhoneCanonicalizer
import com.signalgate.pulse.data.security.RulePatternValidator
import com.signalgate.pulse.data.security.SanitizationEngine
import java.util.concurrent.atomic.AtomicLong
import com.signalgate.pulse.database.daos.SourceDao
import com.signalgate.pulse.database.daos.UnifiedEntryDao
import com.signalgate.pulse.database.entities.SourceEntity
import com.signalgate.pulse.database.entities.SourceType
import com.signalgate.pulse.database.entities.UnifiedEntryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * DataSourceRepository — single source of truth for data source and entry operations.
 *
 * Phase 2.6 — Source conflict resolution:
 * getCallDecision() now uses priority-ordered DAO queries (join with sources table)
 * so that when multiple sources disagree on a number, the highest-priority source
 * wins. MANUAL source is seeded at priority 100 by DatabaseInitializer — user
 * decisions always beat external sources regardless of source type.
 *
 * Conflict resolution hierarchy (highest priority wins at each tier):
 *   Tier 1: ALLOW entries in priority order — if highest-priority source ALLOWs, allow.
 *   Tier 2: BLOCK entries in priority order — first BLOCK after any ALLOW check.
 *   Tier 3: Pattern/prefix entries in priority order.
 *   Default: ALLOW (no rule matched).
 *
 * The MANUAL source (priority 100) always outranks federal sources (priority 85–90),
 * so a user's explicit "not spam" overturn is never overridden by a federal list.
 *
 * Bloom fast-pass (this session):
 * getCallDecision() now checks two BloomFilterEngine instances before touching
 * Room at all — [bloomFilter] for exact phone numbers, [patternBloomFilter] for
 * block-pattern prefixes (see patternPrefixes()). Both are populated at
 * the explicit post-commit rebuild path in this class, so every manual rule,
 * contacts import, and federal sync (CSV or FTC JSON API) can update the filters
 * only after its authoritative DB write has completed.
 *
 * Bloom filters never produce false negatives, only false positives. That means:
 *   - A "not present" bloom result is a hard guarantee — safe to skip the DB read.
 *   - A "might be present" bloom result is NOT a decision — it only means "go
 *     check the real DB", exactly like today. The DB result is always authoritative;
 *     the bloom filters only ever skip reads, never skip or override a decision.
 *
 * Because BloomFilterEngine is an in-memory BitSet, it is empty on every fresh
 * process — see rehydrateBloomFilters() for how it gets refilled.
 *
 * Rehydration readiness (revised this session): rehydration runs on a
 * background coroutine kicked off from MainApplication, NOT inside
 * AppModule.initializeDatabase()'s startup path. Unlike
 * DatabaseInitializer.seedRequiredSources() — which IS binding, because
 * getCallDecision() and SecurityRuleRepository structurally depend on the
 * MANUAL source row existing — the bloom filters are a pure read-skip
 * optimization. getCallDecision() is fully correct with empty filters, just
 * not yet fast, so there's no correctness reason to block startup (and, on a
 * cold CallScreeningService-triggered process spawn, block answering a real
 * incoming call) on a rebuild that scales with total row count, up to the
 * 500,000-element capacity BloomFilterEngine is sized for.
 *
 * [bloomReady] tracks this: false until rehydration completes, during which
 * getCallDecision() skips the fast-pass check entirely and queries Room
 * directly — identical to how this class behaved before bloom filters
 * existed. Never incorrect, just not optimized yet.
 */
class DataSourceRepository(
    private val sourceDao: SourceDao,
    private val entryDao: UnifiedEntryDao,
    private val bloomFilter: BloomFilterEngine,
    private val patternBloomFilter: BloomFilterEngine
) {
    companion object {
        /**
         * Phase 0.3 (Security Control-Plane Integrity — source lifecycle
         * semantics, Architecture Contract §7 / INV-008): source *types* that
         * may never be deleted via deleteSource(), only their entries.
         *
         * "MANUAL" covers BOTH seeded protected sources — DatabaseInitializer
         * seeds "Manual User Rules" (manual_source_id) and "Contacts Allow
         * List" (contacts_source_id) with the same type = "MANUAL", distinguished
         * only by name/pathOrUrl, not by a separate type value. Guarding on
         * type therefore protects both with one check, and keeps working even
         * if a source's numeric id changes (e.g. reseeded on a fresh install).
         *
         * "FTC" / "FCC" are federal sources (see ReliableSourceManager):
         * disableable via toggleSourceEnabled(), but never deletable.
         *
         * Deliberately NOT included: "CSV", "XLSX", "URL", or any other future
         * type — those identify user-created sources, which the contract
         * allows to be either disabled or deleted.
         */
        val PROTECTED_SOURCE_TYPES: Set<String> = SourceType.values()
            .map { it.persistedValue }
            .toSet()

        /**
         * Page size for rehydrateBloomFilters()'s paged read: large enough
         * that the per-page query overhead is negligible next to 500,000 rows,
         * small enough that one page is never itself a meaningful allocation
         * spike.
         */
        private const val REHYDRATION_PAGE_SIZE = 1_000

        /** Maximum number of pattern/prefix rows accepted in one authoritative write batch. */
        const val MAX_PATTERN_RULES = 50_000
    }

    @Volatile
    private var bloomReady = false

    // Serializes rebuilds and lets a rebuild detect a write that landed while it
    // was paging. Without this, a stale rebuild could set bloomReady=true after
    // a concurrent insert had already set it false, hiding the new rule.
    private val bloomRebuildMutex = Mutex()
    private val bloomGeneration = AtomicLong(0L)

    fun getAllSources(): Flow<List<SourceEntity>> = sourceDao.getAllSources()

    fun getEnabledSources(): Flow<List<SourceEntity>> = sourceDao.getEnabledSources()

    fun getSourceCount(): Flow<Int> = sourceDao.getSourceCount()

    fun getEnabledSourceCount(): Flow<Int> =
        getAllSources().map { sources -> sources.count { it.isEnabled } }

    suspend fun getSourceById(id: Int): SourceEntity? = sourceDao.getSourceById(id)

    /**
     * Looks up a source by exact name. One-shot suspend query — never use
     * getAllSources().collect{} for this; that Flow never completes.
     */
    suspend fun getSourceByName(name: String): SourceEntity? = sourceDao.getSourceByName(name)

    suspend fun insertSource(source: SourceEntity): Long = sourceDao.insertSource(source)

    /** Insert a source if its unique name is not already persisted; returns -1 on conflict. */
    suspend fun insertSourceIfAbsent(source: SourceEntity): Long = sourceDao.insertSourceIfAbsent(source)

    suspend fun updateSource(source: SourceEntity) = sourceDao.updateSource(source)

    /**
     * Deletes a non-protected source by its persisted ID. A caller-supplied
     * protected type is rejected before any DAO access. Otherwise, the DAO uses
     * one conditional DELETE against the persisted row, so a forged copy with
     * the same ID cannot change the protection decision. If no row is affected,
     * the follow-up lookup is used only to classify the result: a persisted
     * protected row throws [ProtectedSourceDeletionException], while a missing
     * ID is an idempotent no-op.
     *
     * Deleting a source cascades to its unified_entries and sync_history rows;
     * protected source types must therefore remain undeletable, while federal
     * sources may still be disabled through [toggleSourceEnabled].
     */
    suspend fun deleteSource(source: SourceEntity) {
        if (SourceType.fromPersisted(source.type)?.persistedValue in PROTECTED_SOURCE_TYPES) {
            throw ProtectedSourceDeletionException(source)
        }

        val deletedRows = sourceDao.deleteIfNotProtected(
            source.id,
            PROTECTED_SOURCE_TYPES.toList()
        )
        if (deletedRows > 0) return

        val persisted = sourceDao.getSourceById(source.id) ?: return
        if (SourceType.fromPersisted(persisted.type)?.persistedValue in PROTECTED_SOURCE_TYPES) {
            throw ProtectedSourceDeletionException(persisted)
        }
    }

    suspend fun toggleSourceEnabled(sourceId: Int, isEnabled: Boolean) =
        sourceDao.updateSourceEnabled(sourceId, isEnabled)

    suspend fun getEntryCountBySourceId(sourceId: Int): Int =
        entryDao.getEntryCountBySourceId(sourceId)

    fun observeEntryCountBySourceId(sourceId: Int): Flow<Int> =
        entryDao.observeEntryCountBySourceId(sourceId)

    fun getTotalEntryCount(): Flow<Int> = entryDao.getTotalEntryCount()

    fun getEnabledSourcesEntryCount(): Flow<Int> =
        getEnabledSources().map { sources -> sources.sumOf { it.entriesCount } }

    suspend fun getAllEntries(): List<UnifiedEntryEntity> = entryDao.getAllEntries()

    /**
     * Security fix (audit finding): this is the single write chokepoint every
     * UnifiedEntryEntity insert funnels through (federal sync, CSV/XLSX import,
     * contacts allowlist, manual block/allow via RecentCallsViewModel). It must
     * never trust the caller to have sanitized first — normalizePhoneNumber()
     * now routes through SanitizationEngine.sanitizePhoneNumber() (previously a
     * private duplicate regex that never touched SanitizationEngine at all), and
     * category/metadata — the only free-text fields on this entity, and the ones
     * that can carry externally-sourced text such as a Contacts-provider display
     * name — are run through SanitizationEngine.sanitizeTextField().
     *
     * sanitizeTextField() is NOT idempotent (its SQL quote-escaping doubles up
     * on repeated application), so it must be applied exactly once. No current
     * caller pre-sanitizes category/metadata before calling
     * insertEntriesAuthoritative(), so sanitizing here — once, centrally — is safe.
     * Do not also sanitize these fields at call sites that go through this method.
     *
     * Bloom state is deliberately not mutated here. Callers must invoke
     * [rebuildDerivedIndexes] only after the authoritative write or surrounding
     * Room transaction has completed successfully.
     */
    /**
     * Inserts a batch into the authoritative Room store only. This method never
     * mutates Bloom state and is safe to call inside a surrounding Room transaction.
     */
    suspend fun insertEntriesAuthoritative(entries: List<UnifiedEntryEntity>) {
        if (entries.isEmpty()) return

        val patternCount = entries.count { it.isPattern }
        require(patternCount <= MAX_PATTERN_RULES) {
            "Authoritative rule write rejected: pattern set exceeds cap of $MAX_PATTERN_RULES"
        }

        val canonicalEntries = entries.map { entry ->
            val canonical = if (entry.isPattern) {
                RulePatternValidator.canonicalPrefixOrNull(entry.phoneNumber)
            } else {
                PhoneCanonicalizer.canonicalE164OrNull(entry.phoneNumber)
            }
            require(canonical != null) {
                if (entry.isPattern) {
                    "Authoritative rule write rejected: invalid pattern prefix in batch of ${entries.size}"
                } else {
                    "Authoritative rule write rejected: invalid phone number in batch of ${entries.size}"
                }
            }
            entry.copy(
                phoneNumber = canonical,
                category = entry.category?.let { SanitizationEngine.sanitizeTextField(it) },
                metadata = entry.metadata?.let { SanitizationEngine.sanitizeTextField(it) }
            )
        }

        bloomReady = false
        bloomGeneration.incrementAndGet()
        entryDao.insertEntries(canonicalEntries)
    }

    /**
     * Rebuilds Bloom-derived indexes from the committed authoritative Room state.
     * Call this only after the transaction containing the corresponding DB writes
     * has completed successfully. If rebuilding fails, the DB remains authoritative
     * and [bloomReady] stays false, so reads safely fall back to Room.
     */
    suspend fun rebuildDerivedIndexes() {
        rehydrateBloomFilters()
    }

    suspend fun deleteEntry(entry: UnifiedEntryEntity) = entryDao.deleteEntry(entry)

    /**
     * Phase 2.6 — Priority-respecting call decision.
     *
     * Decision steps in order:
     *
     * 1. Normalize the number. Empty after normalization → default ALLOW.
     *
     * 2. Fetch all entries for this number joined with source priority, ordered
     *    highest priority first (findEntriesByPhoneNumberWithPriority). Walk the
     *    list in order:
     *    — First ALLOW entry wins immediately (highest-priority ALLOW).
     *    — First BLOCK entry wins if no ALLOW entry outranks it.
     *    This correctly handles: user marks not-spam (MANUAL priority 100 ALLOW)
     *    while federal list has it BLOCK (priority 85) → ALLOW wins.
     *    User-approved ALLOW entries from MANUAL sources stay active even when
     *    their source is disabled, so a switched-off Contacts Allow List cannot
     *    let a pattern or external block shadow a VIP.
     *
     * 3. Pattern/prefix check with priority ordering. Only reached if step 2
     *    found no exact match. Highest-priority pattern wins.
     *
     * 4. Default: ALLOW.
     *
     * Source labels in CallDecision.source:
     *   "manual_allow"  → Tier 1 ALLOWLISTED in CallScreeningEngine
     *   "manual_block"  → Tier 2 FEDERAL_BLOCK
     *   "aggregated"    → Tier 2 FEDERAL_BLOCK (external source)
     *   "pattern"       → Tier 3/4 depending on confidence in CallScreeningEngine
     *   "default"       → Tier 5 CLEAN_UNKNOWN
     *
     * Bloom fast-pass (this session): Step 1.5, below, runs before Step 2, but
     * only if [bloomReady] — see class doc for why rehydration is allowed to
     * still be in progress (or not yet started) at any given call, and why
     * that's safe. If neither bloom filter can possibly contain this number,
     * both Room reads (Step 2's exact lookup and Step 3's pattern query) are
     * skipped entirely and this returns the same "default" ALLOW that Step 4
     * would have produced anyway — this is a read-skip optimization, not a
     * new decision path.
     */
    suspend fun getCallDecision(rawNumber: String): CallDecision {
        val normalized = PhoneCanonicalizer.canonicalE164OrNull(rawNumber)
            ?: return CallDecision("ALLOW", "Invalid number", 0, "default")


        // Step 1.5: bloom fast-pass. See class doc + patternPrefixes() for
        // why a negative result is a guarantee, not a guess — but only once
        // rehydration has actually finished. Not ready yet → behave exactly as
        // if bloom filters didn't exist (always fall through to Room below).
        val candidatePatternPrefixes = patternPrefixes(normalized)
        val mightHaveExactEntry = !bloomReady || bloomFilter.mightContain(normalized)
        val mightMatchPattern = candidatePatternPrefixes.isNotEmpty() &&
            (!bloomReady || candidatePatternPrefixes.any { patternBloomFilter.mightContain(it) })
        if (!mightHaveExactEntry && !mightMatchPattern) {
            return CallDecision("ALLOW", "No rule matched (bloom fast-pass)", 0, "default")
        }

        // Step 2: exact-match lookup with priority ordering
        val exactMatches = if (mightHaveExactEntry) {
            entryDao.findEntriesByPhoneNumberWithPriority(normalized)
        } else {
            emptyList()
        }

        // Walk priority-ordered list — first entry determines the decision
        for (entry in exactMatches) {
            return when (entry.action) {
                "ALLOW" -> CallDecision(
                    action = "ALLOW",
                    reason = "Allow list (source priority ${entry.sourceId})",
                    confidence = entry.confidence ?: 100,
                    source = "manual_allow"
                )
                "BLOCK" -> CallDecision(
                    action = "BLOCK",
                    reason = entry.metadata ?: "Block list",
                    confidence = entry.confidence ?: 85,
                    source = if (isManualSource(entry.sourceId)) "manual_block" else "aggregated"
                )
                else -> continue
            }
        }

        // Step 3: pattern/prefix check with priority ordering
        if (mightMatchPattern) {
            // Bloom only answers whether a prefix may exist. SQLite performs
            // the bounded prefix selection so large pattern datasets are not
            // materialized into the screening service process.
            val matchedPattern = entryDao
                .findMatchingBlockPatternsForPrefixes(candidatePatternPrefixes)
                .firstOrNull()
            if (matchedPattern != null) {
                return CallDecision(
                    action = "BLOCK",
                    reason = "Pattern: ${matchedPattern.phoneNumber}",
                    confidence = matchedPattern.confidence ?: 85,
                    source = "pattern"
                )
            }
        }

        return CallDecision("ALLOW", "No rule matched", 0, "default")
    }

    /**
     * Bloom-backed prefix check for pattern/prefix block rules (Step 3's guard).
     *
     * BloomFilterEngine only supports exact-membership tests, but block patterns
     * are matched by normalized.startsWith(pattern) — a prefix relation, not
     * equality. To use a bloom filter safely for this without introducing false
     * negatives, insertEntry() stores the *pattern string itself* (e.g. "+1900")
     * as a member of [patternBloomFilter] — not the numbers it would match. Here,
     * the check is flipped: every valid candidate prefix of the incoming number
     * (4–15 digits) is tested for exact membership. If "+1900" was ever inserted
     * as a pattern, the prefix "+1900" of an incoming "+19005551234" call is an
     * exact string match, and a bloom filter cannot miss an exact match that was
     * actually inserted — so a "no prefix matched" result here is a hard
     * guarantee that Step 3's DB query would find nothing.
     *
     * The reverse isn't guaranteed: a hit may be a false positive on a prefix
     * that was never actually inserted (~2% by design). That's fine — a hit just
     * means "don't skip Step 3's DB query", exactly as if bloom weren't involved.
     *
     * Bounded to at most 12 candidate prefixes (4–15 digits), so worst case is
     * cheap hash computations — far cheaper than the DB query it's guarding.
     */
    private fun patternPrefixes(normalized: String): List<String> {
        if (!normalized.startsWith("+")) return emptyList()
        val digits = normalized.length - 1
        if (digits < RulePatternValidator.MIN_DIGITS) return emptyList()
        val maxDigits = minOf(digits, RulePatternValidator.MAX_DIGITS)
        return (RulePatternValidator.MIN_DIGITS..maxDigits).map { length ->
            normalized.substring(0, length + 1)
        }
    }

    /**
     * Rehydrates both bloom filters from the DB.
     *
     * BloomFilterEngine is an in-memory BitSet — it comes back empty on every
     * fresh process, including a cold start triggered directly by a
     * CallScreeningService callback before any Activity exists.
     *
     * Runs off the startup-blocking path (see class doc) — called from a
     * background coroutine launched in MainApplication, after
     * AppModule.initializeDatabase() completes, not inside it. [bloomReady]
     * is set false for the ENTIRE clear+rebuild window, not just before it
     * starts: between clear() and the last insert(), the filters read as
     * "nothing present," which is only a safe signal to trust once the
     * rebuild is actually done. getCallDecision() checks [bloomReady] before
     * trusting either filter, so a call arriving mid-rehydration just queries
     * Room directly — never an incorrect skip.
     *
     * Safe to call more than once (e.g. a defensive re-call) without
     * double-inserting, since both filters are cleared first.
     *
     * Reads via entryDao.getPhoneNumberPatternPage() in REHYDRATION_PAGE_SIZE
     * pages rather than entryDao.getAllEntries() — the latter pulled every
     * column of every row into one in-memory List before this loop could
     * process a single entry, a multi-hundred-thousand-object spike at scale
     * since this runs not just at startup but after every manual rule change
     * (SecurityRuleRepository) and every sync batch through
     * SecurityRuleRepository. Paging
     * keeps peak heap bounded regardless of table size; see the DAO method's
     * doc for why ORDER BY id makes paging safe against concurrent writes.
     */
    suspend fun rehydrateBloomFilters() = bloomRebuildMutex.withLock {
        StartupDiagnostics.mark(StartupDiagnostics.Event.BLOOM_REHYDRATION_BEGIN)
        val generation = bloomGeneration.incrementAndGet()
        bloomReady = false
        bloomFilter.clear()
        patternBloomFilter.clear()

        var offset = 0
        while (true) {
            val page = entryDao.getPhoneNumberPatternPage(REHYDRATION_PAGE_SIZE, offset)
            if (page.isEmpty()) break
            for (row in page) {
                if (row.isPattern) {
                    patternBloomFilter.insert(row.phoneNumber)
                } else {
                    bloomFilter.insert(row.phoneNumber)
                }
            }
            offset += page.size
        }

        if (bloomGeneration.get() == generation) {
            bloomReady = true
        }
        StartupDiagnostics.mark(StartupDiagnostics.Event.BLOOM_READY)
    }

    /**
     * Determines if a sourceId belongs to a MANUAL source (user-created rules).
     * MANUAL sources have sourceId stored in SettingEntry under "manual_source_id".
     * For the decision label, we use a heuristic: MANUAL sources are seeded at
     * priority 100 by DatabaseInitializer. A source with priority 100 is MANUAL.
     * This avoids an extra DAO call per decision on the hot screening path.
     *
     * If the source can't be resolved, we conservatively label it "aggregated"
     * (external source) rather than "manual_block" — this means the engine will
     * still block but won't apply the FEDERAL_BLOCK tier treatment.
     */
    private suspend fun isManualSource(sourceId: Int): Boolean {
        return SourceType.fromPersisted(sourceDao.getSourceById(sourceId)?.type ?: "") == SourceType.MANUAL
    }

    data class CallDecision(
        val action: String,
        val reason: String,
        val confidence: Int,
        val source: String
    )
}

/**
 * Thrown by [DataSourceRepository.deleteSource] when a protected source is
 * targeted. Per Architecture Contract §7 / INV-008, MANUAL sources (including
 * Contacts Allow List, which is stored as type MANUAL) and federal FTC/FCC
 * sources may never be deleted; federal sources may still be disabled. The
 * Sources screen catches this exception and presents a source-action error.
 */
class ProtectedSourceDeletionException(source: SourceEntity) : IllegalStateException(
    "Source '${source.name}' (id=${source.id}, type=${source.type}) is protected and " +
        "cannot be deleted. MANUAL sources may never be deleted (only their entries); " +
        "federal sources (FTC/FCC) may be disabled but not deleted. " +
        "See Architecture Contract §7, INV-008."
)

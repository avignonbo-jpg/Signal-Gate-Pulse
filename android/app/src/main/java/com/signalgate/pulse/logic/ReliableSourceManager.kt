package com.signalgate.pulse.logic

import com.signalgate.pulse.data.security.SecureCsvParser
import com.signalgate.pulse.data.security.ArtifactAuthenticityVerifier
import com.signalgate.pulse.data.security.SizeCappedInputStream
import com.signalgate.pulse.data.security.SnapshotSanityValidator
import com.signalgate.pulse.data.security.SourceRecordValidator
import com.signalgate.pulse.database.entities.SourceEntity
import com.signalgate.pulse.database.entities.SyncHistoryEntry
import com.signalgate.pulse.database.entities.UnifiedEntryEntity
import com.signalgate.pulse.database.repositories.DataSourceRepository
import com.signalgate.pulse.database.repositories.SyncHistoryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import timber.log.Timber
import java.io.IOException
import java.security.MessageDigest
import java.time.Instant
import java.util.concurrent.TimeUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * ReliableSourceManager — Phase 3.1: verified production endpoints, resilience.
 *
 * FTC endpoint decision:
 *   The FTC publishes DNC complaint numbers via a REST API at api.ftc.gov,
 *   which requires an api.data.gov-issued API key. Embedding that key in the
 *   app (even via BuildConfig, encrypted resources, R8 obfuscation, or
 *   AndroidKeyStore) does not make it a secret — an attacker who controls the
 *   app's runtime can observe any credential the app itself must use. It also
 *   meant every install shared one hardcoded key's rate-limit bucket, which
 *   would have become a real scaling problem well before any secrecy concern
 *   mattered.
 *
 *   Fix: a scheduled GitHub Actions workflow in a separate, dedicated repo
 *   (signalgate-dnc-mirror) holds the real FTC_API_KEY as a repo secret,
 *   fetches and paginates the FTC API server-side, validates the result
 *   (refuses to publish if the count craters vs. the last snapshot — see that
 *   repo's sync_ftc_dnc.py), and publishes one flat JSON file to the
 *   dnc-mirror-pulse branch. This app fetches that published file over a
 *   plain, unauthenticated HTTPS GET — no credential ships in the APK, full
 *   stop, and the FTC's own rate limit is decoupled entirely from user count.
 *
 *   Field used: "phone_number" — the E.164-formatted number in each complaint
 *   record. Filtering happens server-side in the mirror, but this app routes every
 *   received value through SourceRecordValidator regardless —
 *   never trust an external source blindly, even one you operate yourself.
 *
 *   See: https://github.com/avignonbo-jpg/signalgate-dnc-mirror
 *
 * FCC endpoint decision:
 *   opendata.fcc.gov dataset vakf-fz8e holds consumer complaints, one row per
 *   complaint. It is not a curated blocklist, so it is treated as a
 *   medium-confidence signal (confidence = 70). The app asks the Socrata API to
 *   group server-side: caller numbers with at least 3 complaints in the last 730
 *   days. Downloading raw rows exceeds the snapshot record limit. The CSV header
 *   is the API field name, caller_id_number.
 *
 *   There is no FCC fallback URL: a raw-row export cannot pass the sanity limits.
 *
 * Fallback strategy:
 *   Each source has a fallback URL list. On primary failure, each fallback is
 *   tried in order. If all fail, the sync for that source fails gracefully —
 *   other sources continue, and the failure is recorded in SyncHistory.
 */
class ReliableSourceManager(
    private val dataSourceRepository: DataSourceRepository,
    private val securityRuleRepository: SecurityRuleRepository,
    private val syncHistoryRepository: SyncHistoryRepository,
    private val secureCsvParser: SecureCsvParser,
    private val snapshotSanityValidator: SnapshotSanityValidator,
    private val httpClient: OkHttpClient = newHttpClient(),
    private val verifySignedManifest: (
        ByteArray,
        ArtifactAuthenticityVerifier.Manifest,
        Instant?
    ) -> ArtifactAuthenticityVerifier.Result = { payloadBytes, manifest, minimumSignedAt ->
        ArtifactAuthenticityVerifier.verify(
            payloadBytes = payloadBytes,
            manifest = manifest,
            minimumSignedAt = minimumSignedAt
        )
    }
) {

    companion object {
        private const val TAG = "ReliableSourceManager"
        private const val CONNECT_TIMEOUT_SEC = 10L
        private const val READ_TIMEOUT_SEC = 60L
        private const val CALL_TIMEOUT_SEC = 90L
        private const val MAX_ENTRIES_PER_SOURCE = 50_000
        private const val MIN_NUMBER_LENGTH = 10
        private const val MAX_NUMBER_LENGTH = 15
        private const val MAX_SNAPSHOT_BYTES = 25L * 1024L * 1024L
        private const val SIGNED_FEED_CONFIDENCE = 85
        private const val UNSIGNED_FEED_CONFIDENCE = 50
        internal val ALLOWED_SOURCE_HOSTS = setOf(
            "raw.githubusercontent.com",
            "opendata.fcc.gov"
        )

        internal fun ruleConfidenceFor(signedFeed: Boolean): Int =
            if (signedFeed) SIGNED_FEED_CONFIDENCE else UNSIGNED_FEED_CONFIDENCE

        private fun newHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SEC, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SEC, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(AllowlistedRedirectInterceptor(ALLOWED_SOURCE_HOSTS))
            .build()

        private const val FTC_API_BASE  =
            "https://raw.githubusercontent.com/avignonbo-jpg/signalgate-dnc-mirror/dnc-mirror-pulse/dnc-numbers.json"
        private const val FTC_API_MANIFEST = "$FTC_API_BASE.manifest.json"

        private const val FCC_PRIMARY_URL =
            "https://opendata.fcc.gov/resource/vakf-fz8e.csv"
        private const val FCC_NUMBER_COLUMN = "caller_id_number"
        private const val FCC_MIN_COMPLAINTS = 3
        private const val FCC_WINDOW_DAYS = 730L

        /** Startup catch-up runs when an enabled source has no data or data older than this. */
        internal const val STALE_AFTER_MS = 24L * 60L * 60L * 1000L

        /** Grouped query over a rolling window; OkHttp handles the URL encoding. */
        internal fun fccQueryUrl(nowMs: Long): String {
            val formatter = SimpleDateFormat("yyyy-MM-dd'T'00:00:00", Locale.US)
            formatter.timeZone = TimeZone.getTimeZone("UTC")
            val cutoff = formatter.format(Date(nowMs - TimeUnit.DAYS.toMillis(FCC_WINDOW_DAYS)))
            return FCC_PRIMARY_URL.toHttpUrl().newBuilder()
                .addQueryParameter("\$select", FCC_NUMBER_COLUMN)
                .addQueryParameter(
                    "\$where",
                    "$FCC_NUMBER_COLUMN != 'None' AND $FCC_NUMBER_COLUMN != '' " +
                        "AND issue_date >= '$cutoff'"
                )
                .addQueryParameter("\$group", FCC_NUMBER_COLUMN)
                .addQueryParameter("\$having", "count(*) >= $FCC_MIN_COMPLAINTS")
                .addQueryParameter("\$limit", MAX_ENTRIES_PER_SOURCE.toString())
                .build()
                .toString()
        }

        val SOURCES = listOf(
            FederalSource(
                name         = "FTC Do Not Call Registry",
                primaryUrl   = FTC_API_BASE,
                // DIR-003: the old www.ftc.gov fallback returned HTTP 404 on device and
                // hid the real mirror error. The mirror is the only FTC source now.
                fallbackUrls = emptyList(),
                sourceType   = "FTC",
                priority     = 90,
                strategy     = FetchStrategy.FTC_REST_API
            ),
            FederalSource(
                name         = "FCC Consumer Complaints",
                primaryUrl   = FCC_PRIMARY_URL,
                fallbackUrls = emptyList(),
                sourceType   = "FCC",
                priority     = 85,
                strategy     = FetchStrategy.CSV
            )
        )

        fun isManagedFederalSource(source: SourceEntity): Boolean =
            managedFederalSource(source) != null

        private fun managedFederalSource(source: SourceEntity): FederalSource? =
            SOURCES.firstOrNull { managed ->
                managed.sourceType == source.type && managed.name == source.name
            }

        internal fun shouldSyncAutomatically(source: SourceEntity?): Boolean =
            source?.isEnabled != false

        /** Enabled managed sources are stale when missing, empty, or not refreshed for 24 hours. */
        internal fun isSourceStale(
            source: SourceEntity?,
            nowMs: Long = System.currentTimeMillis()
        ): Boolean {
            if (!shouldSyncAutomatically(source)) return false
            if (source == null) return true
            if (source.entriesCount <= 0) return true
            val lastSuccess = maxOf(source.lastSynced, source.lastAcceptedSnapshot ?: 0L)
            return lastSuccess <= 0L || nowMs - lastSuccess >= STALE_AFTER_MS
        }
    }

    enum class FetchStrategy { FTC_REST_API, CSV }

    data class FederalSource(
        val name: String,
        val primaryUrl: String,
        val fallbackUrls: List<String>,
        val sourceType: String,
        val priority: Int,
        val strategy: FetchStrategy
    )

    data class SyncResult(
        val sourceName: String,
        val entriesAdded: Int,
        val success: Boolean,
        val errorMessage: String? = null
    )

    private data class FetchedSnapshot(
        val numbers: List<String>,
        val contentType: String?,
        val charset: String?,
        val byteCount: Long,
        val recordCount: Int,
        val duplicateRecordCount: Int,
        val maxObservedFieldLength: Int,
        val malformedRecordCount: Int,
        val fetchedAt: Long,
        val expectedContentTypes: Set<String>,
        val snapshotVersion: String?,
        val snapshotHash: String?,
        val signedAt: String? = null,
        val isSigned: Boolean = false,
        val isUnchanged: Boolean = false
    )

    // AppModule binds this manager as a singleton, shared by startup and the worker.
    // The sync body and row creation use separate mutexes to avoid reentrant-lock deadlock.
    private val syncMutex = Mutex()
    private val ensureSourceRowMutex = Mutex()
    private val inFlightSyncCount = MutableStateFlow(0)

    val isSyncing: Flow<Boolean> = inFlightSyncCount
        .map { it > 0 }
        .distinctUntilChanged()

    internal suspend fun <T> trackSyncing(block: suspend () -> T): T {
        inFlightSyncCount.update { it + 1 }
        return try {
            block()
        } finally {
            inFlightSyncCount.update { it - 1 }
        }
    }

    /**
     * Ensure both managed federal rows exist without contacting either source.
     * Each lookup/insert uses the same mutex as syncSource()'s row creation.
     */
    suspend fun ensureFederalRows() = withContext(Dispatchers.IO) {
        SOURCES.forEach { source ->
            try {
                if (ensureSourceRow(source) == null) {
                    Timber.tag(TAG).e("Could not ensure source row for ${source.name}")
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Timber.tag(TAG).e(failure, "Could not ensure source row for ${source.name}")
            }
        }
    }

    /** True when any enabled managed federal source has missing, empty, or old data. */
    suspend fun hasStaleFederalSources(
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = withContext(Dispatchers.IO) {
        SOURCES.any { source ->
            isSourceStale(dataSourceRepository.getSourceByName(source.name), nowMs)
        }
    }

    suspend fun syncAllFederalSources(): List<SyncResult> = trackSyncing {
        withContext(Dispatchers.IO) {
            // Automatic/background sync must honor the persisted enablement toggle.
            // A missing row is still eligible so the first scheduled run can seed
            // the managed federal source; explicit syncSource(sourceId) remains a
            // deliberate manual refresh and is not silently converted into a no-op.
            SOURCES
                .filter { source ->
                    shouldSyncAutomatically(dataSourceRepository.getSourceByName(source.name))
                }
                .map { syncSource(it) }
        }
    }

    suspend fun syncSource(sourceId: Int): SyncResult = trackSyncing {
        withContext(Dispatchers.IO) {
            val source = dataSourceRepository.getSourceById(sourceId)
                ?: return@withContext SyncResult("source:$sourceId", 0, false, "Source not found")
            val federalSource = managedFederalSource(source)
                ?: return@withContext SyncResult(source.name, 0, false, "Source is not a managed federal source")
            syncSource(federalSource, sourceId)
        }
    }

    private suspend fun syncSource(source: FederalSource, knownSourceId: Int? = null): SyncResult =
        syncMutex.withLock {
        val syncStartMs = System.currentTimeMillis()
        var sourceIdForFailure: Int? = knownSourceId
        var hadAcceptedSnapshot = false
        Timber.tag(TAG).i("Starting sync: ${source.name} (strategy=${source.strategy})")
        try {
            val sourceId = knownSourceId ?: ensureSourceRow(source)
            if (sourceId == null) {
                Timber.tag(TAG).e("Could not ensure source row for ${source.name}; sync skipped")
                return@withLock SyncResult(source.name, 0, false, "Unable to ensure source row")
            }
            sourceIdForFailure = sourceId
            val priorSource = dataSourceRepository.getSourceById(sourceId)
            hadAcceptedSnapshot = priorSource?.lastAcceptedSnapshot != null
            val acceptedSnapshotHash = priorSource?.snapshotHash
            val attemptTimestamp = securityRuleRepository.beginSourceSync(sourceId)
            val lastSignedAt = securityRuleRepository.getLastAcceptedSignedAt(sourceId)
            val fetchStartMs = System.currentTimeMillis()
            val snapshot = fetchWithFallback(source, lastSignedAt, acceptedSnapshotHash)
            val fetchDurationMs = System.currentTimeMillis() - fetchStartMs
            if (snapshot.isUnchanged) {
                securityRuleRepository.recordSourceUnchanged(sourceId)
                val totalDurationMs = System.currentTimeMillis() - syncStartMs
                recordSyncHistory(
                    sourceId = sourceId,
                    status = "SUCCESS",
                    entriesAdded = 0,
                    entriesRemoved = 0,
                    duration = totalDurationMs
                )
                Timber.tag(TAG).i(
                    "Unchanged signed snapshot for ${source.name}; accepted as successful no-op, " +
                        "total_duration_ms=$totalDurationMs"
                )
                return@withLock SyncResult(source.name, 0, true)
            }
            Timber.tag(TAG).i(
                "Fetched ${source.name}: numbers=${snapshot.numbers.size}, duration_ms=$fetchDurationMs"
            )
            val previousAcceptedCount = dataSourceRepository.getEntryCountBySourceId(sourceId)
            when (val sanity = snapshotSanityValidator.validate(
                SnapshotSanityValidator.Candidate(
                    contentType = snapshot.contentType,
                    charset = snapshot.charset,
                    byteCount = snapshot.byteCount,
                    recordCount = snapshot.recordCount,
                    acceptedRecordCount = snapshot.numbers.size,
                    duplicateRecordCount = snapshot.duplicateRecordCount,
                    maxObservedFieldLength = snapshot.maxObservedFieldLength,
                    malformedRecordCount = snapshot.malformedRecordCount,
                    fetchedAt = snapshot.fetchedAt,
                    previousAcceptedRecordCount = previousAcceptedCount,
                    expectedContentTypes = snapshot.expectedContentTypes
                )
            )) {
                SnapshotSanityValidator.Result.Accepted -> Unit
                is SnapshotSanityValidator.Result.Rejected ->
                    throw IllegalArgumentException("Snapshot rejected: ${sanity.reason}")
            }

            val ruleConfidence = ruleConfidenceFor(snapshot.isSigned)
            val entries = snapshot.numbers.map { number ->
                UnifiedEntryEntity(
                    phoneNumber = number,
                    action      = "BLOCK",
                    sourceId    = sourceId,
                    category    = source.sourceType,
                    confidence  = ruleConfidence,
                    metadata    = source.name
                )
            }

            val activation = securityRuleRepository.replaceSourceSnapshot(
                sourceId = sourceId,
                entries = entries,
                metadata = SnapshotMetadata(
                    version = snapshot.snapshotVersion,
                    hash = snapshot.snapshotHash,
                    acceptedRecordCount = entries.size
                ),
                attemptTimestamp = attemptTimestamp
            )
            val inserted = when (activation) {
                SnapshotActivationResult.Accepted -> entries.size
                is SnapshotActivationResult.Failed -> throw activation.cause
            }
            snapshot.signedAt?.let { signedAt ->
                try {
                    securityRuleRepository.recordAcceptedSignedAt(sourceId, signedAt)
                } catch (e: Exception) {
                    Timber.tag(TAG).w(e, "Could not persist signedAt replay floor for source $sourceId")
                }
            }
            Timber.tag(TAG).i(
                "Accepted snapshot for ${source.name}: entries=$inserted"
            )

            val totalDurationMs = System.currentTimeMillis() - syncStartMs
            recordSyncHistory(
                sourceId = sourceId,
                status = "SUCCESS",
                entriesAdded = inserted,
                entriesRemoved = previousAcceptedCount,
                duration = totalDurationMs
            )
            Timber.tag(TAG).i(
                "Sync complete: ${source.name} — $inserted entries, total_duration_ms=$totalDurationMs"
            )
            SyncResult(source.name, inserted, true)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            val reason = e.message ?: "Source sync failed"
            sourceIdForFailure?.let { sourceId ->
                securityRuleRepository.recordSourceFailure(
                    sourceId = sourceId,
                    state = lifecycleFailureState(reason, hadAcceptedSnapshot),
                    reason = reason
                )
            }
            val totalDurationMs = System.currentTimeMillis() - syncStartMs
            sourceIdForFailure?.let { sourceId ->
                recordSyncHistory(
                    sourceId = sourceId,
                    status = lifecycleFailureState(reason, hadAcceptedSnapshot).name,
                    entriesAdded = 0,
                    errorMessage = reason,
                    duration = totalDurationMs
                )
            }
            Timber.tag(TAG).e(
                e,
                "Sync failed: ${source.name}, total_duration_ms=$totalDurationMs"
            )
            SyncResult(source.name, 0, false, reason)
        }
    }

    private fun fetchWithFallback(
        source: FederalSource,
        lastSignedAt: String? = null,
        acceptedSnapshotHash: String? = null
    ): FetchedSnapshot {
        val urls = listOf(source.primaryUrl) + source.fallbackUrls
        var lastError: Exception? = null
        for (url in urls) {
            try {
                val snapshot = when (source.strategy) {
                    FetchStrategy.FTC_REST_API -> {
                        if (url == FTC_API_BASE) {
                            fetchFtcApiSnapshot(lastSignedAt, acceptedSnapshotHash)
                        } else {
                            fetchCsvSnapshot(url, source.name, "Caller ID Number")
                        }
                    }
                    FetchStrategy.CSV -> fetchCsvSnapshot(
                        url = fccQueryUrl(System.currentTimeMillis()),
                        label = source.name,
                        numberColumn = FCC_NUMBER_COLUMN
                    )
                }
                if (snapshot.isUnchanged || snapshot.numbers.isNotEmpty()) {
                    Timber.tag(TAG).i("Fetched ${snapshot.numbers.size} numbers from $url")
                    return snapshot
                }
                Timber.tag(TAG).w("Empty response from $url — trying next fallback")
            } catch (e: Exception) {
                Timber.tag(TAG).w("Failed to fetch from $url: ${e.message} — trying next")
                lastError = e
            }
        }
        throw lastError ?: Exception("All URLs failed for ${source.name} with empty responses")
    }

    /**
     * Fetches the bounded FTC mirror candidate and records all sanity metadata
     * before the application boundary decides whether it may be activated.
     */
    private fun fetchFtcApiSnapshot(
        lastSignedAt: String? = null,
        acceptedSnapshotHash: String? = null
    ): FetchedSnapshot {
        val body = fetchRawBody(FTC_API_BASE, "FTC DNC mirror")
        val manifestBody = fetchRawBody(FTC_API_MANIFEST, "FTC DNC mirror manifest")
        val manifest = when (val parsed = ArtifactAuthenticityVerifier.parseManifest(manifestBody.text)) {
            is ArtifactAuthenticityVerifier.ResultOrManifest.Failure ->
                throw IllegalArgumentException("Snapshot authenticity rejected: ${parsed.reason}")
            is ArtifactAuthenticityVerifier.ResultOrManifest.ManifestValue -> parsed.manifest
        }
        val minimumSignedAt = lastSignedAt?.let { stored ->
            try {
                Instant.parse(stored)
            } catch (_: Exception) {
                throw IllegalArgumentException("Stored signedAt replay floor is invalid")
            }
        }
        val signedAt = try {
            Instant.parse(manifest.signedAt)
        } catch (_: Exception) {
            null
        }
        val isReplayCandidate = minimumSignedAt != null &&
            signedAt != null &&
            !signedAt.isAfter(minimumSignedAt)
        val authenticity = if (isReplayCandidate) {
            val verifiedWithoutFloor = verifySignedManifest(body.bytes, manifest, null)
            if (verifiedWithoutFloor == ArtifactAuthenticityVerifier.Result.Verified &&
                signedAt == minimumSignedAt &&
                acceptedSnapshotHash != null &&
                manifest.sha256Hex == acceptedSnapshotHash
            ) {
                return FetchedSnapshot(
                    numbers = emptyList(),
                    contentType = body.contentType,
                    charset = body.charset,
                    byteCount = body.byteCount,
                    recordCount = 0,
                    duplicateRecordCount = 0,
                    maxObservedFieldLength = 0,
                    malformedRecordCount = 0,
                    fetchedAt = body.fetchedAt,
                    expectedContentTypes = setOf("application/json", "text/plain"),
                    snapshotVersion = manifest.signedAt,
                    snapshotHash = manifest.sha256Hex,
                    signedAt = manifest.signedAt,
                    isSigned = true,
                    isUnchanged = true
                )
            }
            if (verifiedWithoutFloor == ArtifactAuthenticityVerifier.Result.Verified) {
                verifySignedManifest(body.bytes, manifest, minimumSignedAt)
            } else {
                verifiedWithoutFloor
            }
        } else {
            verifySignedManifest(body.bytes, manifest, minimumSignedAt)
        }
        when (authenticity) {
            ArtifactAuthenticityVerifier.Result.Verified -> Unit
            is ArtifactAuthenticityVerifier.Result.Failed ->
                throw IllegalArgumentException("Snapshot authenticity rejected: ${authenticity.reason}")
        }
        val json = JSONObject(body.text)
        val dataArray = json.optJSONArray("phone_numbers")
            ?: throw IllegalArgumentException("FTC mirror missing phone_numbers array")
        val numbers = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        var malformed = 0
        var duplicates = 0
        var maxFieldLength = 0
        for (i in 0 until dataArray.length()) {
            val rawNumber = dataArray.optString(i, "").trim()
            maxFieldLength = maxOf(maxFieldLength, rawNumber.length)
            val canonicalNumber = SourceRecordValidator.canonicalizePhone(rawNumber)
            if (canonicalNumber == null ||
                canonicalNumber.length !in MIN_NUMBER_LENGTH..MAX_NUMBER_LENGTH
            ) {
                malformed++
            } else if (numbers.size >= MAX_ENTRIES_PER_SOURCE) {
                continue
            } else if (!seen.add(canonicalNumber)) {
                duplicates++
            } else {
                numbers.add(canonicalNumber)
            }
        }
        return FetchedSnapshot(
            numbers = numbers,
            contentType = body.contentType,
            charset = body.charset,
            byteCount = body.byteCount,
            recordCount = dataArray.length(),
            duplicateRecordCount = duplicates,
            maxObservedFieldLength = maxFieldLength,
            malformedRecordCount = malformed,
            fetchedAt = body.fetchedAt,
            expectedContentTypes = setOf("application/json", "text/plain"),
            snapshotVersion = if (json.has("generated_at")) json.getString("generated_at") else null,
            snapshotHash = sha256Hex(body.bytes),
            signedAt = manifest.signedAt,
            isSigned = true
        )
    }

    /**
     * Streams CSV through the bounded raw parser, then validates/canonicalizes
     * each field and retains metadata for the snapshot sanity boundary.
     */
    private fun fetchCsvSnapshot(
        url: String,
        label: String,
        numberColumn: String
    ): FetchedSnapshot {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "SignalGate-Pulse/1.0")
            .header("Accept", "text/csv, application/csv, */*")
            .build()
        val numbers = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        var recordCount = 0
        var malformed = 0
        var duplicates = 0
        var maxFieldLength = 0
        val fetchedAt = System.currentTimeMillis()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("HTTP ${response.code} fetching $label")
            val contentType = response.header("Content-Type")
            val charset = charsetFromContentType(contentType)
            if (!charset.equals("UTF-8", ignoreCase = true)) {
                throw IllegalArgumentException("Unsupported source encoding")
            }
            val bodyStream = response.body?.byteStream() ?: throw Exception("Empty body from $label")
            val stream = SizeCappedInputStream(bodyStream, MAX_SNAPSHOT_BYTES)
            secureCsvParser.streamColumnByHeader(stream, numberColumn) { rawNumber ->
                val normalizedRaw = rawNumber.trim()
                recordCount++
                maxFieldLength = maxOf(maxFieldLength, normalizedRaw.length)
                val canonicalNumber = SourceRecordValidator.canonicalizePhone(normalizedRaw)
                if (canonicalNumber == null ||
                    canonicalNumber.length !in MIN_NUMBER_LENGTH..MAX_NUMBER_LENGTH
                ) {
                    malformed++
                } else if (numbers.size >= MAX_ENTRIES_PER_SOURCE) {
                    return@streamColumnByHeader
                } else if (!seen.add(canonicalNumber)) {
                    duplicates++
                } else {
                    numbers.add(canonicalNumber)
                }
            }
            return FetchedSnapshot(
                numbers = numbers,
                contentType = contentType,
                charset = charset,
                byteCount = stream.count,
                recordCount = recordCount,
                duplicateRecordCount = duplicates,
                maxObservedFieldLength = maxFieldLength,
                malformedRecordCount = malformed,
                fetchedAt = fetchedAt,
                expectedContentTypes = setOf("text/csv", "application/csv"),
                snapshotVersion = fetchedAt.toString(),
                snapshotHash = sha256Hex(numbers.joinToString("\n").toByteArray()),
                isSigned = false
            )
        }
    }

    private data class RawBody(
        val text: String,
        val bytes: ByteArray,
        val contentType: String?,
        val charset: String?,
        val byteCount: Long,
        val fetchedAt: Long
    )

    private fun fetchRawBody(url: String, label: String): RawBody {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "SignalGate-Pulse/1.0")
            .header("Accept", "application/json, text/csv, */*")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("HTTP ${response.code} fetching $label")
            val body = response.body ?: throw Exception("Empty body from $label")
            val bytes = body.byteStream().use { readBoundedBody(it, SnapshotSanityValidator.Limits().maxBytes) }
            return RawBody(
                text = bytes.toString(Charsets.UTF_8),
                bytes = bytes,
                contentType = response.header("Content-Type"),
                charset = charsetFromContentType(response.header("Content-Type")),
                byteCount = bytes.size.toLong(),
                fetchedAt = System.currentTimeMillis()
            )
        }
    }

    private fun readBoundedBody(input: java.io.InputStream, maxBytes: Long): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) throw IllegalArgumentException("Snapshot byte limit exceeded")
            out.write(buffer, 0, count)
        }
        return out.toByteArray()
    }

    private fun charsetFromContentType(contentType: String?): String? =
        contentType?.split(';')
            ?.drop(1)
            ?.firstOrNull { it.trim().startsWith("charset=", ignoreCase = true) }
            ?.substringAfter('=')
            ?.trim()
            ?.trim('"')
            ?: "UTF-8"

    private suspend fun ensureSourceRow(source: FederalSource): Int? =
        ensureSourceRowMutex.withLock {
            val existing = dataSourceRepository.getSourceByName(source.name)
            if (existing != null) return@withLock existing.id

            val row = SourceEntity(
                name = source.name,
                type = source.sourceType,
                pathOrUrl = source.primaryUrl,
                isEnabled = true,
                priority = source.priority
            )
            val insertedId = dataSourceRepository.insertSourceIfAbsent(row)
            if (insertedId >= 0L) return@withLock insertedId.toInt()

            // IGNORE returns -1 when another writer already inserted the unique
            // source name; return that persisted row unchanged (including its toggle).
            // If a concurrent remover wins before the reread, retry once; never
            // throw a duplicate-name constraint error or invent a row ID.
            dataSourceRepository.getSourceByName(source.name)?.id
                ?: dataSourceRepository.insertSourceIfAbsent(row)
                    .takeIf { it >= 0L }
                    ?.toInt()
                ?: dataSourceRepository.getSourceByName(source.name)?.id
        }

    private suspend fun recordSyncHistory(
        sourceId: Int,
        status: String,
        entriesAdded: Int,
        entriesRemoved: Int = 0,
        errorMessage: String? = null,
        duration: Long
    ) {
        try {
            syncHistoryRepository.insertSyncHistory(
                SyncHistoryEntry(
                    sourceId = sourceId,
                    timestamp = System.currentTimeMillis(),
                    status = status,
                    entriesAdded = entriesAdded,
                    entriesUpdated = 0,
                    entriesRemoved = entriesRemoved,
                    errorMessage = errorMessage,
                    duration = duration
                )
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            Timber.tag(TAG).w(e, "Failed to record sync history for source $sourceId")
        }
    }

    private fun lifecycleFailureState(
        reason: String,
        hadAcceptedSnapshot: Boolean
    ): SourceLifecycleState = when {
        reason.startsWith("Snapshot rejected") ||
            reason.startsWith("Snapshot authenticity rejected") -> SourceLifecycleState.REJECTED
        hadAcceptedSnapshot -> SourceLifecycleState.STALE
        else -> SourceLifecycleState.FAILED
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte) }

    fun getSourceInfo(): List<FederalSource> = SOURCES
}

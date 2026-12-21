package com.signalgate.pulse.database.repositories

import com.signalgate.pulse.data.security.BloomFilterEngine
import com.signalgate.pulse.database.daos.PhoneNumberPatternProjection
import com.signalgate.pulse.database.daos.SourceDao
import com.signalgate.pulse.database.daos.UnifiedEntryDao
import com.signalgate.pulse.database.entities.UnifiedEntryEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock

/**
 * Deterministic regression test for the Bloom rebuild race.
 *
 * The first rebuild pauses while its first page is read. A new BLOCK rule is
 * written during that pause. The old rebuild must not mark the Bloom filter
 * ready with a filter that is missing the new rule.
 */
class DataSourceRepositoryBloomRaceTest {

    @Test
    fun staleRebuildDoesNotMarkBloomReadyAfterConcurrentWrite() = runBlocking {
        val dao = GatedUnifiedEntryDao()
        val repository = DataSourceRepository(
            sourceDao = mock<SourceDao>(),
            entryDao = dao,
            bloomFilter = BloomFilterEngine(100, 0.01),
            patternBloomFilter = BloomFilterEngine(100, 0.01)
        )

        val rebuild = async(Dispatchers.Default) { repository.rehydrateBloomFilters() }
        dao.firstPageRequested.await()

        val number = "+15551234567"
        repository.insertEntriesAuthoritative(
            listOf(UnifiedEntryEntity(phoneNumber = number, action = "BLOCK", sourceId = 1))
        )
        dao.releaseFirstPage.complete(Unit)
        rebuild.await()

        val decision = repository.getCallDecision(number)
        assertEquals("Concurrent rule must stay enforced after stale rebuild", "BLOCK", decision.action)
        assertEquals("Bloom fast-pass must be disabled until a fresh rebuild finishes", 1, dao.exactQueries)
    }

    private class GatedUnifiedEntryDao : UnifiedEntryDao {
        private val rows = mutableListOf<UnifiedEntryEntity>()
        private var nextId = 1
        private var pageCalls = 0

        val firstPageRequested = CompletableDeferred<Unit>()
        val releaseFirstPage = CompletableDeferred<Unit>()
        var exactQueries = 0
            private set

        override suspend fun getPhoneNumberPatternPage(
            limit: Int,
            offset: Int
        ): List<PhoneNumberPatternProjection> {
            val call = pageCalls++
            if (call == 0) {
                firstPageRequested.complete(Unit)
                releaseFirstPage.await()
                return emptyList()
            }
            return rows.drop(offset).take(limit).map {
                PhoneNumberPatternProjection(it.phoneNumber, it.isPattern)
            }
        }

        override suspend fun insertEntries(entries: List<UnifiedEntryEntity>) {
            entries.forEach { rows += it.copy(id = nextId++) }
        }

        override suspend fun findEntriesByPhoneNumberWithPriority(
            phoneNumber: String
        ): List<UnifiedEntryEntity> {
            exactQueries++
            return rows.filter { it.phoneNumber == phoneNumber }
        }

        override suspend fun findMatchingBlockPatternsForPrefixes(
            prefixes: List<String>
        ): List<UnifiedEntryEntity> = emptyList()

        override suspend fun insertEntry(entry: UnifiedEntryEntity): Long =
            error("unused")
        override suspend fun updateEntry(entry: UnifiedEntryEntity) = error("unused")
        override suspend fun deleteEntry(entry: UnifiedEntryEntity) = error("unused")
        override suspend fun findUnifiedAllowEntry(phoneNumber: String): UnifiedEntryEntity? = null
        override suspend fun findUnifiedBlockEntry(phoneNumber: String): UnifiedEntryEntity? = null
        override suspend fun findEntriesByPhoneNumber(phoneNumber: String): List<UnifiedEntryEntity> =
            error("unused")
        override suspend fun findEntriesBySourceId(sourceId: Int): List<UnifiedEntryEntity> =
            error("unused")
        override suspend fun getEntryCountBySourceId(sourceId: Int): Int = 0
        override fun observeEntryCountBySourceId(sourceId: Int): Flow<Int> = error("unused")
        override suspend fun deleteEntriesBySourceId(sourceId: Int) = error("unused")
        override suspend fun getAllBlockPatterns(): List<UnifiedEntryEntity> = emptyList()
        override fun getTotalEntryCount(): Flow<Int> = error("unused")
        override suspend fun getAllEntries(): List<UnifiedEntryEntity> = rows.toList()
        override suspend fun getAllBySource(sourceId: Int): List<UnifiedEntryEntity> =
            error("unused")
        override suspend fun deleteEntryByNumberAndSource(phoneNumber: String, sourceId: Int) =
            error("unused")
        override suspend fun deleteEntriesByNumberActionAndSources(
            phoneNumber: String,
            action: String,
            sourceIds: List<Int>
        ) = error("unused")
    }
}

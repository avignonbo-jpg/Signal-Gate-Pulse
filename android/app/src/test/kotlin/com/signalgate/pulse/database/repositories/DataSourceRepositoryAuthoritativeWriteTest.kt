package com.signalgate.pulse.database.repositories

import com.signalgate.pulse.data.security.BloomFilterEngine
import com.signalgate.pulse.database.daos.SourceDao
import com.signalgate.pulse.database.daos.UnifiedEntryDao
import com.signalgate.pulse.database.entities.UnifiedEntryEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify

class DataSourceRepositoryAuthoritativeWriteTest {

    private val entryDao = mock<UnifiedEntryDao>()
    private val repository = DataSourceRepository(
        sourceDao = mock<SourceDao>(),
        entryDao = entryDao,
        bloomFilter = BloomFilterEngine(100, 0.01),
        patternBloomFilter = BloomFilterEngine(100, 0.01)
    )

    @Test
    fun invalidRow_rejectsWholeBatchWithoutWriting() {
        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.insertEntriesAuthoritative(
                    listOf(
                        UnifiedEntryEntity(phoneNumber = "+15551234567", action = "BLOCK", sourceId = 1),
                        UnifiedEntryEntity(phoneNumber = "555+1234567", action = "BLOCK", sourceId = 1)
                    )
                )
            }
        }
        assertEquals(
            "Authoritative rule write rejected: invalid phone number in batch of 2",
            failure.message
        )
        runBlocking { verify(entryDao, never()).insertEntries(any()) }
    }

    @Test
    fun validRows_areCanonicalizedBeforeWrite() = runBlocking {
        repository.insertEntriesAuthoritative(
            listOf(
                UnifiedEntryEntity(phoneNumber = "(555) 123-4567", action = "BLOCK", sourceId = 1)
            )
        )

        val captor = argumentCaptor<List<UnifiedEntryEntity>>()
        verify(entryDao).insertEntries(captor.capture())
        assertEquals("+15551234567", captor.firstValue.single().phoneNumber)
    }

    @Test
    fun invalidPatternRow_rejectsWholeBatchWithoutWriting() {
        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.insertEntriesAuthoritative(
                    listOf(
                        UnifiedEntryEntity(phoneNumber = "+15551234567", action = "BLOCK", sourceId = 1),
                        UnifiedEntryEntity(phoneNumber = "+190%", action = "BLOCK", sourceId = 1, isPattern = true)
                    )
                )
            }
        }
        assertEquals(
            "Authoritative rule write rejected: invalid pattern prefix in batch of 2",
            failure.message
        )
        runBlocking { verify(entryDao, never()).insertEntries(any()) }
    }

    @Test
    fun validPatternRow_isWrittenAsPattern() = runBlocking {
        repository.insertEntriesAuthoritative(
            listOf(
                UnifiedEntryEntity(
                    phoneNumber = "+1900",
                    action = "BLOCK",
                    sourceId = 1,
                    isPattern = true
                )
            )
        )

        val captor = argumentCaptor<List<UnifiedEntryEntity>>()
        verify(entryDao).insertEntries(captor.capture())
        val entry = captor.firstValue.single()
        assertEquals("+1900", entry.phoneNumber)
        assertEquals(true, entry.isPattern)
    }

    @Test
    fun patternBatchOverCap_rejectsWholeBatchWithoutWriting() {
        val entries = List(DataSourceRepository.MAX_PATTERN_RULES + 1) {
            UnifiedEntryEntity(phoneNumber = "+1900", action = "BLOCK", sourceId = 1, isPattern = true)
        }
        val failure = assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.insertEntriesAuthoritative(entries) }
        }
        assertEquals(
            "Authoritative rule write rejected: pattern set exceeds cap of ${DataSourceRepository.MAX_PATTERN_RULES}",
            failure.message
        )
        runBlocking { verify(entryDao, never()).insertEntries(any()) }
    }
}

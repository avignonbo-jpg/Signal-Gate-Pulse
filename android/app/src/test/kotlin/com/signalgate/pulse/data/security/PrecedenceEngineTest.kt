package com.signalgate.pulse.data.security

import com.signalgate.pulse.database.daos.PhoneNumberPatternProjection
import com.signalgate.pulse.database.daos.SourceDao
import com.signalgate.pulse.database.daos.UnifiedEntryDao
import com.signalgate.pulse.database.entities.SourceEntity
import com.signalgate.pulse.database.entities.UnifiedEntryEntity
import com.signalgate.pulse.database.repositories.DataSourceRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner

/**
 * Active precedence and Bloom fast-pass coverage for DataSourceRepository.
 *
 * Replaces the old PrecedenceEngine tests after that unreferenced engine was removed.
 */
@RunWith(RobolectricTestRunner::class)
class PrecedenceEngineTest {

    private val sourceDao = mock<SourceDao>()
    private val entryDao = mock<UnifiedEntryDao>()
    private val repository = DataSourceRepository(
        sourceDao = sourceDao,
        entryDao = entryDao,
        bloomFilter = BloomFilterEngine(100, 0.01),
        patternBloomFilter = BloomFilterEngine(100, 0.01)
    )

    @Test
    fun allowEntry_winsOverBlockEntryInPriorityOrder(): Unit = runBlocking {
        val number = "+12025550101"
        whenever(entryDao.findEntriesByPhoneNumberWithPriority(number)).thenReturn(
            listOf(
                UnifiedEntryEntity(phoneNumber = number, action = "ALLOW", sourceId = 1, confidence = 100),
                UnifiedEntryEntity(phoneNumber = number, action = "BLOCK", sourceId = 2, confidence = 85)
            )
        )
        whenever(entryDao.findMatchingBlockPatternsWithPriority(number)).thenReturn(emptyList())

        val decision = repository.getCallDecision(number)

        assertEquals("ALLOW", decision.action)
        assertEquals("manual_allow", decision.source)
    }

    @Test
    fun manualBlock_returnsBlockWhenNoAllowOutranksIt(): Unit = runBlocking {
        val number = "+12025550102"
        whenever(sourceDao.getSourceById(1)).thenReturn(
            SourceEntity(id = 1, name = "Manual User Rules", type = "MANUAL", pathOrUrl = "manual")
        )
        whenever(entryDao.findEntriesByPhoneNumberWithPriority(number)).thenReturn(
            listOf(UnifiedEntryEntity(phoneNumber = number, action = "BLOCK", sourceId = 1))
        )
        whenever(entryDao.findMatchingBlockPatternsWithPriority(number)).thenReturn(emptyList())

        val decision = repository.getCallDecision(number)

        assertEquals("BLOCK", decision.action)
        assertEquals("manual_block", decision.source)
    }

    @Test
    fun bloomMiss_skipsDatabaseQueryAfterRehydration(): Unit = runBlocking {
        whenever(entryDao.getPhoneNumberPatternPage(any(), any())).thenReturn(emptyList())
        repository.rehydrateBloomFilters()

        val decision = repository.getCallDecision("+12025550103")

        assertEquals("ALLOW", decision.action)
        assertEquals("default", decision.source)
        verify(entryDao, never()).findEntriesByPhoneNumberWithPriority(any())
        verify(entryDao, never()).findMatchingBlockPatternsWithPriority(any())
    }

    @Test
    fun bloomHit_confirmedByDatabase_returnsBlock(): Unit = runBlocking {
        val number = "+12025550104"
        whenever(entryDao.getPhoneNumberPatternPage(any(), any())).thenReturn(
            listOf(PhoneNumberPatternProjection(number, isPattern = false)),
            emptyList()
        )
        whenever(sourceDao.getSourceById(1)).thenReturn(
            SourceEntity(id = 1, name = "Manual User Rules", type = "MANUAL", pathOrUrl = "manual")
        )
        whenever(entryDao.findEntriesByPhoneNumberWithPriority(number)).thenReturn(
            listOf(UnifiedEntryEntity(phoneNumber = number, action = "BLOCK", sourceId = 1))
        )
        repository.rehydrateBloomFilters()

        val decision = repository.getCallDecision(number)

        assertEquals("BLOCK", decision.action)
        verify(entryDao).findEntriesByPhoneNumberWithPriority(number)
    }

    @Test
    fun bloomHitRejectedByDatabase_returnsAllow(): Unit = runBlocking {
        val number = "+12025550105"
        whenever(entryDao.getPhoneNumberPatternPage(any(), any())).thenReturn(
            listOf(PhoneNumberPatternProjection(number, isPattern = false)),
            emptyList()
        )
        whenever(entryDao.findEntriesByPhoneNumberWithPriority(number)).thenReturn(emptyList())
        whenever(entryDao.findMatchingBlockPatternsWithPriority(number)).thenReturn(emptyList())
        repository.rehydrateBloomFilters()

        val decision = repository.getCallDecision(number)

        assertEquals("ALLOW", decision.action)
        verify(entryDao).findEntriesByPhoneNumberWithPriority(number)
    }

    @Test
    fun invalidInput_returnsAllow_withoutDatabaseQuery(): Unit = runBlocking {
        val decision = repository.getCallDecision("!!!<>")

        assertEquals("ALLOW", decision.action)
        assertFalse(decision.action == "BLOCK")
        verify(entryDao, never()).findEntriesByPhoneNumberWithPriority(any())
        verify(entryDao, never()).findMatchingBlockPatternsWithPriority(any())
    }
}

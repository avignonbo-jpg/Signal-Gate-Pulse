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
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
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
        whenever(entryDao.findMatchingBlockPatternsForPrefixes(any())).thenReturn(emptyList())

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
        whenever(entryDao.findMatchingBlockPatternsForPrefixes(any())).thenReturn(emptyList())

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
        verify(entryDao, never()).findMatchingBlockPatternsForPrefixes(any())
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
        whenever(entryDao.findMatchingBlockPatternsForPrefixes(any())).thenReturn(emptyList())
        repository.rehydrateBloomFilters()

        val decision = repository.getCallDecision(number)

        assertEquals("ALLOW", decision.action)
        verify(entryDao).findEntriesByPhoneNumberWithPriority(number)
    }

    @Test
    fun exactAllow_beatsMatchingBroadBlockPattern(): Unit = runBlocking {
        val number = "+15551234567"
        val broadPattern = UnifiedEntryEntity(
            phoneNumber = "+1555",
            action = "BLOCK",
            sourceId = 1,
            isPattern = true,
            confidence = 100
        )
        whenever(entryDao.findEntriesByPhoneNumberWithPriority(number)).thenReturn(
            listOf(
                UnifiedEntryEntity(phoneNumber = number, action = "ALLOW", sourceId = 1, confidence = 100),
                UnifiedEntryEntity(phoneNumber = number, action = "BLOCK", sourceId = 2, confidence = 100)
            )
        )
        whenever(entryDao.findMatchingBlockPatternsForPrefixes(any())).thenReturn(listOf(broadPattern))

        val decision = repository.getCallDecision(number)

        assertEquals("ALLOW", decision.action)
        assertEquals("manual_allow", decision.source)
        verify(entryDao, never()).findMatchingBlockPatternsForPrefixes(any())
    }

    @Test
    fun emergencyCodes_neverReachRuleQueries(): Unit = runBlocking {
        listOf("911", "+911").forEach { input ->
            val decision = repository.getCallDecision(input)
            assertEquals("$input must stay ALLOW", "ALLOW", decision.action)
            assertEquals("$input must stay default", "default", decision.source)
        }
        verify(entryDao, never()).findEntriesByPhoneNumberWithPriority(any())
        verify(entryDao, never()).findMatchingBlockPatternsForPrefixes(any())
    }

    @Test
    fun invalidInput_returnsAllow_withoutDatabaseQuery(): Unit = runBlocking {
        val decision = repository.getCallDecision("!!!<>")

        assertEquals("ALLOW", decision.action)
        assertFalse(decision.action == "BLOCK")
        verify(entryDao, never()).findEntriesByPhoneNumberWithPriority(any())
        verify(entryDao, never()).findMatchingBlockPatternsForPrefixes(any())
    }

    @Test
    fun patternPrefixes_matchBoundary_andStayBoundedToValidPrefixes() = runBlocking {
        val matchingNumber = "+18005551234"
        val otherNumber = "+18015551234"
        val pattern = UnifiedEntryEntity(
            phoneNumber = "+1800",
            action = "BLOCK",
            sourceId = 2,
            isPattern = true,
            confidence = 85
        )
        whenever(entryDao.findEntriesByPhoneNumberWithPriority(matchingNumber)).thenReturn(emptyList())
        whenever(entryDao.findEntriesByPhoneNumberWithPriority(otherNumber)).thenReturn(emptyList())
        whenever(entryDao.findMatchingBlockPatternsForPrefixes(any())).thenAnswer { invocation ->
            val prefixes: List<String> = invocation.getArgument(0)
            if ("+1800" in prefixes) listOf(pattern) else emptyList()
        }

        val matched = repository.getCallDecision(matchingNumber)
        val notMatched = repository.getCallDecision(otherNumber)

        assertEquals("BLOCK", matched.action)
        assertEquals("pattern", matched.source)
        assertEquals(85, matched.confidence)
        assertEquals("ALLOW", notMatched.action)

        val captor = argumentCaptor<List<String>>()
        verify(entryDao, times(2)).findMatchingBlockPatternsForPrefixes(captor.capture())
        val matchingPrefixes = captor.allValues.single { "+1800" in it }
        val otherPrefixes = captor.allValues.single { "+1800" !in it }
        assertEquals("+1800", matchingPrefixes.first())
        assertTrue(matchingPrefixes.size <= 12)
        assertTrue(otherPrefixes.isNotEmpty())
        assertTrue(otherPrefixes.size <= 12)
    }
}

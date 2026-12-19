package com.signalgate.pulse.database.repositories

import com.signalgate.pulse.database.daos.CallLogDao
import com.signalgate.pulse.database.entities.CallLogEntry
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class CallLogRepositoryTest {
    private lateinit var dao: CallLogDao
    private lateinit var repository: CallLogRepository

    @Before fun setUp() {
        dao = mock()
        whenever(dao.getRecentCalls(100)).thenReturn(flowOf(emptyList()))
        repository = CallLogRepository(dao)
    }

    private fun entry(
        phone: String = "+1 (202) 555-0100",
        normalized: String = "+1 (202) 555-0100"
    ) = CallLogEntry(
        phoneNumber = phone,
        normalizedPhoneNumber = normalized,
        decision = "ALLOW",
        spamStatus = "CLEAN"
    )

    @Test fun constructorRequestsRecentLogsWithLimit100() {
        verify(dao).getRecentCalls(100)
    }

    @Test fun insertCallLog_sanitizesBothPhoneFieldsBeforeDaoWrite() = runBlocking {
        val input = entry()
        val captor = argumentCaptor<CallLogEntry>()
        repository.insertCallLog(input)
        verify(dao).insertCallLog(captor.capture())
        assertEquals("+1 202 5550100", captor.firstValue.phoneNumber)
        assertEquals("+1 202 5550100", captor.firstValue.normalizedPhoneNumber)
        assertEquals("+1 (202) 555-0100", input.phoneNumber)
    }

    @Test fun getCallsByPhoneNumber_forwardsArgumentAndResult(): Unit = runBlocking {
        val expected = listOf(entry())
        whenever(dao.getCallsByPhoneNumber("+12025550100")).thenReturn(expected)
        assertEquals(expected, repository.getCallsByPhoneNumber("+12025550100"))
        verify(dao).getCallsByPhoneNumber("+12025550100")
    }

    @Test fun updateCallLog_forwardsEntryUnchanged() = runBlocking {
        val value = entry()
        repository.updateCallLog(value)
        verify(dao).updateCallLog(value)
    }

    @Test fun deleteCallLog_forwardsEntryUnchanged() = runBlocking {
        val value = entry()
        repository.deleteCallLog(value)
        verify(dao).deleteCallLog(value)
    }

    @Test fun countAndRangeMethods_forwardArgumentsAndResults(): Unit = runBlocking {
        whenever(dao.getBlockedCallsCount(100L)).thenReturn(7)
        whenever(dao.getCallsInRange(100L, 200L)).thenReturn(11)
        assertEquals(7, repository.getBlockedCallsCount(100L))
        assertEquals(11, repository.getCallsInRange(100L, 200L))
        verify(dao).getBlockedCallsCount(100L)
        verify(dao).getCallsInRange(100L, 200L)
    }

    @Test fun enforceRetention_deletesBeforeThirtyDaysAndTrimsTo500Rows(): Unit = runBlocking {
        val now = 1_800_000_000_000L
        repository.enforceRetention(now)
        verify(dao).deleteOldCallLogs(now - CallLogRepository.RETENTION_WINDOW_MS)
        verify(dao).trimCallLogs(CallLogRepository.MAX_ROWS)
    }

    @Test fun insertCallLog_appliesRetentionAfterTheWrite(): Unit = runBlocking {
        repository.insertCallLog(entry())
        verify(dao).insertCallLog(any())
        verify(dao).deleteOldCallLogs(any())
        verify(dao).trimCallLogs(CallLogRepository.MAX_ROWS)
    }
}

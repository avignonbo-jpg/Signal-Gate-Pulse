package com.signalgate.pulse.database.repositories

import com.signalgate.pulse.database.daos.SyncHistoryDao
import com.signalgate.pulse.database.entities.SyncHistoryEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

class SyncHistoryRepositoryTest {
    private lateinit var dao: SyncHistoryDao
    private lateinit var repository: SyncHistoryRepository

    @Before
    fun setUp() {
        dao = mock()
        repository = SyncHistoryRepository(dao)
    }

    @Test
    fun insertSyncHistory_forwardsEntry() = runBlocking {
        val entry = SyncHistoryEntry(
            sourceId = 7,
            status = "SUCCESS",
            entriesAdded = 12,
            duration = 34L
        )
        repository.insertSyncHistory(entry)
        val captor = argumentCaptor<SyncHistoryEntry>()
        verify(dao).insertSyncHistory(captor.capture())
        assertEquals(entry, captor.firstValue)
        verify(dao).deleteOldSyncHistory(org.mockito.ArgumentMatchers.anyLong())
    }

    @Test
    fun enforceRetention_deletesHistoryOlderThanThirtyDays() = runBlocking {
        val now = 1_800_000_000_000L
        repository.enforceRetention(now)
        verify(dao).deleteOldSyncHistory(now - SyncHistoryRepository.RETENTION_WINDOW_MS)
    }
}

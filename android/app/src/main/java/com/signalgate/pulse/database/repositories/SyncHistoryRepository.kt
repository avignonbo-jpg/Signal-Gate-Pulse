package com.signalgate.pulse.database.repositories

import com.signalgate.pulse.database.daos.SyncHistoryDao
import com.signalgate.pulse.database.entities.SyncHistoryEntry

/**
 * SyncHistoryRepository wraps [SyncHistoryDao] and provides the production data path
 * for all sync-history read and write operations.
 */
class SyncHistoryRepository(private val syncHistoryDao: SyncHistoryDao) {
    companion object {
        const val RETENTION_DAYS = 30
        const val RETENTION_WINDOW_MS = RETENTION_DAYS * 24L * 60L * 60L * 1000L
    }

    suspend fun insertSyncHistory(entry: SyncHistoryEntry) {
        syncHistoryDao.insertSyncHistory(entry)
        enforceRetention()
    }

    suspend fun getSyncHistoryBySourceId(sourceId: Int, limit: Int = 10): List<SyncHistoryEntry> {
        return syncHistoryDao.getSyncHistoryBySourceId(sourceId, limit)
    }

    suspend fun getRecentSyncHistory(limit: Int = 50): List<SyncHistoryEntry> {
        return syncHistoryDao.getRecentSyncHistory(limit)
    }

    suspend fun deleteOldSyncHistory(beforeTimestamp: Long) {
        syncHistoryDao.deleteOldSyncHistory(beforeTimestamp)
    }

    /** Enforces the owner-selected 30-day sync-history retention window. */
    suspend fun enforceRetention(now: Long = System.currentTimeMillis()) {
        syncHistoryDao.deleteOldSyncHistory(now - RETENTION_WINDOW_MS)
    }
}

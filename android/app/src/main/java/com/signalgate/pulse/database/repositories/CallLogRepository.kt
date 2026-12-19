package com.signalgate.pulse.database.repositories

import com.signalgate.pulse.data.security.SanitizationEngine
import com.signalgate.pulse.database.daos.CallLogDao
import com.signalgate.pulse.database.entities.CallLogEntry
import kotlinx.coroutines.flow.Flow

class CallLogRepository(private val callLogDao: CallLogDao) {
    companion object {
        const val RETENTION_DAYS = 30
        const val MAX_ROWS = 500
        const val RETENTION_WINDOW_MS = RETENTION_DAYS * 24L * 60L * 60L * 1000L
    }

    val allLogsFlow: Flow<List<CallLogEntry>> = callLogDao.getRecentCalls(100)

    /**
     * Security fix (audit finding): this is the write chokepoint for CallLogEntry,
     * which carries phoneNumber/normalizedPhoneNumber sourced from the raw telecom
     * caller-ID (the most externally-controlled, attacker-spoofable input in the
     * app). The caller (SignalGateCallScreeningService) now sanitizes upstream via
     * CallScreeningEngine, but this repository — as the actual Entity write
     * boundary — must not depend on that discipline being maintained by every
     * future caller. sanitizePhoneNumber() is idempotent (pure character removal
     * plus a length cap), so re-applying it here is always safe, never double-escapes.
     */
    suspend fun insertCallLog(entry: CallLogEntry) {
        val sanitized = entry.copy(
            phoneNumber = SanitizationEngine.sanitizePhoneNumber(entry.phoneNumber),
            normalizedPhoneNumber = SanitizationEngine.sanitizePhoneNumber(entry.normalizedPhoneNumber)
        )
        callLogDao.insertCallLog(sanitized)
        enforceRetention()
    }

    /** Enforces the owner-selected retention window: 30 days and at most 500 rows. */
    suspend fun enforceRetention(now: Long = System.currentTimeMillis()) {
        callLogDao.deleteOldCallLogs(now - RETENTION_WINDOW_MS)
        callLogDao.trimCallLogs(MAX_ROWS)
    }

    suspend fun getCallsByPhoneNumber(phoneNumber: String): List<CallLogEntry> {
        return callLogDao.getCallsByPhoneNumber(phoneNumber)
    }

    suspend fun updateCallLog(entry: CallLogEntry) {
        callLogDao.updateCallLog(entry)
    }

    suspend fun deleteCallLog(entry: CallLogEntry) {
        callLogDao.deleteCallLog(entry)
    }

    suspend fun getBlockedCallsCount(startTime: Long): Int {
        return callLogDao.getBlockedCallsCount(startTime)
    }

    suspend fun getCallsInRange(startTime: Long, endTime: Long): Int {
        return callLogDao.getCallsInRange(startTime, endTime)
    }
}

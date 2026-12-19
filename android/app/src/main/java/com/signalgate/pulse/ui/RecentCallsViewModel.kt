package com.signalgate.pulse.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.signalgate.pulse.database.entities.CallLogEntry
import com.signalgate.pulse.database.repositories.CallLogRepository
import com.signalgate.pulse.data.models.CallLogItem
import com.signalgate.pulse.data.models.CallType
import com.signalgate.pulse.logic.SecurityRuleRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal fun callLogDecisionLabel(decision: String, spamStatus: String? = null): String =
    if (decision == "SECURITY_FAILURE" || spamStatus == "SECURITY_FAILURE") {
        "Could not screen this call"
    } else {
        decision
    }

internal fun callLogTypeFor(decision: String, spamStatus: String? = null): CallType = when {
    decision == "SECURITY_FAILURE" || spamStatus == "SECURITY_FAILURE" -> CallType.SECURITY_FAILURE
    decision == "BLOCK" -> CallType.BLOCKED
    decision == "SCREEN" -> CallType.SPAM
    decision == "ALLOW" -> CallType.INCOMING
    else -> CallType.INCOMING
}

/**
 * Uses [CallLogRepository] and [SecurityRuleRepository] as the production data path.
 * Raw DAO access has been removed; all mutations go through the repository layer.
 */
class RecentCallsViewModel(
    private val callLogRepository: CallLogRepository,
    private val securityRuleRepository: SecurityRuleRepository
) : ViewModel() {

    // Preserves TelemetryViewModel’s UI transformation under the screen-owned
    // RecentCallsViewModel, eliminating the orphaned duplicate owner.
    private val dateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())

    val liveCallTelemetry: StateFlow<List<CallLogItem>> = callLogRepository.allLogsFlow
        .map { entityList ->
            entityList.map { entity ->
                CallLogItem(
                    id = entity.id.toString(),
                    phoneNumber = entity.phoneNumber,
                    location = "Unknown Location",
                    timestamp = dateFormat.format(Date(entity.timestamp)),
                    type = callLogTypeFor(entity.decision, entity.spamStatus),
                    matchedSources = entity.matchedSources?.split(",") ?: emptyList(),
                    riskConfidence = entity.confidence ?: 0
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _recentCalls = MutableStateFlow<List<CallLogEntry>>(emptyList())
    val recentCalls: StateFlow<List<CallLogEntry>> = _recentCalls

    init {
        loadRecentCalls()
    }

    fun loadRecentCalls() {
        viewModelScope.launch {
            callLogRepository.allLogsFlow.collect { entries ->
                _recentCalls.value = entries
            }
        }
    }

    fun blockNumber(phoneNumber: String) {
        viewModelScope.launch {
            securityRuleRepository.addManualBlock(phoneNumber)
        }
    }

    fun whitelistNumber(phoneNumber: String) {
        viewModelScope.launch {
            securityRuleRepository.addManualAllow(phoneNumber)
        }
    }
}

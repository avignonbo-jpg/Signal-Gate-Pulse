package com.signalgate.pulse.data.models

enum class CallType { INCOMING, OUTGOING, BLOCKED, SPAM, SECURITY_FAILURE }

data class CallLogItem(
    val id: String,
    val phoneNumber: String,
    val location: String,
    val timestamp: String,
    val type: CallType,
    val matchedSources: List<String>,
    val riskConfidence: Int // Percentage (e.g., 92%)
)

package com.signalgate.pulse.ui

import com.signalgate.pulse.data.models.CallType
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentCallsViewModelTest {

    @Test
    fun securityFailure_hasNeutralUserMessage() {
        assertEquals(
            "Could not screen this call",
            callLogDecisionLabel("SECURITY_FAILURE", "SECURITY_FAILURE")
        )
        assertEquals(
            "Could not screen this call",
            callLogDecisionLabel("ALLOW", "SECURITY_FAILURE")
        )
    }

    @Test
    fun normalDecisions_keepTheirExistingLabels() {
        assertEquals("BLOCK", callLogDecisionLabel("BLOCK", "BLOCKED"))
        assertEquals("ALLOW", callLogDecisionLabel("ALLOW", "UNKNOWN"))
        assertEquals("SCREEN", callLogDecisionLabel("SCREEN", "FLAGGED"))
    }

    @Test
    fun securityFailure_mapsToItsOwnCallType() {
        assertEquals(CallType.SECURITY_FAILURE, callLogTypeFor("SECURITY_FAILURE", null))
        assertEquals(CallType.SECURITY_FAILURE, callLogTypeFor("ALLOW", "SECURITY_FAILURE"))
        assertEquals(CallType.BLOCKED, callLogTypeFor("BLOCK", "BLOCKED"))
        assertEquals(CallType.SPAM, callLogTypeFor("SCREEN", "FLAGGED"))
        assertEquals(CallType.INCOMING, callLogTypeFor("ALLOW", "UNKNOWN"))
    }
}

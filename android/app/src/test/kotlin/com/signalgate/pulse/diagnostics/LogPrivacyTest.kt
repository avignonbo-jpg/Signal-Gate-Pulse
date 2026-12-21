package com.signalgate.pulse.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Test

class LogPrivacyTest {

    @Test
    fun masksPhoneNumberShapesInDiagnosticText() {
        assertEquals("Call [REDACTED-NUMBER] blocked", LogPrivacy.sanitize("Call 1234567890 blocked"))
        assertEquals("Call [REDACTED-NUMBER] blocked", LogPrivacy.sanitize("Call +442079460018 blocked"))
        assertEquals("Call [REDACTED-NUMBER] blocked", LogPrivacy.sanitize("Call (555) 123-4567 blocked"))
        assertEquals("Call [REDACTED-NUMBER] blocked", LogPrivacy.sanitize("Call 555-123-4567 blocked"))
        assertEquals("Call [REDACTED-NUMBER] blocked", LogPrivacy.sanitize("Call 555-1234 blocked"))
    }

    @Test
    fun keepsTimestampsAndVersionsReadable() {
        assertEquals(
            "2026-12-15 10:04:50.123 line version 1.2.3.4 ALLOW tier=CLEAN_UNKNOWN",
            LogPrivacy.sanitize("2026-12-15 10:04:50.123 line version 1.2.3.4 ALLOW tier=CLEAN_UNKNOWN")
        )
    }
}

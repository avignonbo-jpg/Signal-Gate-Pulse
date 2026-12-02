package com.signalgate.pulse.data.security

import org.junit.Assert.assertEquals
import org.junit.Test

class SanitizationEngineTest {
    @Test fun phoneNumber_nullAndBlankInputsReturnEmptyString() {
        assertEquals("", SanitizationEngine.sanitizePhoneNumber(null))
        assertEquals("", SanitizationEngine.sanitizePhoneNumber(""))
        assertEquals("", SanitizationEngine.sanitizePhoneNumber(" \t\n "))
    }

    @Test fun phoneNumber_removesCharactersOutsideAllowedSet() {
        assertEquals("+1 202 5550100", SanitizationEngine.sanitizePhoneNumber("+1 (202) 555-0100"))
    }

    @Test fun phoneNumber_preservesSupportedDialingCharacters() {
        assertEquals("+1 555*12#xX", SanitizationEngine.sanitizePhoneNumber("+1 555*12#xX"))
    }

    @Test fun phoneNumber_truncatesToThirtyCharacters() {
        val input = "+123456789012345678901234567890EXTRA"
        val result = SanitizationEngine.sanitizePhoneNumber(input)
        assertEquals(30, result.length)
        assertEquals(input.take(30), result)
    }

    @Test fun textField_nullAndBlankInputsReturnEmptyString() {
        assertEquals("", SanitizationEngine.sanitizeTextField(null))
        assertEquals("", SanitizationEngine.sanitizeTextField("   "))
    }

    @Test fun textField_escapesQuotesRemovesSemicolonsAndHtmlTags() {
        assertEquals(
            "O''Reilly alert(1) source",
            SanitizationEngine.sanitizeTextField(" O'Reilly; <script>alert(1)</script> source ")
        )
    }
}

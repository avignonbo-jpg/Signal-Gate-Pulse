package com.signalgate.pulse.data.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RulePatternValidatorTest {

    @Test
    fun acceptsCanonicalE164Prefixes() {
        assertEquals("+1900", RulePatternValidator.canonicalPrefixOrNull("+1900"))
        assertEquals("+1555123", RulePatternValidator.canonicalPrefixOrNull("+1555123"))
        assertEquals(
            "+123456789012345",
            RulePatternValidator.canonicalPrefixOrNull("+123456789012345")
        )
    }

    @Test
    fun rejectsWildcardsWhitespaceAndMalformedPrefixes() {
        val rejected = listOf(
            "1900",
            "+190",
            "+19",
            "+1",
            "+1900%",
            "+190_0",
            "+19.*",
            "+19 00",
            "+1900 ",
            " +1900",
            "+1900-",
            "+(190)",
            "+1234567890123456",
            "+0123",
            "+１２３４"
        )

        rejected.forEach { raw ->
            assertNull("Expected rejection for '$raw'", RulePatternValidator.canonicalPrefixOrNull(raw))
        }
    }
}

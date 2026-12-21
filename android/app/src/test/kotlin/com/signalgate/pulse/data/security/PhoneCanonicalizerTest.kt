package com.signalgate.pulse.data.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneCanonicalizerTest {

    @Test
    fun validUsAndInternationalNumbersBecomeStrictE164() {
        assertEquals("+15551234567", PhoneCanonicalizer.canonicalE164OrNull("+1 (555) 123-4567"))
        assertEquals("+13105551212", PhoneCanonicalizer.canonicalE164OrNull("(310) 555-1212"))
        assertEquals("+18005551212", PhoneCanonicalizer.canonicalE164OrNull("1.800.555.1212"))
        assertEquals("+442071838750", PhoneCanonicalizer.canonicalE164OrNull("+44 20 7183 8750"))
    }

    @Test
    fun malformedAndSpoofingShapesAreRejected() {
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("555+1234567"))
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("+1555+1234567"))
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("5551234567x123"))
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("+1555*12#"))
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("+١٢٣٤٥٦٧٨٩٠"))
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("123456"))
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("+0123456789"))
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("+1234567890123456"))
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull(""))
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull(null))
    }

    @Test
    fun localSevenDigitNumberRequiresCountryOrAreaCode() {
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("555-1234"))
    }

    @Test
    fun emergencyCodesAreTypedSeparatelyFromRules() {
        assertTrue(PhoneCanonicalizer.canonicalize("911") is CanonicalNumber.Emergency)
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("911"))
    }

    @Test
    fun formattedEmergencyCodes_stayOutsideTheRuleNamespace() {
        assertTrue(PhoneCanonicalizer.canonicalize("9-1-1") is CanonicalNumber.Emergency)
        assertTrue(PhoneCanonicalizer.canonicalize("+911") is CanonicalNumber.Emergency)
        assertEquals(null, PhoneCanonicalizer.canonicalE164OrNull("+911"))
        // A longer E.164 number that only starts with 911 is not an emergency code.
        assertEquals("+911234567890", PhoneCanonicalizer.canonicalE164OrNull("+911234567890"))
    }
}

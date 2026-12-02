package com.signalgate.pulse.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BloomFilterEngineTest {
    @Test fun insertedValues_areAlwaysPossibleMembers() {
        val filter = BloomFilterEngine(100, 0.01)
        val values = listOf("+12025550101", "+12025550102", "+442071838750", "555-0104")
        values.forEach(filter::insert)
        values.forEach { assertTrue("False negative for $it", filter.mightContain(it)) }
    }

    @Test fun emptyFilter_doesNotReportKnownUninsertedValue() {
        val filter = BloomFilterEngine(100, 0.01)
        assertFalse(filter.mightContain("known-value-not-inserted"))
    }

    @Test fun clear_removesPreviouslyInsertedMembershipBits() {
        val filter = BloomFilterEngine(100, 0.01)
        val value = "+12025550199"
        filter.insert(value)
        assertTrue(filter.mightContain(value))
        filter.clear()
        assertFalse(filter.mightContain(value))
    }

    @Test fun repeatedInsertion_preservesMembership() {
        val filter = BloomFilterEngine(100, 0.01)
        repeat(5) { filter.insert("+12025550123") }
        assertTrue(filter.mightContain("+12025550123"))
    }
}

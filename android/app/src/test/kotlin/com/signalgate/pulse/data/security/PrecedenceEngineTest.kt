package com.signalgate.pulse.data.security

import com.signalgate.pulse.data.models.CallType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PrecedenceEngineTest {
    @Test fun allowList_winsOverManualBlockAndBloomMatch_withoutDatabaseQuery() {
        val number = "+12025550101"
        val bloom = BloomFilterEngine(100, 0.01).apply { insert(number) }
        val engine = PrecedenceEngine(bloom, hashSetOf(number), hashSetOf(number))
        var queried = false
        val result = engine.evaluateIncomingCall(number) { queried = true; true }
        assertEquals(CallType.INCOMING, result)
        assertFalse(queried)
    }

    @Test fun manualBlock_winsOverBloomMiss_withoutDatabaseQuery() {
        val number = "+12025550102"
        val engine = PrecedenceEngine(
            BloomFilterEngine(100, 0.01), hashSetOf(), hashSetOf(number)
        )
        var queried = false
        val result = engine.evaluateIncomingCall(number) { queried = true; false }
        assertEquals(CallType.BLOCKED, result)
        assertFalse(queried)
    }

    @Test fun bloomMiss_returnsIncoming_withoutDatabaseQuery() {
        val engine = PrecedenceEngine(
            BloomFilterEngine(100, 0.01), hashSetOf(), hashSetOf()
        )
        var queried = false
        val result = engine.evaluateIncomingCall("+12025550103") { queried = true; true }
        assertEquals(CallType.INCOMING, result)
        assertFalse(queried)
    }

    @Test fun bloomHit_confirmedByDatabase_returnsSpam() {
        val number = "+12025550104"
        val bloom = BloomFilterEngine(100, 0.01).apply { insert(number) }
        val engine = PrecedenceEngine(bloom, hashSetOf(), hashSetOf())
        var queriedNumber: String? = null
        val result = engine.evaluateIncomingCall(number) { queriedNumber = it; true }
        assertEquals(CallType.SPAM, result)
        assertEquals(number, queriedNumber)
    }

    @Test fun bloomHitRejectedByDatabase_returnsIncoming() {
        val number = "+12025550105"
        val bloom = BloomFilterEngine(100, 0.01).apply { insert(number) }
        val engine = PrecedenceEngine(bloom, hashSetOf(), hashSetOf())
        var count = 0
        val result = engine.evaluateIncomingCall(number) { count++; false }
        assertEquals(CallType.INCOMING, result)
        assertEquals(1, count)
    }

    @Test fun invalidInput_returnsIncoming_withoutDatabaseQuery() {
        val engine = PrecedenceEngine(
            BloomFilterEngine(100, 0.01), hashSetOf(), hashSetOf()
        )
        var queried = false
        val result = engine.evaluateIncomingCall("!!!<>") { queried = true; true }
        assertEquals(CallType.INCOMING, result)
        assertFalse(queried)
    }
}

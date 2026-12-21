package com.signalgate.pulse.logic

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallVelocityTrackerTest {

    private var now = 1_000_000L

    @Test
    fun burst_triggersOnlyAtThirdCallInWindow() {
        val tracker = CallVelocityTracker(nowMs = { now })
        val number = "+15551230001"

        assertFalse(tracker.record(number).triggered)
        now += 1_000
        assertFalse(tracker.record(number).triggered)
        now += 1_000
        val result = tracker.record(number)

        assertTrue(result.triggered)
        assertTrue(result.reason!!.contains("3 calls"))
        assertTrue(result.confidence > 0)
    }

    @Test
    fun burst_windowExpiresAtExactBoundary() {
        val tracker = CallVelocityTracker(nowMs = { now })
        val number = "+15551230002"
        val start = now

        assertFalse(tracker.record(number).triggered)
        now = start + 1
        assertFalse(tracker.record(number).triggered)
        now = start + CallVelocityTracker.BURST_WINDOW_MS
        // The call at `start` is exactly at the window edge, so it expires.
        assertFalse(tracker.record(number).triggered)
        // Two in-window calls remain; one more crosses the threshold.
        assertTrue(tracker.record(number).triggered)
    }

    @Test
    fun neighborSweep_triggersAtFifthDistinctNumberOnSharedPrefix() {
        val tracker = CallVelocityTracker(
            nowMs = { now },
            burstThreshold = Int.MAX_VALUE
        )
        val numbers = (1..5).map { "+1555123000$it" }

        numbers.take(4).forEach { assertFalse(tracker.record(it).triggered) }
        val result = tracker.record(numbers[4])

        assertTrue(result.triggered)
        assertTrue(result.reason!!.contains("5 distinct"))
    }

    @Test
    fun neighborSweep_windowExpiresOldEntries() {
        val tracker = CallVelocityTracker(
            nowMs = { now },
            burstThreshold = Int.MAX_VALUE
        )
        (1..4).forEach { assertFalse(tracker.record("+1555123000$it").triggered) }

        now += CallVelocityTracker.SWEEP_WINDOW_MS

        assertFalse(tracker.record("+15551230005").triggered)
        assertFalse(tracker.record("+15551230006").triggered)
        assertFalse(tracker.record("+15551230007").triggered)
        assertFalse(tracker.record("+15551230008").triggered)
        assertTrue(tracker.record("+15551230009").triggered)
    }

    @Test
    fun clockReset_clearsStateAndSkipsLayer() {
        val tracker = CallVelocityTracker(nowMs = { now })
        val number = "+15551230010"

        assertFalse(tracker.record(number).triggered)
        assertFalse(tracker.record(number).triggered)

        now -= 10_000
        assertFalse(tracker.record(number).triggered) // reset; not a block
        assertFalse(tracker.record(number).triggered) // fresh call 1
        now += 1
        assertFalse(tracker.record(number).triggered) // fresh call 2
        now += 1
        assertTrue(tracker.record(number).triggered)  // fresh call 3
    }

    @Test
    fun lruEviction_boundsCacheAndForgetsOldNumber() {
        val tracker = CallVelocityTracker(
            nowMs = { now },
            maxEntries = 2,
            burstThreshold = 2,
            sweepThreshold = Int.MAX_VALUE
        )
        val a = "+12125550101"
        val b = "+13105550102"

        assertFalse(tracker.record(a).triggered)
        now += 1
        assertFalse(tracker.record(b).triggered)
        assertTrue(tracker.trackedEntries() <= 2)

        now += 1
        // A's entries were evicted by B, so this starts a fresh window.
        assertFalse(tracker.record(a).triggered)
        assertTrue(tracker.trackedEntries() <= 2)
    }

    @Test
    fun rotatingSpoofBurst_triggersOnSharedPrefixWithoutAnyNumberTriple() {
        val tracker = CallVelocityTracker(
            nowMs = { now },
            burstThreshold = 3
        )
        val numbers = listOf("+15551230001", "+15551230002", "+15551230003")

        assertFalse(tracker.record(numbers[0]).triggered)
        assertFalse(tracker.record(numbers[1]).triggered)
        assertFalse(tracker.record(numbers[2]).triggered)
        assertFalse(tracker.record(numbers[0]).triggered)
        val result = tracker.record(numbers[1])

        assertTrue(result.triggered)
        assertTrue(result.reason!!.contains("nearby numbers"))
    }

    @Test
    fun singleNumberRedialOutsideBurstWindow_doesNotTriggerPrefixAggregate() {
        val tracker = CallVelocityTracker(nowMs = { now }, burstThreshold = 3)
        val number = "+15551230009"

        repeat(6) {
            assertFalse(tracker.record(number).triggered)
            now += 2 * 60_000L
        }
    }

    @Test
    fun unrelatedPrefixes_doNotTriggerSweep() {
        val tracker = CallVelocityTracker(
            nowMs = { now },
            burstThreshold = Int.MAX_VALUE
        )
        val numbers = listOf(
            "+15551230001",
            "+15561230002",
            "+15571230003",
            "+15581230004",
            "+15591230005"
        )

        numbers.forEach { assertFalse(tracker.record(it).triggered) }
    }
}

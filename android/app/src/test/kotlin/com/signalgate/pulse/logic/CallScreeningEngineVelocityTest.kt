package com.signalgate.pulse.logic

import com.signalgate.pulse.CallTier
import com.signalgate.pulse.database.repositories.DataSourceRepository
import com.signalgate.pulse.database.repositories.HeuristicsMode
import com.signalgate.pulse.database.repositories.SettingKeys
import com.signalgate.pulse.database.repositories.SettingRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class CallScreeningEngineVelocityTest {

    private var now = 1_000_000L

    @Test
    fun thirdCallFromSameNumber_mapsToReviewScreen() = runBlocking {
        val engine = engineForMode(HeuristicsMode.BALANCED)
        val number = "+15551234567"

        val first = engine.screenCall(number, null)
        val second = engine.screenCall(number, null)
        now += 1_000
        val third = engine.screenCall(number, null)

        assertEquals(CallTier.CLEAN_UNKNOWN, first.tier)
        assertEquals(CallTier.CLEAN_UNKNOWN, second.tier)
        assertEquals(CallTier.HEURISTIC_FLAG, third.tier)
        assertEquals(ScreeningAction.SCREEN, third.callDecision)
        assertTrue(third.matchedSources.single().contains("Velocity"))
        assertEquals(60, third.confidence)
        assertEquals(NotificationPolicy.REVIEW_AVAILABLE, third.screeningDecision.notificationPolicy)
        assertTrue(third.screeningDecision.reviewCardRequired)
    }

    @Test
    fun heuristicsOff_skipsVelocityLayer() = runBlocking {
        val engine = engineForMode(HeuristicsMode.OFF)
        val number = "+15551234567"

        repeat(4) {
            val result = engine.screenCall(number, null)
            assertEquals(CallTier.CLEAN_UNKNOWN, result.tier)
            assertEquals(ScreeningAction.ALLOW, result.callDecision)
        }
    }

    @Test
    fun stirPassedCallbacks_skipVelocityLayer() = runBlocking {
        val tracker = CallVelocityTracker(
            nowMs = { now },
            burstThreshold = 1,
            sweepThreshold = 1
        )
        val engine = engineForMode(
            mode = HeuristicsMode.BALANCED,
            stirLevel = "PASSED",
            tracker = tracker
        )

        repeat(5) {
            val result = engine.screenCall("+15551234567", null)
            assertEquals(CallTier.CLEAN_UNKNOWN, result.tier)
            assertEquals(ScreeningAction.ALLOW, result.callDecision)
        }
        assertEquals(0, tracker.trackedEntries())
    }

    @Test
    fun conservativeMode_ignoresVelocityBelowThreshold() = runBlocking {
        val engine = engineForMode(HeuristicsMode.CONSERVATIVE, stirLevel = "UNKNOWN")
        val number = "+15551234567"

        repeat(4) {
            val result = engine.screenCall(number, null)
            assertEquals(CallTier.CLEAN_UNKNOWN, result.tier)
            assertEquals(ScreeningAction.ALLOW, result.callDecision)
        }
    }

    @Test
    fun failedStirBurst_flagsAtConservativeThresholdWithHighConfidence() = runBlocking {
        val engine = engineForMode(HeuristicsMode.CONSERVATIVE, stirLevel = "FAILED")
        val number = "+15551234567"

        val results = (1..3).map { engine.screenCall(number, null) }
        val third = results.last()

        assertEquals(CallTier.HEURISTIC_FLAG, third.tier)
        assertEquals(ScreeningAction.SCREEN, third.callDecision)
        assertEquals(75, third.confidence)
        assertTrue(third.matchedSources.single().contains("Velocity"))
    }

    @Test
    fun rotatingSpoofBurst_flagsAtBalanced() = runBlocking {
        val engine = engineForMode(HeuristicsMode.BALANCED, stirLevel = "UNKNOWN")
        val numbers = listOf("+15551230001", "+15551230002", "+15551230003")

        assertEquals(ScreeningAction.ALLOW, engine.screenCall(numbers[0], null).callDecision)
        assertEquals(ScreeningAction.ALLOW, engine.screenCall(numbers[1], null).callDecision)
        assertEquals(ScreeningAction.ALLOW, engine.screenCall(numbers[2], null).callDecision)
        assertEquals(ScreeningAction.ALLOW, engine.screenCall(numbers[0], null).callDecision)
        val fifth = engine.screenCall(numbers[1], null)

        assertEquals(CallTier.HEURISTIC_FLAG, fifth.tier)
        assertEquals(ScreeningAction.SCREEN, fifth.callDecision)
        assertTrue(fifth.matchedSources.single().contains("nearby numbers"))
    }

    private suspend fun engineForMode(
        mode: HeuristicsMode,
        stirLevel: String = "UNKNOWN",
        tracker: CallVelocityTracker = CallVelocityTracker(nowMs = { now })
    ): CallScreeningEngine {
        val repository = mock<DataSourceRepository>()
        whenever(repository.getCallDecision(any())).thenReturn(
            DataSourceRepository.CallDecision("ALLOW", "no rule matched", 0, "default")
        )
        val settings = mock<SettingRepository>()
        whenever(settings.getSettingValue(SettingKeys.HEURISTICS_MODE)).thenReturn(mode.key)
        return CallScreeningEngine(
            repository = repository,
            settingRepository = settings,
            velocityTracker = tracker,
            stirLevelProvider = { stirLevel }
        )
    }
}

package com.signalgate.pulse.logic

import com.signalgate.pulse.CallTier
import com.signalgate.pulse.database.repositories.DataSourceRepository
import com.signalgate.pulse.database.repositories.HeuristicsMode
import com.signalgate.pulse.database.repositories.SettingKeys
import com.signalgate.pulse.database.repositories.SettingRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

/**
 * Emergency and user-approved VIP invariants.
 *
 * Emergency calls and explicit ALLOW entries must never be shadowed by broad
 * prefix rules or by a hot velocity timeline. These tests use a tracker with
 * thresholds of 1, so any recorded call would immediately flag.
 */
class CallScreeningEngineInvariantTest {

    private var now = 1_000_000L

    @Test
    fun emergencyNumbers_neverShadowedByPatternRulesOrVelocity() = runBlocking {
        val repository = mock<DataSourceRepository>()
        whenever(repository.getCallDecision(any())).thenReturn(
            DataSourceRepository.CallDecision("BLOCK", "Pattern: +1", 100, "pattern")
        )
        val settings = mock<SettingRepository>()
        whenever(settings.getSettingValue(SettingKeys.HEURISTICS_MODE))
            .thenReturn(HeuristicsMode.AGGRESSIVE.key)
        val tracker = CallVelocityTracker(
            nowMs = { now },
            burstThreshold = 1,
            sweepThreshold = 1
        )
        val engine = CallScreeningEngine(
            repository = repository,
            settingRepository = settings,
            velocityTracker = tracker
        )

        val emergencyInputs = listOf("911", "9-1-1", "112", "999", "110", "000", "111", "119", "+911")
        repeat(3) {
            emergencyInputs.forEach { input ->
                val result = engine.screenCall(input, null)
                assertEquals("$input must stay ALLOW", ScreeningAction.ALLOW, result.callDecision)
                assertEquals("$input must stay ALLOWLISTED", CallTier.ALLOWLISTED, result.tier)
            }
        }
        verify(repository, never()).getCallDecision(any())
        assertEquals(0, tracker.trackedEntries())
    }

    @Test
    fun manualAllowVip_neverShadowedByHotVelocity() = runBlocking {
        val vip = "+15551234567"
        val repository = mock<DataSourceRepository>()
        whenever(repository.getCallDecision(vip)).thenReturn(
            DataSourceRepository.CallDecision("ALLOW", "Allow list", 100, "manual_allow")
        )
        val settings = mock<SettingRepository>()
        whenever(settings.getSettingValue(SettingKeys.HEURISTICS_MODE))
            .thenReturn(HeuristicsMode.AGGRESSIVE.key)
        val tracker = CallVelocityTracker(
            nowMs = { now },
            burstThreshold = 1,
            sweepThreshold = 1
        )
        val engine = CallScreeningEngine(
            repository = repository,
            settingRepository = settings,
            velocityTracker = tracker
        )

        repeat(5) {
            val result = engine.screenCall(vip, null)
            assertEquals(ScreeningAction.ALLOW, result.callDecision)
            assertEquals(CallTier.ALLOWLISTED, result.tier)
        }
        verify(repository, times(5)).getCallDecision(vip)
        assertEquals(0, tracker.trackedEntries())
    }
}

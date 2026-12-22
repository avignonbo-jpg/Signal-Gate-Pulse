package com.signalgate.pulse.logic

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncBatteryPolicyTest {

    @Test
    fun lowBattery_matchesWorkManagerThresholdAndChargingState() {
        assertTrue(SyncBatteryPolicy.isBatteryLow(capacityPercent = 15, isCharging = false))
        assertTrue(SyncBatteryPolicy.isBatteryLow(capacityPercent = 1, isCharging = false))
        assertFalse(SyncBatteryPolicy.isBatteryLow(capacityPercent = 16, isCharging = false))
        assertFalse(SyncBatteryPolicy.isBatteryLow(capacityPercent = 10, isCharging = true))
        assertFalse(SyncBatteryPolicy.isBatteryLow(capacityPercent = -1, isCharging = false))
    }

    @Test
    fun warning_showsOnlyForLowBatteryStaleDataAndSettingOff() {
        assertTrue(
            SyncBatteryPolicy.shouldWarnSyncDelayed(
                batteryLow = true,
                allowSyncOnLowBattery = false,
                hasStaleEnabledFederalSource = true
            )
        )
        assertFalse(
            SyncBatteryPolicy.shouldWarnSyncDelayed(
                batteryLow = false,
                allowSyncOnLowBattery = false,
                hasStaleEnabledFederalSource = true
            )
        )
        assertFalse(
            SyncBatteryPolicy.shouldWarnSyncDelayed(
                batteryLow = true,
                allowSyncOnLowBattery = true,
                hasStaleEnabledFederalSource = true
            )
        )
        assertFalse(
            SyncBatteryPolicy.shouldWarnSyncDelayed(
                batteryLow = true,
                allowSyncOnLowBattery = false,
                hasStaleEnabledFederalSource = false
            )
        )
    }
}

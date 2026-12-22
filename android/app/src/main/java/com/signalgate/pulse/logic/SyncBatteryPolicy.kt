package com.signalgate.pulse.logic

import android.content.Context
import android.os.BatteryManager

/**
 * Low-battery policy for automatic source sync.
 *
 * WorkManager's not-low-battery constraint holds work when the battery is at or
 * below 15% and the device is not charging. The UI uses the same rule so its
 * warning matches what WorkManager will do.
 */
object SyncBatteryPolicy {
    /** Matches WorkManager's BatteryNotLowTracker threshold (15%). */
    const val LOW_BATTERY_THRESHOLD_PERCENT = 15

    /** Current battery percent and whether WorkManager would hold battery-constrained work. */
    data class BatteryStatus(val percent: Int?, val isLow: Boolean)

    fun batteryStatus(context: Context): BatteryStatus {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            ?: return BatteryStatus(percent = null, isLow = false)
        val capacity = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            .takeIf { it in 0..100 }
        return BatteryStatus(
            percent = capacity,
            isLow = capacity != null && isBatteryLow(capacity, batteryManager.isCharging)
        )
    }

    internal fun isBatteryLow(capacityPercent: Int, isCharging: Boolean): Boolean =
        !isCharging && capacityPercent in 0..LOW_BATTERY_THRESHOLD_PERCENT

    /**
     * Warn when enabled federal data is stale, the battery is low, and the user
     * has not allowed automatic sync on low battery.
     */
    fun shouldWarnSyncDelayed(
        batteryLow: Boolean,
        allowSyncOnLowBattery: Boolean,
        hasStaleEnabledFederalSource: Boolean
    ): Boolean = batteryLow && !allowSyncOnLowBattery && hasStaleEnabledFederalSource
}

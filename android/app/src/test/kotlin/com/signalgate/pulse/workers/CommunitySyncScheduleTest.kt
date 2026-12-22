package com.signalgate.pulse.workers

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import java.util.concurrent.TimeUnit

class CommunitySyncScheduleTest {

    private val workManager = mock<WorkManager>()

    @Test
    fun updateSchedule_removesAndRestoresBatteryConstraintOnDailyJob() {
        CommunitySyncWorker.applyScheduleUpdate(workManager, allowSyncOnLowBattery = true)
        CommunitySyncWorker.applyScheduleUpdate(workManager, allowSyncOnLowBattery = false)

        val captor = argumentCaptor<PeriodicWorkRequest>()
        verify(workManager, times(2)).enqueueUniquePeriodicWork(
            eq(CommunitySyncWorker.WORK_NAME),
            eq(ExistingPeriodicWorkPolicy.UPDATE),
            captor.capture()
        )
        val (lowBatteryAllowed, batteryRequired) = captor.allValues

        assertTrue(lowBatteryAllowed.workSpec.isPeriodic)
        assertEquals(TimeUnit.HOURS.toMillis(24), lowBatteryAllowed.workSpec.intervalDuration)
        assertEquals(
            NetworkType.CONNECTED,
            lowBatteryAllowed.workSpec.constraints.requiredNetworkType
        )
        assertFalse(lowBatteryAllowed.workSpec.constraints.requiresBatteryNotLow())

        assertTrue(batteryRequired.workSpec.isPeriodic)
        assertEquals(TimeUnit.HOURS.toMillis(24), batteryRequired.workSpec.intervalDuration)
        assertEquals(
            NetworkType.CONNECTED,
            batteryRequired.workSpec.constraints.requiredNetworkType
        )
        assertTrue(batteryRequired.workSpec.constraints.requiresBatteryNotLow())
    }
}

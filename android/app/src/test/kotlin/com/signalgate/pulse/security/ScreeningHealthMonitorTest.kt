package com.signalgate.pulse.security

import android.content.Context
import com.signalgate.pulse.database.daos.SettingDao
import com.signalgate.pulse.database.entities.SettingEntry
import com.signalgate.pulse.database.repositories.SettingKeys
import com.signalgate.pulse.database.repositories.SettingRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock

class ScreeningHealthMonitorTest {

    private class FakeSettingDao : SettingDao {
        val values = mutableMapOf<String, String>()

        override suspend fun insertSetting(setting: SettingEntry): Long {
            values[setting.key] = setting.value
            return 1
        }

        override suspend fun updateSetting(setting: SettingEntry) {
            values[setting.key] = setting.value
        }

        override suspend fun getSettingByKey(key: String): SettingEntry? =
            values[key]?.let { SettingEntry(key = key, value = it) }

        override suspend fun getSettingValue(key: String): String? = values[key]

        override suspend fun updateSettingValue(key: String, value: String, timestamp: Long) {
            values[key] = value
        }

        override suspend fun getAllSettings(): List<SettingEntry> =
            values.map { SettingEntry(key = it.key, value = it.value) }
    }

    @Test
    fun roleLost_postsOncePerCooldownAndReturnsFalse() = runBlocking {
        val dao = FakeSettingDao()
        val start = 1_700_000_000_000L
        var now = start
        var postCount = 0
        val subject = ScreeningHealthMonitor(
            context = mock<Context>(),
            settingRepository = SettingRepository(dao),
            nowMs = { now },
            roleHeldProvider = { false },
            notificationsAllowedProvider = { true },
            notificationPoster = { postCount++ }
        )

        assertFalse(subject.verifyAndNotify())
        assertEquals(1, postCount)
        assertEquals(start.toString(), dao.values[SettingKeys.SECURITY_ALERT_LAST_POSTED])

        now = start + 1_000
        assertFalse(subject.verifyAndNotify())
        assertEquals(1, postCount)

        now = start + ScreeningHealthMonitor.ALERT_COOLDOWN_MS
        assertFalse(subject.verifyAndNotify())
        assertEquals(2, postCount)
        assertEquals(now.toString(), dao.values[SettingKeys.SECURITY_ALERT_LAST_POSTED])
    }

    @Test
    fun roleHeld_doesNotPostOrReadThrottleSetting() = runBlocking {
        val dao = FakeSettingDao()
        var postCount = 0
        val subject = ScreeningHealthMonitor(
            context = mock<Context>(),
            settingRepository = SettingRepository(dao),
            nowMs = { 1_700_000_000_000L },
            roleHeldProvider = { true },
            notificationsAllowedProvider = { true },
            notificationPoster = { postCount++ }
        )

        assertTrue(subject.verifyAndNotify())
        assertEquals(0, postCount)
        assertTrue(dao.values.isEmpty())
    }

    @Test
    fun notificationsDenied_doesNotPostOrThrottle() = runBlocking {
        val dao = FakeSettingDao()
        var postCount = 0
        val subject = ScreeningHealthMonitor(
            context = mock<Context>(),
            settingRepository = SettingRepository(dao),
            nowMs = { 1_700_000_000_000L },
            roleHeldProvider = { false },
            notificationsAllowedProvider = { false },
            notificationPoster = { postCount++ }
        )

        assertFalse(subject.verifyAndNotify())
        assertEquals(0, postCount)
        assertTrue(dao.values.isEmpty())
    }

    @Test
    fun posterFailure_doesNotSetThrottle() = runBlocking {
        val dao = FakeSettingDao()
        val subject = ScreeningHealthMonitor(
            context = mock<Context>(),
            settingRepository = SettingRepository(dao),
            nowMs = { 1_700_000_000_000L },
            roleHeldProvider = { false },
            notificationsAllowedProvider = { true },
            notificationPoster = { error("post failed") }
        )

        assertFalse(subject.verifyAndNotify())
        assertTrue(dao.values.isEmpty())
    }
}

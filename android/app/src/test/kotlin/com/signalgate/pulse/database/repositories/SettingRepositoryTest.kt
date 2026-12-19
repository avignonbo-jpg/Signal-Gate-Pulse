package com.signalgate.pulse.database.repositories

import com.signalgate.pulse.database.daos.SettingDao
import com.signalgate.pulse.database.entities.SettingEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class SettingRepositoryTest {
    private val dao: SettingDao = mock()
    private val repository = SettingRepository(dao)

    @Test fun setSetting_insertsWhenKeyDoesNotExist() = runBlocking {
        whenever(dao.getSettingByKey("theme")).thenReturn(null)
        whenever(dao.insertSetting(any())).thenReturn(1L)
        repository.setSetting("theme", "dark")
        val inserted = argumentCaptor<SettingEntry>()
        verify(dao).insertSetting(inserted.capture())
        assertEquals("theme", inserted.firstValue.key)
        assertEquals("dark", inserted.firstValue.value)
        verify(dao, never()).updateSettingValue(any(), any(), any())
    }

    @Test fun setSetting_updatesWhenKeyAlreadyExists(): Unit = runBlocking {
        whenever(dao.getSettingByKey("theme")).thenReturn(SettingEntry(key = "theme", value = "light"))
        repository.setSetting("theme", "dark")
        verify(dao).updateSettingValue(eq("theme"), eq("dark"), any())
        verify(dao, never()).insertSetting(any())
    }

    @Test fun getSettingValue_forwardsNullableValue(): Unit = runBlocking {
        whenever(dao.getSettingValue("missing")).thenReturn(null)
        assertNull(repository.getSettingValue("missing"))
        verify(dao).getSettingValue("missing")
    }

    @Test fun getSettingByKey_returnsDaoEntity() = runBlocking {
        val expected = SettingEntry(key = "language", value = "en")
        whenever(dao.getSettingByKey("language")).thenReturn(expected)
        assertEquals(expected, repository.getSettingByKey("language"))
    }

    @Test fun getAllSettings_returnsDaoList() = runBlocking {
        val expected = listOf(SettingEntry(key = "theme", value = "dark"), SettingEntry(key = "language", value = "en"))
        whenever(dao.getAllSettings()).thenReturn(expected)
        assertEquals(expected, repository.getAllSettings())
    }

    @Test fun setSetting_rethrowsDaoFailure() = runBlocking {
        val failure = IllegalStateException("database unavailable")
        whenever(dao.getSettingByKey("theme")).thenThrow(failure)
        try {
            repository.setSetting("theme", "dark")
            throw AssertionError("Expected DAO failure to propagate")
        } catch (actual: IllegalStateException) {
            assertSame(failure, actual)
        }
    }
}

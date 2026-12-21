package com.signalgate.pulse.logic

import com.signalgate.pulse.database.SignalGateDatabase
import com.signalgate.pulse.database.daos.UnifiedEntryDao
import com.signalgate.pulse.database.entities.UnifiedEntryEntity
import com.signalgate.pulse.database.repositories.DataSourceRepository
import com.signalgate.pulse.database.repositories.SettingRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

/**
 * Phase 0.1 / 0.8 regression coverage.
 *
 * Manual decision-affecting operations must route through the Layer 5
 * SecurityRuleRepository boundary rather than allowing feature callers to
 * construct their own DAO mutation path.
 */
class SecurityRuleRepositoryMutationBoundaryTest {

    @Test
    fun addManualBlock_constructsEntryForDataSourceBoundary() = runBlocking {
        val dataSourceRepository = mock<DataSourceRepository>()
        val repository = repository(dataSourceRepository)

        repository.addManualBlock("+15551234567", "User's block reason")

        val entries = argumentCaptor<List<UnifiedEntryEntity>>()
        verify(dataSourceRepository).insertEntriesAuthoritative(entries.capture())
        verify(dataSourceRepository).rebuildDerivedIndexes()
        val entry = entries.firstValue.single()
        assertEquals("+15551234567", entry.phoneNumber)
        assertEquals("BLOCK", entry.action)
        assertEquals(42, entry.sourceId)
        assertEquals("User's block reason", entry.metadata)
    }

    @Test
    fun addManualAllow_routesAllowEntryThroughDataSourceRepository() = runBlocking {
        val dataSourceRepository = mock<DataSourceRepository>()
        val repository = repository(dataSourceRepository)

        repository.addManualAllow("+15551234567", "User's allow reason")

        val entries = argumentCaptor<List<UnifiedEntryEntity>>()
        verify(dataSourceRepository).insertEntriesAuthoritative(entries.capture())
        verify(dataSourceRepository).rebuildDerivedIndexes()
        val entry = entries.firstValue.single()
        assertEquals("ALLOW", entry.action)
        assertEquals(42, entry.sourceId)
        assertEquals("User's allow reason", entry.metadata)
    }

    @Test
    fun addManualBlock_removesConflictingAllowRulesBeforeInsert() = runBlocking {
        val dataSourceRepository = mock<DataSourceRepository>()
        val dao = mock<UnifiedEntryDao>()
        val settings = mock<SettingRepository>()
        whenever(settings.getSettingValue("manual_source_id")).thenReturn("42")
        whenever(settings.getSettingValue("contacts_source_id")).thenReturn("84")
        val repository = SecurityRuleRepository(
            dataSourceRepository = dataSourceRepository,
            database = mock<SignalGateDatabase>(),
            unifiedEntryDao = dao,
            settingRepository = settings
        )

        repository.addManualBlock("(555) 123-4567")

        verify(dao).deleteEntriesByNumberActionAndSources(
            phoneNumber = eq("+15551234567"),
            action = eq("ALLOW"),
            sourceIds = eq(listOf(42, 84))
        )
    }

    @Test
    fun addManualBlockPattern_routesPatternEntryThroughDataSourceBoundary() = runBlocking {
        val dataSourceRepository = mock<DataSourceRepository>()
        val repository = repository(dataSourceRepository)

        repository.addManualBlockPattern("+1900", "Toll-free spam prefix", confidence = 85)

        val entries = argumentCaptor<List<UnifiedEntryEntity>>()
        verify(dataSourceRepository).insertEntriesAuthoritative(entries.capture())
        verify(dataSourceRepository).rebuildDerivedIndexes()
        val entry = entries.firstValue.single()
        assertEquals("+1900", entry.phoneNumber)
        assertEquals("BLOCK", entry.action)
        assertEquals(true, entry.isPattern)
        assertEquals(42, entry.sourceId)
        assertEquals(85, entry.confidence)
        assertEquals("Toll-free spam prefix", entry.metadata)
    }

    @Test
    fun addManualBlockPattern_rejectsWildcardPrefixBeforeWrite(): Unit = runBlocking {
        val dataSourceRepository = mock<DataSourceRepository>()
        val repository = repository(dataSourceRepository)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addManualBlockPattern("+190%") }
        }
        Unit
    }

    @Test
    fun removeRule_routesNormalizedKeyToAuthoritativeDao() = runBlocking {
        val dataSourceRepository = mock<DataSourceRepository>()
        val dao = mock<UnifiedEntryDao>()
        val repository = repository(dataSourceRepository, dao)

        repository.removeRule("5551234567")

        verify(dao).deleteEntryByNumberAndSource("+15551234567", 42)
    }

    private suspend fun repository(
        dataSourceRepository: DataSourceRepository,
        unifiedEntryDao: UnifiedEntryDao = mock()
    ): SecurityRuleRepository {
        val settings = mock<SettingRepository>()
        whenever(settings.getSettingValue("manual_source_id")).thenReturn("42")
        return SecurityRuleRepository(
            dataSourceRepository = dataSourceRepository,
            database = mock<SignalGateDatabase>(),
            unifiedEntryDao = unifiedEntryDao,
            settingRepository = settings
        )
    }
}

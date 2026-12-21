package com.signalgate.pulse.database.repositories

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.signalgate.pulse.data.security.BloomFilterEngine
import com.signalgate.pulse.database.SignalGateDatabase
import com.signalgate.pulse.database.daos.SourceDao
import com.signalgate.pulse.database.daos.UnifiedEntryDao
import com.signalgate.pulse.database.entities.SourceEntity
import com.signalgate.pulse.database.entities.UnifiedEntryEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Real-Room coverage for the user-approved VIP invariant.
 *
 * A Contacts Allow List source that the user switched off must still honor
 * its ALLOW entries. A broad block pattern from an enabled source must not
 * shadow that VIP.
 */
@RunWith(RobolectricTestRunner::class)
class DataSourceRepositoryVipPrecedenceTest {

    private lateinit var database: SignalGateDatabase
    private lateinit var sourceDao: SourceDao
    private lateinit var entryDao: UnifiedEntryDao
    private lateinit var repository: DataSourceRepository

    @Before
    fun setUp() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        database = Room.inMemoryDatabaseBuilder(application, SignalGateDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sourceDao = database.sourceDao()
        entryDao = database.unifiedEntryDao()
        repository = DataSourceRepository(
            sourceDao = sourceDao,
            entryDao = entryDao,
            bloomFilter = BloomFilterEngine(),
            patternBloomFilter = BloomFilterEngine()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun disabledContactsSourceAllow_stillBeatsEnabledBroadPattern(): Unit = runBlocking {
        val vip = "+15551234567"
        val contactsSourceId = sourceDao.insertSource(
            SourceEntity(
                name = "Contacts Allow List",
                type = "MANUAL",
                pathOrUrl = "contacts",
                isEnabled = false,
                priority = 100
            )
        ).toInt()
        val externalSourceId = sourceDao.insertSource(
            SourceEntity(
                name = "External Blocklist",
                type = "FTC",
                pathOrUrl = "remote",
                isEnabled = true,
                priority = 85
            )
        ).toInt()
        entryDao.insertEntry(
            UnifiedEntryEntity(
                phoneNumber = vip,
                action = "ALLOW",
                sourceId = contactsSourceId,
                category = "Contact"
            )
        )
        entryDao.insertEntry(
            UnifiedEntryEntity(
                phoneNumber = "+1555",
                action = "BLOCK",
                sourceId = externalSourceId,
                isPattern = true,
                confidence = 100
            )
        )

        // Run with the Bloom filters ready too, matching production startup.
        repository.rehydrateBloomFilters()
        val decision = repository.getCallDecision(vip)

        assertEquals("ALLOW", decision.action)
        assertEquals("manual_allow", decision.source)
    }

    @Test
    fun disabledSourceBlock_isStillIgnored(): Unit = runBlocking {
        val number = "+15551234568"
        val disabledSourceId = sourceDao.insertSource(
            SourceEntity(
                name = "Disabled External",
                type = "FTC",
                pathOrUrl = "remote",
                isEnabled = false,
                priority = 85
            )
        ).toInt()
        entryDao.insertEntry(
            UnifiedEntryEntity(
                phoneNumber = number,
                action = "BLOCK",
                sourceId = disabledSourceId
            )
        )

        val decision = repository.getCallDecision(number)

        assertEquals("ALLOW", decision.action)
        assertEquals("default", decision.source)
    }
}

package com.signalgate.pulse.logic

import com.signalgate.pulse.database.entities.SourceEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReliableSourceManagerPolicyTest {

    @Test
    fun automaticSync_allowsMissingAndEnabledSources_butSkipsDisabledSources() {
        assertTrue(ReliableSourceManager.shouldSyncAutomatically(null))
        assertTrue(
            ReliableSourceManager.shouldSyncAutomatically(
                SourceEntity(name = "Enabled", type = "FTC", pathOrUrl = "test")
            )
        )
        assertFalse(
            ReliableSourceManager.shouldSyncAutomatically(
                SourceEntity(
                    name = "Disabled",
                    type = "FTC",
                    pathOrUrl = "test",
                    isEnabled = false
                )
            )
        )
    }

    @Test
    fun freshness_allowsFreshEnabledSources_andFlagsMissingEmptyOldOrEnabledStaleSources() {
        val now = 10L * ReliableSourceManager.STALE_AFTER_MS
        val fresh = SourceEntity(
            name = "Fresh",
            type = "FTC",
            pathOrUrl = "test",
            lastSynced = now - 1_000L,
            lastAcceptedSnapshot = now - 1_000L,
            entriesCount = 5
        )

        assertFalse(ReliableSourceManager.isSourceStale(fresh, now))
        assertTrue(ReliableSourceManager.isSourceStale(null, now))
        assertTrue(ReliableSourceManager.isSourceStale(fresh.copy(entriesCount = 0), now))
        assertTrue(
            ReliableSourceManager.isSourceStale(
                fresh.copy(
                    lastSynced = now - ReliableSourceManager.STALE_AFTER_MS,
                    lastAcceptedSnapshot = now - ReliableSourceManager.STALE_AFTER_MS
                ),
                now
            )
        )
        assertTrue(
            ReliableSourceManager.isSourceStale(
                fresh.copy(lastSynced = 0L, lastAcceptedSnapshot = null),
                now
            )
        )
        assertFalse(
            ReliableSourceManager.isSourceStale(
                fresh.copy(
                    isEnabled = false,
                    lastSynced = 0L,
                    lastAcceptedSnapshot = null,
                    entriesCount = 0
                ),
                now
            )
        )
    }

    @Test
    fun freshness_usesTheNewestSuccessTimestamp() {
        val now = 10L * ReliableSourceManager.STALE_AFTER_MS
        val old = now - ReliableSourceManager.STALE_AFTER_MS
        val fresh = now - 1_000L
        val source = SourceEntity(
            name = "Source",
            type = "FTC",
            pathOrUrl = "test",
            lastSynced = fresh,
            lastAcceptedSnapshot = old,
            entriesCount = 5
        )

        assertFalse(ReliableSourceManager.isSourceStale(source, now))
        assertFalse(
            ReliableSourceManager.isSourceStale(
                source.copy(lastSynced = old, lastAcceptedSnapshot = fresh),
                now
            )
        )
    }

    @Test
    fun isManagedFederalSource_requiresMatchingTypeAndName() {
        assertTrue(
            ReliableSourceManager.isManagedFederalSource(
                SourceEntity(name = "FTC Do Not Call Registry", type = "FTC", pathOrUrl = "managed-ftc")
            )
        )
        assertTrue(
            ReliableSourceManager.isManagedFederalSource(
                SourceEntity(name = "FCC Consumer Complaints", type = "FCC", pathOrUrl = "managed-fcc")
            )
        )
        assertFalse(
            ReliableSourceManager.isManagedFederalSource(
                SourceEntity(name = "Manual User Rules", type = "MANUAL", pathOrUrl = "local")
            )
        )
        assertFalse(
            ReliableSourceManager.isManagedFederalSource(
                SourceEntity(name = "Contacts Allow List", type = "MANUAL", pathOrUrl = "contacts")
            )
        )
        assertFalse(
            ReliableSourceManager.isManagedFederalSource(
                SourceEntity(name = "Not the FTC row", type = "FTC", pathOrUrl = "managed-ftc")
            )
        )
        assertFalse(
            ReliableSourceManager.isManagedFederalSource(
                SourceEntity(name = "Not the FCC row", type = "FCC", pathOrUrl = "managed-fcc")
            )
        )
    }
}

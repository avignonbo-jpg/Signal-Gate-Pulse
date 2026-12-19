
package com.signalgate.pulse.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.signalgate.pulse.database.entities.SourceEntity
import com.signalgate.pulse.database.entities.UnifiedEntryEntity
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

/**
 * Exercises the actual SQLCipher-backed Room open-helper path used by
 * SecureDatabase, using isolated test database files.
 *
 * These tests deliberately do not open, delete, or modify the app's
 * production secure_signal.db or its Keystore-wrapped passphrase.
 */
@RunWith(AndroidJUnit4::class)
class SqlCipherInstrumentedTest {

    private lateinit var context: Context
    private val createdDatabaseNames = mutableListOf<String>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        // The net.zetetic artifact requires explicit native-library loading.
        System.loadLibrary("sqlcipher")
    }

    @After
    fun tearDown() {
        createdDatabaseNames.forEach { name ->
            context.deleteDatabase(name)
        }
        createdDatabaseNames.clear()
    }

    /**
     * Verifies:
     * - Room opens through SQLCipher's SupportOpenHelperFactory.
     * - Actual application entities can be inserted and queried.
     * - The database file does not have the plaintext SQLite header.
     * - Data survives closing and reopening with the same passphrase.
     */
    @Test
    fun encryptedRoomDatabase_roundTripsAndPersistsAfterReopen() {
        val dbName = newDatabaseName()
        val passphrase = "sqlcipher-461-roundtrip-${UUID.randomUUID()}"
            .toByteArray(Charsets.UTF_8)

        var database = openEncryptedDatabase(dbName, passphrase)

        try {
            val sourceId = runBlocking {
                insertFixture(database, "roundtrip")
            }

            database.close()

            val databaseFile = context.getDatabasePath(dbName)
            assertTrue(
                "SQLCipher database file should exist after close",
                databaseFile.isFile
            )
            assertTrue(
                "SQLCipher database file should contain data",
                databaseFile.length() > 16L
            )
            assertNotPlaintextSqlite(databaseFile)

            // Reopen the same file with the same passphrase.
            database = openEncryptedDatabase(dbName, passphrase)

            val source = runBlocking {
                database.sourceDao().getSourceByName("SQLCipher Test roundtrip")
            }

            assertNotNull(
                "Source row should survive encrypted database reopen",
                source
            )
            assertEquals("MANUAL", source!!.type)

            val entries = runBlocking {
                database.unifiedEntryDao()
                    .findEntriesByPhoneNumber("+15550001111")
            }

            assertEquals(
                "Related application entity should survive encrypted reopen",
                1,
                entries.size
            )
            assertEquals("BLOCK", entries.single().action)
            assertEquals(sourceId, entries.single().sourceId)
        } finally {
            database.close()
            passphrase.fill(0)
        }
    }

    /**
     * Verifies that a wrong passphrase cannot open the encrypted database,
     * and that the failed attempt does not prevent a subsequent correct open.
     */
    @Test
    fun encryptedRoomDatabase_rejectsWrongPassphraseAndPreservesData() {
        val dbName = newDatabaseName()
        val correctPassphrase = "sqlcipher-461-correct-${UUID.randomUUID()}"
            .toByteArray(Charsets.UTF_8)
        val wrongPassphrase = "sqlcipher-461-wrong-${UUID.randomUUID()}"
            .toByteArray(Charsets.UTF_8)

        var database = openEncryptedDatabase(dbName, correctPassphrase)

        try {
            runBlocking {
                insertFixture(database, "wrong-key")
            }
            database.close()

            assertNotPlaintextSqlite(context.getDatabasePath(dbName))

            val wrongDatabase = openEncryptedDatabase(dbName, wrongPassphrase)
            var wrongOpenFailure: Throwable? = null

            try {
                // Force the underlying SQLCipher database open now.
                // Room's builder itself may defer opening until first access.
                wrongDatabase.openHelper.writableDatabase
            } catch (failure: Throwable) {
                wrongOpenFailure = failure
            } finally {
                wrongDatabase.close()
            }

            assertNotNull(
                "Opening an encrypted database with the wrong passphrase must fail",
                wrongOpenFailure
            )

            // A failed wrong-key attempt must not destroy or rewrite the DB.
            database = openEncryptedDatabase(dbName, correctPassphrase)

            val source = runBlocking {
                database.sourceDao().getSourceByName("SQLCipher Test wrong-key")
            }

            assertNotNull(
                "Correct passphrase should still open the original database",
                source
            )

            val entries = runBlocking {
                database.unifiedEntryDao()
                    .findEntriesByPhoneNumber("+15550001111")
            }

            assertEquals(
                "Original encrypted data should remain readable",
                1,
                entries.size
            )
            assertEquals("BLOCK", entries.single().action)
        } finally {
            database.close()
            correctPassphrase.fill(0)
            wrongPassphrase.fill(0)
        }
    }

    private fun openEncryptedDatabase(
        name: String,
        passphrase: ByteArray
    ): SignalGateDatabase {
        return Room.databaseBuilder(
            context,
            SignalGateDatabase::class.java,
            name
        )
            .openHelperFactory(SupportOpenHelperFactory(passphrase))
            .build()
    }

    private suspend fun insertFixture(
        database: SignalGateDatabase,
        suffix: String
    ): Int {
        val sourceId = database.sourceDao().insertSource(
            SourceEntity(
                name = "SQLCipher Test $suffix",
                type = "MANUAL",
                pathOrUrl = "sqlcipher-instrumentation-test",
                isEnabled = true
            )
        ).toInt()

        assertTrue("Inserted source should have a positive ID", sourceId > 0)

        database.unifiedEntryDao().insertEntry(
            UnifiedEntryEntity(
                phoneNumber = "+15550001111",
                action = "BLOCK",
                sourceId = sourceId,
                isPattern = false,
                category = "SQLCIPHER_TEST"
            )
        )

        return sourceId
    }

    private fun assertNotPlaintextSqlite(databaseFile: File) {
        assertTrue("Database file must exist", databaseFile.isFile)

        val header = ByteArray(16)
        val bytesRead = databaseFile.inputStream().use { input ->
            input.read(header)
        }

        assertEquals("Expected to read the database header", 16, bytesRead)

        val plaintextSqliteHeader = "SQLite format 3\u0000"
            .toByteArray(Charsets.US_ASCII)

        assertFalse(
            "Encrypted database must not expose the plaintext SQLite file header",
            header.contentEquals(plaintextSqliteHeader)
        )
    }

    private fun newDatabaseName(): String {
        val name = "sqlcipher_instrumented_${UUID.randomUUID()}.db"
        createdDatabaseNames += name
        return name
    }
}

package com.signalgate.pulse.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.signalgate.pulse.database.entities.SourceEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

/**
 * Process-termination persistence check for the production SQLCipher database
 * and the Android Keystore-wrapped passphrase.
 *
 * scripts/check-sqlcipher-16kb-runtime.sh drives this test in two separate
 * instrumentation runs after `pm clear`:
 *   1. `-e pulse.processDeathPhase write` commits a marker source row.
 *   2. `adb shell am force-stop com.signalgate.multipoint.pulse` kills the process.
 *   3. `-e pulse.processDeathPhase verify` starts a new process, reopens the
 *      database, asserts the marker row survived, then deletes it.
 *
 * The normal connected suite runs without the phase argument, so this test is
 * skipped there (it needs the external force-stop harness). It does not change
 * the JVM unit-test total.
 */
@RunWith(AndroidJUnit4::class)
class ProcessDeathPersistenceTest {

    companion object {
        const val MARKER_NAME = "Process Death Persistence Marker"
    }

    @Test
    fun committedEncryptedWrite_survivesForceStop() {
        val phase = InstrumentationRegistry.getArguments().getString("pulse.processDeathPhase")
        assumeTrue(
            "Run from scripts/check-sqlcipher-16kb-runtime.sh with -e pulse.processDeathPhase=write|verify",
            phase == "write" || phase == "verify"
        )

        val database = GlobalContext.get().get<SignalGateDatabase>()
        runBlocking {
            when (phase) {
                "write" -> {
                    assertNull(
                        "Marker must not exist before the fresh write",
                        database.sourceDao().getSourceByName(MARKER_NAME)
                    )
                    database.sourceDao().insertSource(
                        SourceEntity(
                            name = MARKER_NAME,
                            type = "MANUAL",
                            pathOrUrl = "process-death-test"
                        )
                    )
                    assertNotNull(
                        "Marker must be committed before process termination",
                        database.sourceDao().getSourceByName(MARKER_NAME)
                    )
                }
                "verify" -> {
                    val persisted = database.sourceDao().getSourceByName(MARKER_NAME)
                    assertNotNull(
                        "Marker committed before force-stop must survive process death and cold reopen",
                        persisted
                    )
                    database.sourceDao().deleteSource(persisted!!)
                    assertNull(
                        "Marker must be removed after verification",
                        database.sourceDao().getSourceByName(MARKER_NAME)
                    )
                }
                else -> throw AssertionError("Unexpected process-death phase: $phase")
            }
        }
    }
}

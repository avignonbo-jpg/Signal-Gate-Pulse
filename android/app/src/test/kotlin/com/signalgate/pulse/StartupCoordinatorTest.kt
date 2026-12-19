package com.signalgate.pulse

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StartupCoordinatorTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Before
    fun setUp() {
        StartupCoordinator.resetForTests()
    }

    @After
    fun tearDown() {
        scope.cancel()
        StartupCoordinator.resetForTests()
    }

    @Test
    fun start_returnsTrueWhenInitializerFinishesInsideBudget() = runBlocking {
        val finished = StartupCoordinator.start(scope, budgetMs = 1_000L) {
            delay(10)
        }
        assertTrue(finished)
        assertTrue(withTimeout(1_000L) { StartupCoordinator.awaitDatabaseReady() })
    }

    @Test
    fun start_returnsFalseAfterBudgetButInitializerContinuesToCompletion() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val finished = StartupCoordinator.start(scope, budgetMs = 25L) {
            gate.await()
        }
        assertFalse(finished)

        gate.complete(Unit)
        assertTrue(
            "background initialization must still finish after the startup budget",
            withTimeout(1_000L) { StartupCoordinator.awaitDatabaseReady() }
        )
    }

    @Test
    fun start_reportsFailureWhenInitializerThrows() = runBlocking {
        val finished = StartupCoordinator.start(scope, budgetMs = 1_000L) {
            throw IllegalStateException("seed failed")
        }
        assertFalse(finished)
        assertFalse(withTimeout(1_000L) { StartupCoordinator.awaitDatabaseReady() })
    }
}

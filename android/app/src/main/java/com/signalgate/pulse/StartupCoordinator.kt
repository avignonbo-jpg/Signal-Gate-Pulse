package com.signalgate.pulse

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Runs one-time startup initialization with a bounded wait in Application.onCreate().
 *
 * The application waits at most [DATABASE_INIT_BUDGET_MS] before onCreate() returns.
 * If initialization is slower, it continues in the background so it can still finish,
 * and the call-screening path waits for it inside [DECISION_BUDGET_MS].
 */
object StartupCoordinator {
    const val DATABASE_INIT_BUDGET_MS = 1_000L
    const val DECISION_BUDGET_MS = 3_500L

    private const val TAG = "StartupCoordinator"

    private val lock = Any()

    @Volatile
    private var ready = CompletableDeferred<Boolean>()

    private var readyLatch = CountDownLatch(1)

    @Volatile
    private var initializationResult: Boolean? = null

    private var started = false

    /**
     * Starts [initializer] once and waits up to [budgetMs].
     * Returns true only when initialization finished successfully inside the wait.
     */
    fun start(
        scope: CoroutineScope,
        budgetMs: Long = DATABASE_INIT_BUDGET_MS,
        initializer: suspend () -> Unit
    ): Boolean {
        val targetReady: CompletableDeferred<Boolean>
        val targetLatch: CountDownLatch
        synchronized(lock) {
            targetReady = ready
            targetLatch = readyLatch
            if (!started) {
                started = true
                scope.launch(Dispatchers.IO) {
                    val succeeded = try {
                        initializer()
                        true
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        Timber.tag(TAG).e(e, "Startup initialization failed")
                        false
                    }
                    initializationResult = succeeded
                    targetReady.complete(succeeded)
                    targetLatch.countDown()
                }
            }
        }
        val finished = try {
            targetLatch.await(budgetMs, TimeUnit.MILLISECONDS)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
        return finished && initializationResult == true
    }

    /**
     * Suspends until initialization succeeds or fails. The caller owns the timeout.
     */
    suspend fun awaitDatabaseReady(): Boolean = ready.await()

    internal fun resetForTests() {
        synchronized(lock) {
            ready = CompletableDeferred()
            readyLatch = CountDownLatch(1)
            initializationResult = null
            started = false
        }
    }
}

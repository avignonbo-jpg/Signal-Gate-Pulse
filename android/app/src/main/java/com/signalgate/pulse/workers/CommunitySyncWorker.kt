package com.signalgate.pulse.workers

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.signalgate.pulse.logic.ReliableSourceManager
import com.signalgate.pulse.security.ScreeningHealthMonitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import timber.log.Timber
import java.util.concurrent.TimeUnit

/**
 * CommunitySyncWorker — Phase 2.5 (Contract §5.3).
 * The legacy “Community” name is retained; this worker syncs configured federal
 * sources and does not rename the sources or their persisted identifiers.
 * Ordinary constrained WorkManager background execution with exponential backoff;
 * this worker does not use foreground execution or a ForegroundInfo notification.
 * Idempotent, retryable vs fatal errors.
 */
class CommunitySyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val reliableSourceManager: ReliableSourceManager by inject()
    private val screeningHealthMonitor: ScreeningHealthMonitor by inject()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val onlyIfStale = inputData.getBoolean(KEY_ONLY_IF_STALE, false)
        if (onlyIfStale) {
            val stale = try {
                reliableSourceManager.hasStaleFederalSources()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Could not check source freshness; running startup sync")
                true
            }
            if (!stale) {
                Timber.i("Startup sync skipped: federal source data is fresh")
                return@withContext Result.success()
            }
            Timber.i("Startup sync: federal source data is missing or stale")
        }

        Timber.i("CommunitySyncWorker started")

        try {
            screeningHealthMonitor.verifyAndNotify()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Screening role health check failed before sync")
        }

        try {
            val results = reliableSourceManager.syncAllFederalSources()
            val successCount = results.count { it.success }

            if (successCount == results.size) {
                Timber.i("All sources synced successfully")
                Result.success()
            } else {
                Timber.w("Partial sync failure")
                Result.retry() // exponential backoff via WorkRequest
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Sync worker fatal error")
            Result.failure()
        }
    }

    companion object {
        private const val TAG = "CommunitySyncWorker"

        /** Single unique-work name for this worker — used by enqueueUniquePeriodicWork(). */
        const val WORK_NAME = "community_sync"

        /** Unique one-time work name for the stale-data startup catch-up. */
        internal const val STARTUP_WORK_NAME = "community_sync_startup"
        internal const val KEY_ONLY_IF_STALE = "only_if_stale"

        private const val SYNC_INTERVAL_HOURS = 24L
        private const val BACKOFF_DELAY_MINUTES = 10L

        /**
         * Schedules CommunitySyncWorker as a daily periodic job with exponential
         * backoff on failure and network/battery constraints.
         *
         * This is the single source of truth for scheduling this worker — call it
         * once from MainApplication.onCreate() and nowhere else. (Previously,
         * MainApplication.scheduleCommunitySync() enqueued its own separate,
         * constraint-less periodic request under the same work name — two
         * competing definitions of the same job. That duplicate has been removed;
         * this is now the only place "community_sync" is enqueued.)
         *
         * KEEP_EXISTING means a running or already-enqueued periodic job is never
         * cancelled and re-enqueued on every app launch — one job total, no
         * duplicate syncs across restarts.
         */
        fun schedule(context: Context) {
            val request = periodicRequest(requiresBatteryNotLow = true)

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )

            Timber.tag(TAG).i("Scheduled: daily, backoff=${BACKOFF_DELAY_MINUTES}min exponential, network+battery constraints")
        }

        /**
         * Applies the user's low-battery sync choice to the existing unique
         * periodic job. The battery constraint is kept by default; it is removed
         * only when the user turns on "Sync on low battery" in Data Sources.
         */
        fun updateSchedule(context: Context, allowSyncOnLowBattery: Boolean) {
            applyScheduleUpdate(WorkManager.getInstance(context), allowSyncOnLowBattery)
        }

        internal fun applyScheduleUpdate(
            workManager: WorkManager,
            allowSyncOnLowBattery: Boolean
        ) {
            val request = periodicRequest(requiresBatteryNotLow = !allowSyncOnLowBattery)

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )

            Timber.tag(TAG).i(
                "Updated: daily sync, low-battery allowed=$allowSyncOnLowBattery"
            )
        }

        private fun periodicRequest(requiresBatteryNotLow: Boolean): PeriodicWorkRequest =
            PeriodicWorkRequestBuilder<CommunitySyncWorker>(
                SYNC_INTERVAL_HOURS, TimeUnit.HOURS
            )
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    BACKOFF_DELAY_MINUTES, TimeUnit.MINUTES
                )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .setRequiresBatteryNotLow(requiresBatteryNotLow)
                        .build()
                )
                .build()

        /**
         * Runs one catch-up sync soon after app start when enabled federal data is
         * missing, empty, or older than 24 hours. Uses network constraint only so a
         * low battery (for example 12%) does not delay the short fetch. KEEP prevents
         * duplicate catch-up jobs while one is still pending or running.
         */
        fun scheduleStartupCatchUp(context: Context) {
            val request = OneTimeWorkRequestBuilder<CommunitySyncWorker>()
                .setInputData(workDataOf(KEY_ONLY_IF_STALE to true))
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                STARTUP_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request
            )

            Timber.tag(TAG).i("Scheduled: startup catch-up when source data is stale, network constraint")
        }
    }
}

package com.signalgate.pulse

import android.app.Application
import androidx.work.Configuration
import com.signalgate.pulse.di.KoinWorkerFactory
import com.signalgate.pulse.di.appModule
import com.signalgate.pulse.di.initializeDatabase
import com.signalgate.pulse.di.rehydrateBloomFiltersInBackground
import com.signalgate.pulse.di.runRetentionMaintenanceInBackground
import com.signalgate.pulse.di.verifyScreeningHealthInBackground
import com.signalgate.pulse.database.repositories.SettingKeys
import com.signalgate.pulse.database.repositories.SettingRepository
import com.signalgate.pulse.diagnostics.AppLogCapture
import com.signalgate.pulse.security.SecurityUtils
import com.signalgate.pulse.ui.notifications.NotificationChannelManager
import com.signalgate.pulse.workers.CommunitySyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/**
 * MainApplication — app entry point.
 *
 * Startup ordering (Architecture Contract §2 — BINDING):
 * Android can cold-start a fresh process to deliver a CallScreeningService
 * callback before any Activity launches. StartupCoordinator therefore waits up
 * to DATABASE_INIT_BUDGET_MS (1 s) inside onCreate() for database seeding, then
 * lets initialization continue in the background. CallScreeningService waits
 * for the same readiness signal inside its 3.5 s decision budget.
 *
 * Bloom-filter rehydration and retention maintenance run in [applicationScope]
 * only after database readiness succeeds. They are not on the blocking path.
 *
 * [AppLogCapture] is installed in all builds for release testing under the
 * owner's policy. Remove or restrict it, and the caller-number log lines, before
 * the public v1 release.
 */
class MainApplication : Application(), Configuration.Provider {


    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()

        // Starts the sqlcipher native library load in parallel with Koin startup.
        // SecureDatabase also loads the library when first used; both calls hit
        // the same class init lock, so the warmup only hides latency.
        Thread {
            try {
                System.loadLibrary("sqlcipher")
            } catch (e: Throwable) {
                Timber.e(e, "SQLCipher native library preload failed")
            }
        }.start()

        StartupDiagnostics.mark(StartupDiagnostics.Event.APPLICATION_ON_CREATE_BEGIN)
        val startupBeginMs = System.currentTimeMillis()
        fun elapsed() = System.currentTimeMillis() - startupBeginMs

        SecurityUtils.enableStrictMode()

        // Release-testing policy: the in-app Logcat viewer and caller-number log
        // lines stay available for live-device testing until the owner's pre-v1
        // cleanup. Remove or restrict this tree before public release.
        AppLogCapture.install()
        
        TelecomRoleDiagnostics.log(this)

        Timber.tag("SignalGate").i("STARTUP: onCreate begin, elapsed=0ms")

        StartupDiagnostics.mark(StartupDiagnostics.Event.KOIN_START_BEGIN)
        startKoin {
            androidLogger()
            androidContext(this@MainApplication)
            modules(appModule)
        }

        StartupDiagnostics.mark(StartupDiagnostics.Event.KOIN_STARTED)
        Timber.tag("SignalGate").i("STARTUP: Koin started, elapsed=${elapsed()}ms")

        StartupDiagnostics.mark(StartupDiagnostics.Event.DATABASE_INIT_BEGIN)
        val seeded = StartupCoordinator.start(applicationScope) {
            Timber.tag("SignalGate").i("STARTUP: DB init begin, elapsed=${elapsed()}ms")
            initializeDatabase(this@MainApplication)
            Timber.tag("SignalGate").i("STARTUP: DB init end, elapsed=${elapsed()}ms")
        }
        if (!seeded) {
            Timber.e(
                "SECURITY: Database initialization did not finish within " +
                    "${StartupCoordinator.DATABASE_INIT_BUDGET_MS}ms, elapsed=${elapsed()}ms — " +
                    "continuing in the background; screening will wait inside its decision budget"
            )
        }
        StartupDiagnostics.mark(StartupDiagnostics.Event.DATABASE_INIT_END)

        // These background jobs wait for StartupCoordinator database readiness
        // internally, so they never race the initialization above.
        rehydrateBloomFiltersInBackground(applicationScope)
        runRetentionMaintenanceInBackground(applicationScope)
        verifyScreeningHealthInBackground(applicationScope)

        // Phase 4.8: register all notification channels before any notification fires.
        // createAllChannels() is a no-op on API < 26 and safe to call repeatedly.
        NotificationChannelManager.createAllChannels(this)

        CommunitySyncWorker.schedule(this)
        // Catch up stale or missing federal data soon after startup. Wait for
        // database readiness so the source rows exist before the worker checks them.
        applicationScope.launch(Dispatchers.IO) {
            if (!StartupCoordinator.awaitDatabaseReady()) return@launch
            runCatching {
                val allowLowBattery = GlobalContext.get()
                    .get<SettingRepository>()
                    .getSettingValue(SettingKeys.SYNC_ON_LOW_BATTERY) == "true"
                CommunitySyncWorker.updateSchedule(this@MainApplication, allowLowBattery)
            }.onFailure { Timber.e(it, "Failed to apply low-battery sync schedule") }
            runCatching { CommunitySyncWorker.scheduleStartupCatchUp(this@MainApplication) }
                .onFailure { Timber.e(it, "Failed to schedule startup source sync") }
        }

        // Signals MainActivity's splash screen (installSplashScreen()'s
        // keepOnScreenCondition) that the bounded startup wait has finished.
        // Database setup may still be finishing in the background; screening
        // waits for that separately inside its own decision budget.
        AppReadiness.isReady.value = true
        StartupDiagnostics.mark(StartupDiagnostics.Event.APP_READINESS_TRUE)
        StartupDiagnostics.mark(StartupDiagnostics.Event.APPLICATION_ON_CREATE_END)

        Timber.tag("SignalGate").i("STARTUP: AppReadiness=true, total elapsed=${elapsed()}ms")
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(KoinWorkerFactory())
            .build()
}

/**
 * Signals whether MainApplication's startup work has completed. Read by
 * MainActivity's installSplashScreen().setKeepOnScreenCondition() so the splash
 * window stays up for the app's full cold-start duration rather than being
 * dismissed the instant the first Compose frame is ready to draw.
 */
object AppReadiness {
    val isReady: MutableStateFlow<Boolean> = MutableStateFlow(false)
}

package com.signalgate.pulse.di

import android.content.Context
import com.signalgate.pulse.database.DatabaseInitializer
import com.signalgate.pulse.database.SecureDatabase
import com.signalgate.pulse.database.SignalGateDatabase
import com.signalgate.pulse.database.daos.CallLogDao
import com.signalgate.pulse.database.daos.SettingDao
import com.signalgate.pulse.database.daos.SourceDao
import com.signalgate.pulse.database.repositories.CallLogRepository
import com.signalgate.pulse.database.repositories.DataSourceRepository
import com.signalgate.pulse.database.repositories.SyncHistoryRepository
import com.signalgate.pulse.database.repositories.PendingCardRepository
import com.signalgate.pulse.database.repositories.SettingRepository
import com.signalgate.pulse.data.repositories.ContactsRepository
import com.signalgate.pulse.logic.CallRiskEvaluator
import com.signalgate.pulse.logic.CallScreeningEngine
import com.signalgate.pulse.logic.CallVelocityTracker
import com.signalgate.pulse.security.ScreeningHealthMonitor
import com.signalgate.pulse.logic.ReliableSourceManager
import com.signalgate.pulse.logic.SecurityRuleRepository
import com.signalgate.pulse.logic.SourceSyncUseCase
import com.signalgate.pulse.ui.BlockedNumbersViewModel
import com.signalgate.pulse.ui.RecentCallsViewModel
import com.signalgate.pulse.ui.dashboard.DashboardViewModel
import com.signalgate.pulse.ui.digest.PendingCardViewModel
import com.signalgate.pulse.ui.onboarding.OnboardingViewModel
import com.signalgate.pulse.ui.notifications.PulseHapticsController
import com.signalgate.pulse.ui.notifications.PulseTriggerLimiter
import com.signalgate.pulse.ui.screens.SettingsViewModel
import com.signalgate.pulse.ui.screens.SourcesViewModel
import com.signalgate.pulse.ui.viewmodels.ContactsViewModel
import com.signalgate.pulse.ui.viewmodels.LogcatViewModel
import com.signalgate.pulse.workers.CommunitySyncWorker
import com.signalgate.pulse.StartupCoordinator
import com.signalgate.pulse.StartupDiagnostics
import com.signalgate.pulse.data.security.BloomFilterEngine
import com.signalgate.pulse.data.security.SecureCsvParser
import com.signalgate.pulse.data.security.SnapshotSanityValidator
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * AppModule — Koin DI bindings per Architecture Contract §2.
 *
 * Module split (one per layer):
 *   databaseModule  — Layer 3 Persistence: SignalGateDatabase, all DAOs
 *   repositoryModule — Layer 3 Persistence: all repositories
 *   engineModule    — Layer 2 Security/Parsing and Layer 4 Domain engines
 *   viewModelModule — Layer 6 Presentation: one viewModel{} per screen (Contract §4)
 *   workerModule    — Layer 1 Platform/Edge CoroutineWorker bindings via KoinWorkerFactory (Contract §2)
 *
 * Startup ordering (BINDING per Contract §2):
 * MainApplication starts database initialization through StartupCoordinator.
 * The coordinator waits up to 1 s in onCreate(), then finishes in the background.
 * CallScreeningService waits for the same readiness signal inside its 3.5 s budget.
 */

/**
 * databaseModule — Provides Room database and all DAOs.
 * Scope: Single instance per app lifetime.
 *
 * DAOs exposed:
 *   - SourceDao: CRUD on data sources
 *   - UnifiedEntryDao: CRUD on unified blocklist entries
 *   - CallLogDao: CRUD on call screening history
 *   - SettingDao: CRUD on app settings
 *   - SyncHistoryDao: CRUD on sync history
 *   - PendingCardDao: CRUD on pending notification cards
 */
val databaseModule = module {
    single<SignalGateDatabase> {
        SecureDatabase.getDatabase(androidContext())
    }
    single { get<SignalGateDatabase>().sourceDao() }
    single { get<SignalGateDatabase>().unifiedEntryDao() }
    single { get<SignalGateDatabase>().callLogDao() }
    single { get<SignalGateDatabase>().settingDao() }
    single { get<SignalGateDatabase>().syncHistoryDao() }
    single { get<SignalGateDatabase>().pendingCardDao() }
    single { PendingCardRepository(get()) }  // Phase 1.4
}

/**
 * repositoryModule — Provides Layer 3 Persistence repositories.
 * Scope: Single instance per app lifetime.
 *
 * Repositories mediate access between Layer 4 Domain/Layer 5 Application logic
 * and Layer 3 Persistence. No direct DAO access crosses the UI boundary.
 * No direct DAO access from UI or engines — all goes through repositories.
 *
 * Bloom fast-pass wiring: DataSourceRepository takes the two BloomFilterEngine
 * singletons from engineModule — the default instance for exact phone numbers
 * and "patternBloom" for block-pattern prefixes.
 */
val repositoryModule = module {
    single { DataSourceRepository(get(), get(), get(), get(named("patternBloom"))) }
    single { CallLogRepository(get()) }
    single { SyncHistoryRepository(get()) }
    single { ContactsRepository(androidContext()) }

    // SecurityRuleRepository is the single mutation boundary for user rules and
    // source sync activation. It owns the manual-source lookup and derived-index rebuild.
    single { SecurityRuleRepository(get(), get(), get(), get()) }
    single { SettingRepository(get()) } // Added for architecture drift fix — Roadmap Step 0.4
}

/**
 * engineModule — Provides Layer 2 Security/Parsing, Layer 4 Domain, and
 * Layer 5 Application engines.
 * Scope: Single instance per app lifetime.
 *
 * Layer responsibilities:
 * - Layer 2 Security/Parsing: secure CSV parsing and input normalization
 * - Layer 4 Domain: call-risk evaluation and screening decisions
 * - Layer 5 Application: reliable-source transport and synchronization orchestration
 *
 * These engines are stateless and safe to share as singletons.
 */
val engineModule = module {
    // Layer 2 Security/Parsing — input sanitization boundary
    single { BloomFilterEngine() }
    // Bloom fast-pass wiring (this session): a second, separate BloomFilterEngine
    // instance dedicated to block-pattern prefixes (see DataSourceRepository's
    // patternPrefixes()). Kept separate from the exact-number instance
    // above rather than sharing one bit array — mixing two different string
    // domains (full numbers vs. short prefixes) into one filter would inflate
    // the false-positive rate for both without any benefit.
    single(named("patternBloom")) { BloomFilterEngine() }
    single { SecureCsvParser() }
    single { SnapshotSanityValidator() }

    // Layer 5 Application — transport boundary (OkHttp, TLS, timeouts owned here)
    // Security fix (audit finding): third get() resolves the SecureCsvParser
    // singleton registered above — ReliableSourceManager now streams federal CSV
    // feeds through it instead of a hand-rolled parser. See ReliableSourceManager.
    single { ReliableSourceManager(get(), get(), get(), get(), get()) }
    single { SourceSyncUseCase(get(), get()) }

    // Layer 4 Domain — decision boundary
    // CallRiskEvaluator is a stateless object — registered so CallScreeningEngine
    // receives it via constructor injection for testability.
    single { CallRiskEvaluator }
    single { CallVelocityTracker() }
    single { CallScreeningEngine(get(), get(), get(), get()) } // SettingRepository + bounded velocity layer
}

/**
 * viewModelModule — Provides Layer 6 Presentation ViewModel instances for all screens.
 * Scope: Per-screen lifecycle (Compose Navigation handles creation/destruction).
 *
 * Step 0.1 Change:
 * - DashboardViewModel now receives CallLogRepository as 2nd parameter.
 *   Used for direct CallLogDao access in refreshCounters() method (Step 2.5).
 *
 * Architecture Contract §4: Each screen gets exactly one ViewModel.
 * ViewModels are the sole interface between Layer 7 UI Composables and
 * Layer 5 Application/Layer 4 Domain logic.
 */
val viewModelModule = module {
    viewModel { ContactsViewModel(get(), get(), get()) }
    viewModel { DashboardViewModel(get(), get(), get(), get(), get()) } // includes screening health monitor

    // Phase 4.2: backs the real BlockAllowListScreen through the single
    // authoritative rule boundary. get() resolves by the declared type.
    viewModel { BlockedNumbersViewModel(get()) }
    viewModel { RecentCallsViewModel(get(), get()) }
    viewModel { LogcatViewModel() }
    viewModel { OnboardingViewModel(get()) } // Step 2.6: added SettingRepository for markOnboardingComplete
    viewModel { SettingsViewModel(get()) } // owns shield color and heuristics settings
    viewModel { PendingCardViewModel(get(), get()) }
    viewModel { SourcesViewModel(get(), get(), get()) } // Phase 0.4: real source sync boundary added
}

/**
 * notificationModule — Provides the Phase 2.1 UX consequence consumers.
 * Haptics and rate limiting are downstream of ScreeningDecision; neither may
 * alter the domain decision, audit record, or persisted review-card contract.
 */
val notificationModule = module {
    single { PulseHapticsController(androidContext()) }
    single { PulseTriggerLimiter() }
    single { ScreeningHealthMonitor(androidContext(), get()) }
}

/**
 * workerModule — Provides CoroutineWorker instances via KoinWorkerFactory.
 * Scope: Per-work lifecycle (WorkManager controls creation).
 *
 * Architecture Contract §2: Every CoroutineWorker shipping in v1 must be registered here.
 * Unregistered workers are not shippable.
 *
 * Step 0.1 (2026-07-02): workerModule activated.
 * CommunitySyncWorker is now registered here and scheduled daily via its own
 * companion function, CommunitySyncWorker.schedule(context) — called once from
 * MainApplication.onCreate(). (Fixed: this used to be duplicated in a second,
 * constraint-less scheduling path inside MainApplication itself; that has
 * been removed so there is exactly one place this job is enqueued.)
 *
 * KoinWorkerFactory resolves workers from this module when WorkManager needs them.
 * Ensures constructor injection is available for all background tasks.
 */
val workerModule = module {
    // Fixed (Phase 0.3): previously passed a 3rd argument, get(), to a constructor
    // that only takes (context, params) — CommunitySyncWorker resolves its own
    // dependencies (ReliableSourceManager) via `by inject()`
    // internally, so KoinWorkerFactory's parametersOf(appContext, workerParameters)
    // is already everything this factory needs to forward.
    factory { (context: android.content.Context, params: androidx.work.WorkerParameters) ->
        CommunitySyncWorker(context, params)
    }
}

/**
 * appModule — Master list of all modules.
 * Passed to Koin.startKoin() in MainApplication.onCreate().
 *
 * Order matters: Database → Repositories → Engines → ViewModels → Workers.
 * Dependencies flow downward; each layer depends only on layers below it.
 */
val appModule = listOf(
    databaseModule,
    repositoryModule,
    engineModule,
    viewModelModule,
    notificationModule,
    workerModule
)

/**
 * initializeDatabase — Seeds required local sources, then managed FTC/FCC rows.
 *
 * Called from MainApplication.onCreate() through StartupCoordinator, which waits
 * up to 1 s and then lets this suspend function finish in the background.
 * CallScreeningService waits for the same readiness signal inside its 3.5 s
 * budget. MANUAL/CONTACTS rows are seeded first; ReliableSourceManager then
 * ensures FTC/FCC rows on Dispatchers.IO without making network requests.
 *
 * Bloom rehydration is not called here. It runs in the background after database
 * readiness and is only a read-skip optimization.
 */
suspend fun initializeDatabase(context: Context) {
    StartupDiagnostics.mark(StartupDiagnostics.Event.SOURCE_SEED_BEGIN)
    val koin = org.koin.core.context.GlobalContext.get()
    val sourceDao = koin.get<SourceDao>()
    val settingDao = koin.get<SettingDao>()
    DatabaseInitializer.seedRequiredSources(context, sourceDao, settingDao)
    koin.get<ReliableSourceManager>().ensureFederalRows()
    StartupDiagnostics.mark(StartupDiagnostics.Event.SOURCE_SEED_END)
}

/**
 * Rebuilds Bloom filters in [scope] after StartupCoordinator reports database
 * readiness. This is a read-skip optimization only, so it stays off the
 * startup-blocking path and never changes a decision result.
 */
fun rehydrateBloomFiltersInBackground(scope: CoroutineScope) {
    val koin = org.koin.core.context.GlobalContext.get()
    scope.launch {
        if (!StartupCoordinator.awaitDatabaseReady()) return@launch
        koin.get<DataSourceRepository>().rehydrateBloomFilters()
    }
}

/**
 * Checks the call-screening role after database readiness and posts the
 * throttled SECURITY_ALERT notification when the role has been lost.
 */
fun verifyScreeningHealthInBackground(scope: CoroutineScope) {
    val koin = org.koin.core.context.GlobalContext.get()
    scope.launch(Dispatchers.IO) {
        if (!StartupCoordinator.awaitDatabaseReady()) return@launch
        runCatching { koin.get<ScreeningHealthMonitor>().verifyAndNotify() }
            .onFailure { Timber.w(it, "Screening role health check failed") }
    }
}

/**
 * Applies call-log (30 days / 500 rows) and sync-history (30 days) retention
 * off the startup-blocking path.
 */
fun runRetentionMaintenanceInBackground(scope: CoroutineScope) {
    val koin = org.koin.core.context.GlobalContext.get()
    scope.launch(Dispatchers.IO) {
        if (!StartupCoordinator.awaitDatabaseReady()) return@launch
        runCatching { koin.get<CallLogRepository>().enforceRetention() }
            .onFailure { Timber.w(it, "Call-log retention maintenance failed") }
        runCatching { koin.get<SyncHistoryRepository>().enforceRetention() }
            .onFailure { Timber.w(it, "Sync-history retention maintenance failed") }
    }
}

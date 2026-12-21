// DO NOT let this file's package/imports revert to com.signalgate.multipoint.
// This file was added to consumer-v1 independently of the 2026-08-14/15
// pulse-package-rename merge, so it was never run through that rename script.
// A prior CI run caught it still declaring "package com.signalgate.multipoint...",
// which broke compilation for every file that depends on this one (see
// PROJECT_LEDGER.md, 2026-08-14/15 entry). If this file is ever regenerated,
// restored from a backup/snapshot, or reintroduced via a future merge, verify
// its package and every import still say com.signalgate.pulse before trusting it,
// even if it lands with no conflict markers — "no conflict" is not the same as
// "correct," as this incident showed.
package com.signalgate.pulse.ui.onboarding

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.signalgate.pulse.database.repositories.HeuristicsMode
import com.signalgate.pulse.database.repositories.SettingKeys
import com.signalgate.pulse.database.repositories.SettingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

data class PermissionItem(
    val permission: String,
    val title: String,
    val description: String,
    val isRequired: Boolean,
    val isGranted: Boolean = false
)

class OnboardingViewModel(
    private val settingRepository: SettingRepository
) : ViewModel() {

    companion object {
        private const val TAG = "OnboardingViewModel"

        const val STEP_EULA = "eula"
        const val STEP_WELCOME = "welcome"
        const val STEP_PERMISSIONS = "permissions"
        const val STEP_CONTACTS = "contacts"
        const val STEP_SOURCES = "sources"
        const val STEP_RISK = "risk"

        private val RESUMABLE_STEPS = setOf(
            STEP_WELCOME, STEP_PERMISSIONS, STEP_CONTACTS, STEP_SOURCES, STEP_RISK
        )
    }

    // Only permissions the app actually uses. READ_PHONE_STATE, READ_PHONE_NUMBERS,
    // ANSWER_PHONE_CALLS, READ_CALL_LOG, and WRITE_CALL_LOG have no functional
    // callers in the app (see Architecture-Contract DEV-14), so the wizard does
    // not ask for them. Call screening uses the system role, not those grants.
    val permissions = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(
                PermissionItem(
                    permission = Manifest.permission.POST_NOTIFICATIONS,
                    title = "Alerts",
                    description = "Get a notice when Pulse blocks a call or needs your review.",
                    isRequired = true
                )
            )
        }
        add(
            PermissionItem(
                permission = Manifest.permission.READ_CONTACTS,
                title = "Contacts",
                description = "Show your contacts so you can pick people to always allow.",
                isRequired = false
            )
        )
    }

    private val _permissionStates = MutableStateFlow(
        permissions.associate { it.permission to false }
    )
    val permissionStates = _permissionStates.asStateFlow()

    // ROLE_CALL_SCREENING state — checked on every ON_RESUME, never cached between resumes
    private val _callScreeningRoleHeld = MutableStateFlow(false)
    val callScreeningRoleHeld = _callScreeningRoleHeld.asStateFlow()

    // Permissions the wizard has already requested. Lets the UI tell a first
    // denial apart from a blocked prompt (denied with "Don't ask again").
    private val _requestedPermissions = MutableStateFlow<Set<String>>(emptySet())
    val requestedPermissions = _requestedPermissions.asStateFlow()

    fun markPermissionsRequested(asked: Collection<String>) {
        _requestedPermissions.value = _requestedPermissions.value + asked
    }

    // Where the wizard should open: the first unfinished step.
    private val _resumeDestination = MutableStateFlow<String?>(null)
    val resumeDestination = _resumeDestination.asStateFlow()

    init {
        viewModelScope.launch {
            _resumeDestination.value = try {
                val eulaAccepted =
                    settingRepository.getSettingValue(SettingKeys.EULA_ACCEPTED) == "true"
                if (!eulaAccepted) {
                    STEP_EULA
                } else {
                    settingRepository.getSettingValue(SettingKeys.WIZARD_STEP)
                        ?.takeIf { it in RESUMABLE_STEPS }
                        ?: STEP_WELCOME
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to load wizard resume step")
                STEP_EULA
            }
        }
    }

    fun recordWizardStep(step: String) {
        viewModelScope.launch {
            try {
                settingRepository.setSetting(SettingKeys.WIZARD_STEP, step)
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to persist wizard step")
            }
        }
    }

    /**
     * Step 3 protection level. Replaces the old dead `riskThreshold: String`
     * field (never read or persisted anywhere) with a real, persisted setting.
     * Defaults to BALANCED and is written to SettingEntry as soon as the user
     * taps a level, not deferred to the final "GO TO DASHBOARD" tap — so it
     * takes effect even if they background the app mid-wizard.
     */
    private val _heuristicsMode = MutableStateFlow(HeuristicsMode.DEFAULT)
    val heuristicsMode = _heuristicsMode.asStateFlow()

    fun setHeuristicsMode(mode: HeuristicsMode) {
        _heuristicsMode.value = mode
        viewModelScope.launch {
            try {
                settingRepository.setSetting(SettingKeys.HEURISTICS_MODE, mode.key)
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to persist heuristics_mode")
            }
        }
    }

    fun onPermissionResult(permission: String, granted: Boolean) {
        _permissionStates.value = _permissionStates.value.toMutableMap().apply {
            put(permission, granted)
        }
    }

    fun updateAllPermissions(states: Map<String, Boolean>) {
        _permissionStates.value = states
    }

    fun allRequiredGranted(): Boolean {
        return permissions
            .filter { it.isRequired }
            .all { _permissionStates.value[it.permission] == true }
    }

    /**
     * Onboarding-completion state, migrated off SharedPreferences under Step 2.6.
     *
     * Follows the same screen-observes-ViewModel-state pattern ContactsViewModel
     * already uses for isSaved: the Composable calls markOnboardingComplete() and
     * observes this flow via LaunchedEffect to trigger navigation once persistence
     * actually succeeds — it never touches SettingRepository directly, and never
     * needs its own coroutine scope to do so.
     */
    private val _onboardingCompleted = MutableStateFlow(false)
    val onboardingCompleted = _onboardingCompleted.asStateFlow()

    private val _eulaAccepted = MutableStateFlow(false)
    val eulaAccepted = _eulaAccepted.asStateFlow()

    private val _eulaAcceptError = MutableStateFlow<String?>(null)
    val eulaAcceptError = _eulaAcceptError.asStateFlow()

    fun markEulaAccepted(version: String) {
        viewModelScope.launch {
            _eulaAcceptError.value = null
            try {
                settingRepository.setSetting(SettingKeys.EULA_ACCEPTED, "true")
                settingRepository.setSetting(SettingKeys.EULA_VERSION, version)
                settingRepository.setSetting(
                    SettingKeys.EULA_ACCEPTED_AT,
                    System.currentTimeMillis().toString()
                )
                _eulaAccepted.value = true
            } catch (e: Exception) {
                _eulaAccepted.value = false
                _eulaAcceptError.value = "Couldn't save your agreement — please try again."
                Timber.tag(TAG).e(e, "Failed to persist EULA acceptance")
            }
        }
    }

    fun markOnboardingComplete() {
        viewModelScope.launch {
            try {
                settingRepository.setSetting(SettingKeys.ONBOARDING_COMPLETE, "true")
                _onboardingCompleted.value = true
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to persist onboarding_complete")
            }
        }
    }

    /**
     * Check whether ROLE_CALL_SCREENING is currently held.
     * Must be called on every ON_RESUME — never rely on a cached value.
     * Only available on API 29+; returns false on older devices.
     */
    fun checkCallScreeningRole(context: Context) {
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
        _callScreeningRoleHeld.value = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    }
}

// Keep the Pulse flavor's applicationId (com.signalgate.multipoint.pulse)
// distinct from the Kotlin package (com.signalgate.pulse). Do not let this
// file's Kotlin package or imports revert to the pre-rename com.signalgate.multipoint
// form. This file was added to consumer-v1 independently of the 2026-08-14/15
// pulse-package-rename merge, so it was never run through that rename script.
// A prior CI run caught it still declaring the old Kotlin package, which broke
// compilation for every file that depends on this one (see PROJECT_LEDGER.md,
// 2026-08-14/15 entry). If this file is ever regenerated, restored from a
// backup/snapshot, or reintroduced via a future merge, verify that its Kotlin
// package and every import still say com.signalgate.pulse before trusting it,
// even if it lands with no conflict markers — "no conflict" is not the same as
// "correct," as this incident showed.
package com.signalgate.pulse.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.signalgate.pulse.database.repositories.HeuristicsMode
import com.signalgate.pulse.database.repositories.SettingKeys
import com.signalgate.pulse.database.repositories.SettingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * SettingsViewModel — owns shield-color and protection-level persistence for SettingsScreen.
 *
 * UI -> ViewModel -> SettingRepository -> DAO: SettingsScreen never touches
 * SharedPreferences, SettingRepository, or SettingDao directly.
 */
class SettingsViewModel(
    private val settingRepository: SettingRepository
) : ViewModel() {

    companion object {
        // Matches the defaults SettingsScreen previously read from
        // SharedPreferences.getInt(key, default) — neon cyan.
        private const val DEFAULT_RED = 66
        private const val DEFAULT_GREEN = 133
        private const val DEFAULT_BLUE = 244
    }

    private val _shieldRed = MutableStateFlow(DEFAULT_RED)
    val shieldRed = _shieldRed.asStateFlow()

    private val _shieldGreen = MutableStateFlow(DEFAULT_GREEN)
    val shieldGreen = _shieldGreen.asStateFlow()

    private val _shieldBlue = MutableStateFlow(DEFAULT_BLUE)
    val shieldBlue = _shieldBlue.asStateFlow()

    private val _heuristicsMode = MutableStateFlow(HeuristicsMode.DEFAULT)
    val heuristicsMode = _heuristicsMode.asStateFlow()

    private val _saveConfirmed = MutableStateFlow(false)
    val saveConfirmed = _saveConfirmed.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            _shieldRed.value = settingRepository.getSettingValue(SettingKeys.SHIELD_RED)
                ?.toIntOrNull() ?: DEFAULT_RED
            _shieldGreen.value = settingRepository.getSettingValue(SettingKeys.SHIELD_GREEN)
                ?.toIntOrNull() ?: DEFAULT_GREEN
            _shieldBlue.value = settingRepository.getSettingValue(SettingKeys.SHIELD_BLUE)
                ?.toIntOrNull() ?: DEFAULT_BLUE
            _heuristicsMode.value = HeuristicsMode.fromKey(
                settingRepository.getSettingValue(SettingKeys.HEURISTICS_MODE)
            )
        }
    }

    /**
     * Live slider position, held here rather than as Compose-local state so
     * SettingsScreen never needs its own mutableFloatStateOf — the screen only
     * ever reads these three flows and calls onSliderChange/saveShieldColor.
     */
    fun onSliderChange(red: Int, green: Int, blue: Int) {
        _shieldRed.value = red
        _shieldGreen.value = green
        _shieldBlue.value = blue
    }

    fun saveShieldColor() {
        viewModelScope.launch {
            settingRepository.setSetting(SettingKeys.SHIELD_RED, _shieldRed.value.toString())
            settingRepository.setSetting(SettingKeys.SHIELD_GREEN, _shieldGreen.value.toString())
            settingRepository.setSetting(SettingKeys.SHIELD_BLUE, _shieldBlue.value.toString())
            _saveConfirmed.value = true
        }
    }

    /** Saves the gray-zone protection level; CallScreeningEngine reads it on every call. */
    fun setHeuristicsMode(mode: HeuristicsMode) {
        _heuristicsMode.value = mode
        viewModelScope.launch {
            settingRepository.setSetting(SettingKeys.HEURISTICS_MODE, mode.key)
        }
    }

    /** Called by the screen once it's shown the save-confirmation dialog. */
    fun acknowledgeSave() {
        _saveConfirmed.value = false
    }
}

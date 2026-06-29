package com.suzuna.class_attendance_system.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suzuna.class_attendance_system.data.model.ThemeMode
import com.suzuna.class_attendance_system.data.repository.AppRepository
import com.suzuna.class_attendance_system.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    private val settingsRepository = SettingsRepository(application)

    val vibrationEnabled: StateFlow<Boolean> = settingsRepository.vibrationEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val themeMode: StateFlow<ThemeMode> = settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val language: StateFlow<String> = settingsRepository.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "zh")

    val hasVibrator: Boolean by lazy {
        checkVibrator()
    }

    private val _showFirstResetDialog = MutableStateFlow(false)
    val showFirstResetDialog: StateFlow<Boolean> = _showFirstResetDialog.asStateFlow()

    private val _showSecondResetDialog = MutableStateFlow(false)
    val showSecondResetDialog: StateFlow<Boolean> = _showSecondResetDialog.asStateFlow()

    private fun checkVibrator(): Boolean {
        val context = getApplication<Application>()
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        return vibrator.hasVibrator()
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setVibrationEnabled(enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            settingsRepository.setLanguage(code)
        }
    }

    fun showFirstResetDialog() {
        _showFirstResetDialog.value = true
    }

    fun hideFirstResetDialog() {
        _showFirstResetDialog.value = false
    }

    fun confirmFirstReset() {
        _showFirstResetDialog.value = false
        _showSecondResetDialog.value = true
    }

    fun hideSecondResetDialog() {
        _showSecondResetDialog.value = false
    }

    fun confirmReset() {
        viewModelScope.launch {
            appRepository.clearAll()
            settingsRepository.resetToDefaults()
            _showSecondResetDialog.value = false
        }
    }
}

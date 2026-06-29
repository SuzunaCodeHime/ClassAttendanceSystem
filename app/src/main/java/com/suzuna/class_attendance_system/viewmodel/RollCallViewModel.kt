package com.suzuna.class_attendance_system.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suzuna.class_attendance_system.R
import com.suzuna.class_attendance_system.data.model.ClassInfo
import com.suzuna.class_attendance_system.data.repository.AppRepository
import com.suzuna.class_attendance_system.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RollCallViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    private val settingsRepository = SettingsRepository(application)

    private fun resolveCurrentClass(data: com.suzuna.class_attendance_system.data.model.AppData): ClassInfo? {
        val id = data.currentClassId ?: data.classes.firstOrNull()?.id
        return id?.let { data.classes.find { c -> c.id == it } }
    }

    val currentClass: StateFlow<ClassInfo?> = appRepository.appData
        .map { data -> resolveCurrentClass(data) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _pickCount = MutableStateFlow("1")
    val pickCount: StateFlow<String> = _pickCount.asStateFlow()

    private val _isRolling = MutableStateFlow(false)
    val isRolling: StateFlow<Boolean> = _isRolling.asStateFlow()

    private val _rollingDisplay = MutableStateFlow("")
    val rollingDisplay: StateFlow<String> = _rollingDisplay.asStateFlow()

    private val _resultNames = MutableStateFlow<List<String>>(emptyList())
    val resultNames: StateFlow<List<String>> = _resultNames.asStateFlow()

    private val _showResult = MutableStateFlow(false)
    val showResult: StateFlow<Boolean> = _showResult.asStateFlow()

    private val _showWaiting = MutableStateFlow(true)
    val showWaiting: StateFlow<Boolean> = _showWaiting.asStateFlow()

    private val _history = MutableStateFlow<List<String>>(emptyList())
    val history: StateFlow<List<String>> = _history.asStateFlow()

    private val _showStudentSheet = MutableStateFlow(false)
    val showStudentSheet: StateFlow<Boolean> = _showStudentSheet.asStateFlow()

    private val _students = MutableStateFlow<List<String>>(emptyList())
    val students: StateFlow<List<String>> = _students.asStateFlow()

    private val _showClearConfirmDialog = MutableStateFlow(false)
    val showClearConfirmDialog: StateFlow<Boolean> = _showClearConfirmDialog.asStateFlow()

    private val _showClassPickerSheet = MutableStateFlow(false)
    val showClassPickerSheet: StateFlow<Boolean> = _showClassPickerSheet.asStateFlow()

    val allClasses: StateFlow<List<ClassInfo>> = appRepository.appData
        .map { data -> data.classes }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            appRepository.appData.collect { data ->
                val cls = resolveCurrentClass(data)
                _history.value = cls?.history ?: emptyList()
                _students.value = cls?.students ?: emptyList()
            }
        }
    }

    fun personCount(): Int {
        return _students.value.size
    }

    fun showStudentSheet() {
        _showStudentSheet.value = true
    }

    fun hideStudentSheet() {
        _showStudentSheet.value = false
    }

    fun updateRollingDisplay(text: String) {
        _rollingDisplay.value = text
    }

    fun onPickCountChanged(count: String) {
        _pickCount.value = count
    }

    fun startRolling() {
        val names = _students.value
        val pickNum = _pickCount.value.toIntOrNull() ?: 1
        if (names.isEmpty() || pickNum > names.size || pickNum <= 0) return
        _isRolling.value = true
        _showWaiting.value = false
        _showResult.value = false
    }

    fun stopRolling() {
        _isRolling.value = false
        val names = _students.value
        val pickNum = _pickCount.value.toIntOrNull() ?: 1
        val picked = names.shuffled().take(pickNum.coerceIn(1, names.size))
        _resultNames.value = picked
        _showResult.value = true
        addHistory(picked)
        triggerVibration()
    }

    fun toggleRolling() {
        if (_isRolling.value) stopRolling() else startRolling()
    }

    private fun triggerVibration() {
        viewModelScope.launch {
            val enabled = settingsRepository.vibrationEnabled.first()
            if (enabled) {
                vibrate()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate() {
        val context = getApplication<Application>()
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(200)
            }
        }
    }

    private fun addHistory(picks: List<String>) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val label = getApplication<Application>().getString(R.string.roll_call_history_record)
        val entry = String.format(label, time, picks.joinToString(", "))
        viewModelScope.launch {
            currentClass.value?.let { cls ->
                appRepository.addHistory(cls.id, entry)
            }
        }
    }

    fun showClearConfirmDialog() {
        _showClearConfirmDialog.value = true
    }

    fun hideClearConfirmDialog() {
        _showClearConfirmDialog.value = false
    }

    fun clearHistory() {
        viewModelScope.launch {
            currentClass.value?.let { cls ->
                appRepository.clearHistory(cls.id)
                _history.value = emptyList()
                _showClearConfirmDialog.value = false
            }
        }
    }

    fun showClassPickerSheet() {
        _showClassPickerSheet.value = true
    }

    fun hideClassPickerSheet() {
        _showClassPickerSheet.value = false
    }

    fun setCurrentClass(id: String) {
        viewModelScope.launch {
            appRepository.setCurrentClass(id)
            _showClassPickerSheet.value = false
        }
    }
}

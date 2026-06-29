package com.suzuna.class_attendance_system.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suzuna.class_attendance_system.R
import com.suzuna.class_attendance_system.data.model.AppData
import com.suzuna.class_attendance_system.data.model.ClassInfo
import com.suzuna.class_attendance_system.data.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ClassManagementViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)

    val appData: StateFlow<AppData> = appRepository.appData
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppData())

    val classes: StateFlow<List<ClassInfo>> = appData
        .map { it.classes }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showNewClassDialog = MutableStateFlow(false)
    val showNewClassDialog: StateFlow<Boolean> = _showNewClassDialog.asStateFlow()

    private val _editClass = MutableStateFlow<ClassInfo?>(null)
    val editClass: StateFlow<ClassInfo?> = _editClass.asStateFlow()

    private val _deleteClass = MutableStateFlow<ClassInfo?>(null)
    val deleteClass: StateFlow<ClassInfo?> = _deleteClass.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _studentEditClass = MutableStateFlow<ClassInfo?>(null)
    val studentEditClass: StateFlow<ClassInfo?> = _studentEditClass.asStateFlow()

    private val _studentEditText = MutableStateFlow("")
    val studentEditText: StateFlow<String> = _studentEditText.asStateFlow()

    fun showNewClassDialog() {
        _showNewClassDialog.value = true
    }

    fun hideNewClassDialog() {
        _showNewClassDialog.value = false
    }

    fun addClass(name: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) {
                _errorMessage.value = getApplication<Application>().getString(R.string.error_class_name_empty)
                return@launch
            }
            val success = appRepository.addClass(trimmed)
            if (success) {
                _showNewClassDialog.value = false
                onSuccess()
            } else {
                _errorMessage.value = getApplication<Application>().getString(R.string.error_class_name_exists)
            }
        }
    }

    fun showEditDialog(cls: ClassInfo) {
        _editClass.value = cls
    }

    fun hideEditDialog() {
        _editClass.value = null
    }

    fun updateClassName(id: String, newName: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val trimmed = newName.trim()
            if (trimmed.isEmpty()) {
                _errorMessage.value = getApplication<Application>().getString(R.string.error_class_name_empty)
                return@launch
            }
            val success = appRepository.updateClassName(id, trimmed)
            if (success) {
                _editClass.value = null
                onSuccess()
            } else {
                _errorMessage.value = getApplication<Application>().getString(R.string.error_class_name_exists)
            }
        }
    }

    fun showDeleteConfirm(cls: ClassInfo) {
        _deleteClass.value = cls
    }

    fun hideDeleteConfirm() {
        _deleteClass.value = null
    }

    fun confirmDelete() {
        _deleteClass.value?.let { cls ->
            viewModelScope.launch {
                appRepository.deleteClass(cls.id)
                _deleteClass.value = null
            }
        }
    }

    fun showStudentEditSheet(cls: ClassInfo) {
        _studentEditText.value = cls.students.joinToString("\n")
        _studentEditClass.value = cls
    }

    fun hideStudentEditSheet() {
        _studentEditClass.value = null
        _studentEditText.value = ""
    }

    fun updateStudentEditText(text: String) {
        _studentEditText.value = text
    }

    fun saveStudentList() {
        val cls = _studentEditClass.value ?: return
        val students = _studentEditText.value
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        viewModelScope.launch {
            appRepository.updateStudents(cls.id, students)
            _studentEditClass.value = null
            _studentEditText.value = ""
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}

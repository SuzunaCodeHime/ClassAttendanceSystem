package com.suzuna.class_attendance_system.data.model

data class ClassInfo(
    val id: String,
    val name: String,
    val students: List<String> = emptyList(),
    val history: List<String> = emptyList()
)

data class AppData(
    val classes: List<ClassInfo> = emptyList(),
    val currentClassId: String? = null
)

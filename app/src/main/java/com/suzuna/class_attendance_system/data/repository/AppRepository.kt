package com.suzuna.class_attendance_system.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.suzuna.class_attendance_system.data.model.AppData
import com.suzuna.class_attendance_system.data.model.ClassInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_data")

class AppRepository(private val context: Context) {

    companion object {
        private val APP_DATA_KEY = stringPreferencesKey("app_data")
    }

    val appData: Flow<AppData> = context.appDataStore.data.map { prefs ->
        val json = prefs[APP_DATA_KEY] ?: "{}"
        parseAppData(json)
    }

    private suspend fun updateData(transform: (AppData) -> AppData) {
        context.appDataStore.edit { prefs ->
            val current = prefs[APP_DATA_KEY]?.let { parseAppData(it) } ?: AppData()
            prefs[APP_DATA_KEY] = serializeAppData(transform(current))
        }
    }

    suspend fun addClass(name: String): Boolean {
        var success = false
        updateData { data ->
            val exists = data.classes.any { it.name == name }
            if (!exists) {
                success = true
                val newClass = ClassInfo(
                    id = UUID.randomUUID().toString(),
                    name = name
                )
                val isFirst = data.classes.isEmpty()
                data.copy(
                    classes = data.classes + newClass,
                    currentClassId = if (isFirst) newClass.id else data.currentClassId
                )
            } else {
                data
            }
        }
        return success
    }

    suspend fun deleteClass(id: String) {
        updateData { data ->
            val remaining = data.classes.filter { it.id != id }
            val newCurrentId = if (data.currentClassId == id) {
                remaining.firstOrNull()?.id
            } else {
                data.currentClassId
            }
            data.copy(
                classes = remaining,
                currentClassId = newCurrentId
            )
        }
    }

    suspend fun updateClassName(id: String, newName: String): Boolean {
        var success = false
        updateData { data ->
            val exists = data.classes.any { it.id != id && it.name == newName }
            if (!exists) {
                success = true
                data.copy(classes = data.classes.map {
                    if (it.id == id) it.copy(name = newName) else it
                })
            } else {
                data
            }
        }
        return success
    }

    suspend fun setCurrentClass(id: String?) {
        updateData { data ->
            data.copy(currentClassId = id)
        }
    }

    suspend fun updateStudents(classId: String, students: List<String>) {
        updateData { data ->
            data.copy(classes = data.classes.map {
                if (it.id == classId) it.copy(students = students) else it
            })
        }
    }

    suspend fun addHistory(classId: String, entry: String) {
        updateData { data ->
            data.copy(classes = data.classes.map {
                if (it.id == classId) it.copy(history = listOf(entry) + it.history) else it
            })
        }
    }

    suspend fun clearHistory(classId: String) {
        updateData { data ->
            data.copy(classes = data.classes.map {
                if (it.id == classId) it.copy(history = emptyList()) else it
            })
        }
    }

    suspend fun clearAll() {
        updateData { AppData() }
    }

    private fun serializeAppData(data: AppData): String {
        val json = JSONObject()
        json.put("currentClassId", data.currentClassId ?: "")

        val classesArray = JSONArray()
        data.classes.forEach { cls ->
            val classJson = JSONObject()
            classJson.put("id", cls.id)
            classJson.put("name", cls.name)
            classJson.put("students", JSONArray(cls.students))
            classJson.put("history", JSONArray(cls.history))
            classesArray.put(classJson)
        }
        json.put("classes", classesArray)
        return json.toString()
    }

    private fun parseAppData(json: String): AppData {
        val root = JSONObject(json)
        val rawId = root.optString("currentClassId", "")
        val currentClassId = rawId.ifEmpty { null }

        val classesArray = root.optJSONArray("classes") ?: JSONArray()
        val classes = mutableListOf<ClassInfo>()
        for (i in 0 until classesArray.length()) {
            val cls = classesArray.getJSONObject(i)
            val students = mutableListOf<String>()
            val studentsArray = cls.optJSONArray("students")
            if (studentsArray != null) {
                for (j in 0 until studentsArray.length()) {
                    students.add(studentsArray.getString(j))
                }
            }
            val history = mutableListOf<String>()
            val historyArray = cls.optJSONArray("history")
            if (historyArray != null) {
                for (j in 0 until historyArray.length()) {
                    history.add(historyArray.getString(j))
                }
            }
            classes.add(
                ClassInfo(
                    id = cls.getString("id"),
                    name = cls.getString("name"),
                    students = students,
                    history = history
                )
            )
        }
        return AppData(classes = classes, currentClassId = currentClassId)
    }
}

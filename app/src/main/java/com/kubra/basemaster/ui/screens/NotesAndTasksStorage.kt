package com.kubra.basemaster.ui.screens

import android.content.Context
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject

data class StudentNote(
    val id: Long,
    val title: String,
    val content: String,
    val courseTag: String = "Başlıksız",
    val isPinned: Boolean = false,
    val dateStamp: String = ""
)

data class SecretNote(
    val id: Long,
    val title: String,
    val content: String,
    val courseTag: String = "Gizli",
    val isPinned: Boolean = false,
    val dateStamp: String = ""
)

data class StudentTask(
    val id: Long,
    val title: String,
    val day: Int,
    val month: Int,
    val reminderEnabled: Boolean = true,
    val isCompleted: Boolean = false
)

object NotesAndTasksStorage {
    private const val PREFS_NAME = "basemaster_notes_tasks_storage"
    private const val KEY_NOTES = "saved_notes_json"
    private const val KEY_SECRET_NOTES = "saved_secret_notes_json"
    private const val KEY_TASKS = "saved_tasks_json"
    private const val KEY_SECRET_PIN_HASH = "secret_notes_pin_hash"
    private const val KEY_SECRET_PATTERN = "secret_notes_pattern_seq"

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun hasSecretPin(context: Context): Boolean {
        return !context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SECRET_PIN_HASH, null)
            .isNullOrBlank()
    }

    fun saveSecretPin(context: Context, pin: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SECRET_PIN_HASH, sha256(pin.trim()))
            .apply()
    }

    fun verifySecretPin(context: Context, pin: String): Boolean {
        val savedHash = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SECRET_PIN_HASH, null) ?: return false
        return savedHash == sha256(pin.trim())
    }

    fun clearSecretPin(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SECRET_PIN_HASH)
            .apply()
    }

    fun hasSecretPattern(context: Context): Boolean {
        return !context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SECRET_PATTERN, null)
            .isNullOrBlank()
    }

    fun saveSecretPattern(context: Context, pattern: List<Int>) {
        val serialized = pattern.joinToString("-")
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SECRET_PATTERN, serialized)
            .apply()
    }

    fun verifySecretPattern(context: Context, pattern: List<Int>): Boolean {
        val saved = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SECRET_PATTERN, null) ?: return false
        return saved == pattern.joinToString("-")
    }

    fun clearSecretPattern(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SECRET_PATTERN)
            .apply()
    }

    fun saveNotes(context: Context, notes: List<StudentNote>) {
        val arr = JSONArray()
        notes.forEach { note ->
            val obj = JSONObject().apply {
                put("id", note.id)
                put("title", note.title)
                put("content", note.content)
                put("courseTag", note.courseTag)
                put("isPinned", note.isPinned)
                put("dateStamp", note.dateStamp)
            }
            arr.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NOTES, arr.toString())
            .apply()
    }

    fun loadNotes(context: Context): List<StudentNote> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_NOTES, null) ?: return emptyList()

        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                StudentNote(
                    id = obj.optLong("id", 0L),
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    courseTag = obj.optString("courseTag", "Başlıksız"),
                    isPinned = obj.optBoolean("isPinned", false),
                    dateStamp = obj.optString("dateStamp", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSecretNotes(context: Context, notes: List<SecretNote>) {
        val arr = JSONArray()
        notes.forEach { note ->
            val obj = JSONObject().apply {
                put("id", note.id)
                put("title", note.title)
                put("content", note.content)
                put("courseTag", note.courseTag)
                put("isPinned", note.isPinned)
                put("dateStamp", note.dateStamp)
            }
            arr.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SECRET_NOTES, arr.toString())
            .apply()
    }

    fun loadSecretNotes(context: Context): List<SecretNote> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SECRET_NOTES, null) ?: return emptyList()

        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                SecretNote(
                    id = obj.optLong("id", 0L),
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    courseTag = obj.optString("courseTag", "Gizli"),
                    isPinned = obj.optBoolean("isPinned", false),
                    dateStamp = obj.optString("dateStamp", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveTasks(context: Context, tasks: List<StudentTask>) {
        val arr = JSONArray()
        tasks.forEach { task ->
            val obj = JSONObject().apply {
                put("id", task.id)
                put("title", task.title)
                put("day", task.day)
                put("month", task.month)
                put("reminderEnabled", task.reminderEnabled)
                put("isCompleted", task.isCompleted)
            }
            arr.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TASKS, arr.toString())
            .apply()
    }

    fun loadTasks(context: Context): List<StudentTask> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TASKS, null) ?: return emptyList()

        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                StudentTask(
                    id = obj.optLong("id", 0L),
                    title = obj.optString("title", ""),
                    day = obj.optInt("day", 1),
                    month = obj.optInt("month", 1),
                    reminderEnabled = obj.optBoolean("reminderEnabled", true),
                    isCompleted = obj.optBoolean("isCompleted", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
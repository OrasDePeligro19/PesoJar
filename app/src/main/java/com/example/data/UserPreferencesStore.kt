package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pesojar_prefs")

data class UserPreferences(
    val activeJarId: Long = -1L,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val reminderMode: String = "DAILY_AMOUNT",
    val weeklyRecapEnabled: Boolean = false,
    val themeMode: String = "LIGHT"
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val ACTIVE_JAR_ID = longPreferencesKey("active_jar_id")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val REMINDER_MODE = stringPreferencesKey("reminder_mode")
        val WEEKLY_RECAP_ENABLED = booleanPreferencesKey("weekly_recap_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            activeJarId = prefs[Keys.ACTIVE_JAR_ID] ?: -1L,
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            reminderMode = prefs[Keys.REMINDER_MODE] ?: "DAILY_AMOUNT",
            weeklyRecapEnabled = prefs[Keys.WEEKLY_RECAP_ENABLED] ?: false,
            themeMode = prefs[Keys.THEME_MODE] ?: "LIGHT"
        )
    }

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun setActiveJarId(jarId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_JAR_ID] = jarId }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDER_ENABLED] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setReminderMode(mode: String) {
        context.dataStore.edit { it[Keys.REMINDER_MODE] = mode }
    }

    suspend fun setWeeklyRecapEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WEEKLY_RECAP_ENABLED] = enabled }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }
}

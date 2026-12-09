package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.util.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.alarmDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "exam_alarm_preferences"
)

data class AlarmSettings(
    val language: AppLanguage = AppLanguage.BN,
    val defaultNightHour: Int = 21, // 9:00 PM night before
    val defaultNightMinute: Int = 0,
    val defaultMorningHour: Int = 6, // 6:30 AM exam morning
    val defaultMorningMinute: Int = 30,
    val alarmSoundEnabled: Boolean = true,
    val alarmVibrationEnabled: Boolean = true,
    val snoozeMinutes: Int = 10,
    val alarmSoundUri: String = "",
    val alarmSoundTitle: String = ""
)

class AlarmPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val NIGHT_HOUR = intPreferencesKey("default_night_hour")
        val NIGHT_MINUTE = intPreferencesKey("default_night_minute")
        val MORNING_HOUR = intPreferencesKey("default_morning_hour")
        val MORNING_MINUTE = intPreferencesKey("default_morning_minute")
        val SOUND_ENABLED = booleanPreferencesKey("alarm_sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("alarm_vibration_enabled")
        val SNOOZE_MINUTES = intPreferencesKey("snooze_minutes")
        val ALARM_SOUND_URI = stringPreferencesKey("alarm_sound_uri")
        val ALARM_SOUND_TITLE = stringPreferencesKey("alarm_sound_title")
    }

    val settingsFlow: Flow<AlarmSettings> = context.alarmDataStore.data.map { prefs ->
        AlarmSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            defaultNightHour = prefs[Keys.NIGHT_HOUR] ?: 21,
            defaultNightMinute = prefs[Keys.NIGHT_MINUTE] ?: 0,
            defaultMorningHour = prefs[Keys.MORNING_HOUR] ?: 6,
            defaultMorningMinute = prefs[Keys.MORNING_MINUTE] ?: 30,
            alarmSoundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            alarmVibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            snoozeMinutes = prefs[Keys.SNOOZE_MINUTES] ?: 10,
            alarmSoundUri = prefs[Keys.ALARM_SOUND_URI] ?: "",
            alarmSoundTitle = prefs[Keys.ALARM_SOUND_TITLE] ?: ""
        )
    }

    suspend fun getSettingsOnce(): AlarmSettings = settingsFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun updateDefaultNightTime(hour: Int, minute: Int) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.NIGHT_HOUR] = hour
            prefs[Keys.NIGHT_MINUTE] = minute
        }
    }

    suspend fun updateDefaultMorningTime(hour: Int, minute: Int) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.MORNING_HOUR] = hour
            prefs[Keys.MORNING_MINUTE] = minute
        }
    }

    suspend fun setAlarmSoundEnabled(enabled: Boolean) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setAlarmVibrationEnabled(enabled: Boolean) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_ENABLED] = enabled
        }
    }

    suspend fun setSnoozeMinutes(minutes: Int) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.SNOOZE_MINUTES] = minutes
        }
    }

    suspend fun updateAlarmSound(uri: String, title: String) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.ALARM_SOUND_URI] = uri
            prefs[Keys.ALARM_SOUND_TITLE] = title
        }
    }

    suspend fun resetAlarmSoundToDefault() {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.ALARM_SOUND_URI] = ""
            prefs[Keys.ALARM_SOUND_TITLE] = ""
        }
    }
}

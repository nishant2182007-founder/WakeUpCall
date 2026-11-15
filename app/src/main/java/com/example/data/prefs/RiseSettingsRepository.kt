package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.QrCodeManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.riseSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rise500_settings"
)

class RiseSettingsRepository(
    private val context: Context
) {
    private object Keys {
        val ALARM_ENABLED = booleanPreferencesKey("alarm_enabled")
        val ALARM_HOUR = intPreferencesKey("alarm_hour")
        val ALARM_MINUTE = intPreferencesKey("alarm_minute")
        val COUNTDOWN_DURATION_SECONDS = intPreferencesKey("countdown_duration_seconds")
        val STRICT_MODE_ENABLED = booleanPreferencesKey("strict_mode_enabled")
        val SNOOZE_DISABLED = booleanPreferencesKey("snooze_disabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val ALARM_VOLUME = floatPreferencesKey("alarm_volume")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val QR_SECRET_TOKEN = stringPreferencesKey("qr_secret_token")
    }

    val settingsFlow: Flow<RiseSettings> = context.riseSettingsDataStore.data.map { prefs ->
        RiseSettings(
            alarmEnabled = prefs[Keys.ALARM_ENABLED] ?: true,
            alarmHour = prefs[Keys.ALARM_HOUR] ?: 8,
            alarmMinute = prefs[Keys.ALARM_MINUTE] ?: 0,
            countdownDurationSeconds = prefs[Keys.COUNTDOWN_DURATION_SECONDS]
                ?: RiseSettings.DEFAULT_COUNTDOWN_SECONDS,
            strictModeEnabled = prefs[Keys.STRICT_MODE_ENABLED] ?: true,
            snoozeDisabled = prefs[Keys.SNOOZE_DISABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            alarmVolume = (prefs[Keys.ALARM_VOLUME] ?: 0.85f).coerceIn(0.1f, 1.0f),
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            qrSecretToken = prefs[Keys.QR_SECRET_TOKEN] ?: ""
        )
    }

    suspend fun getSnapshot(): RiseSettings {
        ensureQrTokenInitialized()
        return settingsFlow.first()
    }

    suspend fun ensureQrTokenInitialized(): String {
        val current = context.riseSettingsDataStore.data.first()[Keys.QR_SECRET_TOKEN]
        if (!current.isNullOrBlank()) return current
        val newToken = QrCodeManager.generateUniqueToken()
        context.riseSettingsDataStore.edit { prefs ->
            val existing = prefs[Keys.QR_SECRET_TOKEN]
            if (existing.isNullOrBlank()) {
                prefs[Keys.QR_SECRET_TOKEN] = newToken
            }
        }
        return context.riseSettingsDataStore.data.first()[Keys.QR_SECRET_TOKEN] ?: newToken
    }

    suspend fun regenerateQrToken(): String {
        val newToken = QrCodeManager.generateUniqueToken()
        context.riseSettingsDataStore.edit { prefs ->
            prefs[Keys.QR_SECRET_TOKEN] = newToken
        }
        return newToken
    }

    suspend fun setAlarmEnabled(enabled: Boolean) {
        context.riseSettingsDataStore.edit { prefs ->
            prefs[Keys.ALARM_ENABLED] = enabled
        }
    }

    suspend fun setAlarmTime(hour: Int, minute: Int) {
        context.riseSettingsDataStore.edit { prefs ->
            prefs[Keys.ALARM_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.ALARM_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setCountdownDurationSeconds(seconds: Int) {
        context.riseSettingsDataStore.edit { prefs ->
            prefs[Keys.COUNTDOWN_DURATION_SECONDS] = seconds.coerceIn(
                RiseSettings.MIN_COUNTDOWN_SECONDS,
                RiseSettings.MAX_COUNTDOWN_SECONDS
            )
        }
    }

    suspend fun setStrictModeEnabled(enabled: Boolean) {
        context.riseSettingsDataStore.edit { prefs ->
            prefs[Keys.STRICT_MODE_ENABLED] = enabled
        }
    }

    suspend fun setSnoozeDisabled(disabled: Boolean) {
        context.riseSettingsDataStore.edit { prefs ->
            prefs[Keys.SNOOZE_DISABLED] = disabled
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.riseSettingsDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setAlarmVolume(volume: Float) {
        context.riseSettingsDataStore.edit { prefs ->
            prefs[Keys.ALARM_VOLUME] = volume.coerceIn(0.1f, 1.0f)
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.riseSettingsDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_ENABLED] = enabled
        }
    }
}

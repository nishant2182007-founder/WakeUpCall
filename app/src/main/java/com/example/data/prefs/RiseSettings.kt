package com.example.data.prefs

data class RiseSettings(
    val alarmEnabled: Boolean = true,
    val alarmHour: Int = 8,
    val alarmMinute: Int = 0,
    val countdownDurationSeconds: Int = DEFAULT_COUNTDOWN_SECONDS,
    val strictModeEnabled: Boolean = true,
    val snoozeDisabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val alarmVolume: Float = 0.85f,
    val vibrationEnabled: Boolean = true,
    val qrSecretToken: String = ""
) {
    companion object {
        const val DEFAULT_COUNTDOWN_SECONDS = 500
        const val MIN_COUNTDOWN_SECONDS = 30
        const val MAX_COUNTDOWN_SECONDS = 1200
    }
}

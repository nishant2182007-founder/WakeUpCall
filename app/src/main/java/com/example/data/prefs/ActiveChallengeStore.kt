package com.example.data.prefs

import android.content.Context
import android.content.SharedPreferences

data class ActiveChallengeRecord(
    val isActive: Boolean = false,
    val isVerified: Boolean = false,
    val scheduledAlarmTimeMillis: Long = 0L,
    val triggeredAtMillis: Long = 0L,
    val targetEndWallMillis: Long = 0L,
    val durationSeconds: Int = RiseSettings.DEFAULT_COUNTDOWN_SECONDS,
    val strictModeEnabled: Boolean = true,
    val snoozeDisabled: Boolean = true,
    val expectedQrToken: String = "",
    val verifiedAtMillis: Long = 0L
)

/**
 * Synchronous crash/reboot-safe store for an active challenge so BroadcastReceivers,
 * ForegroundService, and ChallengeActivity can recover state reliably across restarts.
 */
class ActiveChallengeStore(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        "rise500_active_challenge",
        Context.MODE_PRIVATE
    )

    fun saveActive(record: ActiveChallengeRecord) {
        prefs.edit()
            .putBoolean(KEY_ACTIVE, record.isActive)
            .putBoolean(KEY_VERIFIED, record.isVerified)
            .putLong(KEY_SCHEDULED_ALARM, record.scheduledAlarmTimeMillis)
            .putLong(KEY_TRIGGERED_AT, record.triggeredAtMillis)
            .putLong(KEY_TARGET_END_WALL, record.targetEndWallMillis)
            .putInt(KEY_DURATION_SECONDS, record.durationSeconds)
            .putBoolean(KEY_STRICT_MODE, record.strictModeEnabled)
            .putBoolean(KEY_SNOOZE_DISABLED, record.snoozeDisabled)
            .putString(KEY_QR_TOKEN, record.expectedQrToken)
            .putLong(KEY_VERIFIED_AT, record.verifiedAtMillis)
            .commit()
    }

    fun markVerified(verifiedAtMillis: Long) {
        prefs.edit()
            .putBoolean(KEY_VERIFIED, true)
            .putLong(KEY_VERIFIED_AT, verifiedAtMillis)
            .commit()
    }

    fun load(): ActiveChallengeRecord {
        val active = prefs.getBoolean(KEY_ACTIVE, false)
        if (!active) return ActiveChallengeRecord(isActive = false)
        return ActiveChallengeRecord(
            isActive = true,
            isVerified = prefs.getBoolean(KEY_VERIFIED, false),
            scheduledAlarmTimeMillis = prefs.getLong(KEY_SCHEDULED_ALARM, 0L),
            triggeredAtMillis = prefs.getLong(KEY_TRIGGERED_AT, 0L),
            targetEndWallMillis = prefs.getLong(KEY_TARGET_END_WALL, 0L),
            durationSeconds = prefs.getInt(KEY_DURATION_SECONDS, RiseSettings.DEFAULT_COUNTDOWN_SECONDS),
            strictModeEnabled = prefs.getBoolean(KEY_STRICT_MODE, true),
            snoozeDisabled = prefs.getBoolean(KEY_SNOOZE_DISABLED, true),
            expectedQrToken = prefs.getString(KEY_QR_TOKEN, "") ?: "",
            verifiedAtMillis = prefs.getLong(KEY_VERIFIED_AT, 0L)
        )
    }

    fun clear() {
        prefs.edit().clear().commit()
    }

    companion object {
        private const val KEY_ACTIVE = "active"
        private const val KEY_VERIFIED = "verified"
        private const val KEY_SCHEDULED_ALARM = "scheduled_alarm"
        private const val KEY_TRIGGERED_AT = "triggered_at"
        private const val KEY_TARGET_END_WALL = "target_end_wall"
        private const val KEY_DURATION_SECONDS = "duration_seconds"
        private const val KEY_STRICT_MODE = "strict_mode"
        private const val KEY_SNOOZE_DISABLED = "snooze_disabled"
        private const val KEY_QR_TOKEN = "qr_token"
        private const val KEY_VERIFIED_AT = "verified_at"
    }
}

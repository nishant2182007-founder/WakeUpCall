package com.example.domain

import java.util.Calendar
import java.util.TimeZone

object CountdownCalculator {

    /**
     * Computes remaining whole seconds anchored to a monotonic elapsedRealtime deadline.
     * Ensures accurate ticks across screen-off and backgrounding without drift.
     */
    fun computeRemainingSeconds(
        endElapsedRealtimeMillis: Long,
        currentElapsedRealtimeMillis: Long
    ): Int {
        val diffMillis = endElapsedRealtimeMillis - currentElapsedRealtimeMillis
        if (diffMillis <= 0L) return 0
        return ((diffMillis + 999L) / 1000L).toInt()
    }

    /**
     * Computes remaining seconds after a device reboot using persisted wall-clock deadline.
     */
    fun computeRemainingAfterReboot(
        targetEndWallMillis: Long,
        currentWallMillis: Long
    ): Int {
        val diffMillis = targetEndWallMillis - currentWallMillis
        if (diffMillis <= 0L) return 0
        return ((diffMillis + 999L) / 1000L).toInt()
    }

    /**
     * Computes the next exact trigger timestamp in wall-clock millis for a daily alarm.
     * If the target hour:minute has already passed (or equals now) on the current day,
     * rolls over to the same hour:minute tomorrow.
     */
    fun computeNextAlarmTriggerMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun formatDurationSeconds(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    fun formatAlarmTime(hour: Int, minute: Int): String {
        val amPm = if (hour < 12) "AM" else "PM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format("%d:%02d %s", displayHour, minute, amPm)
    }
}

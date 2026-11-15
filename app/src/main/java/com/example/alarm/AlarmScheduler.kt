package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.domain.CountdownCalculator
import com.example.receiver.AlarmReceiver

data class ScheduledAlarmResult(
    val scheduled: Boolean,
    val triggerAtMillis: Long?,
    val usedExactAlarmClock: Boolean
)

class AlarmScheduler(
    private val context: Context
) {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleDailyAlarm(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): ScheduledAlarmResult {
        val triggerAtMillis = CountdownCalculator.computeNextAlarmTriggerMillis(
            hour = hour,
            minute = minute,
            nowMillis = nowMillis
        )
        return scheduleAt(triggerAtMillis)
    }

    fun scheduleSnooze(
        snoozeMinutes: Int = 5,
        nowMillis: Long = System.currentTimeMillis()
    ): ScheduledAlarmResult {
        val triggerAtMillis = nowMillis + snoozeMinutes * 60_000L
        return scheduleAt(triggerAtMillis)
    }

    fun scheduleAt(triggerAtMillis: Long): ScheduledAlarmResult {
        val operation = buildAlarmPendingIntent(triggerAtMillis)
        val showIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_SHOW_ALARM,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        return if (canExact) {
            val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
            alarmManager.setAlarmClock(info, operation)
            ScheduledAlarmResult(
                scheduled = true,
                triggerAtMillis = triggerAtMillis,
                usedExactAlarmClock = true
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                operation
            )
            ScheduledAlarmResult(
                scheduled = true,
                triggerAtMillis = triggerAtMillis,
                usedExactAlarmClock = false
            )
        }
    }

    fun cancelDailyAlarm() {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildAlarmPendingIntent(scheduledMillis: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(AlarmReceiver.EXTRA_SCHEDULED_MILLIS, scheduledMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val REQUEST_CODE_ALARM = 5001
        const val REQUEST_CODE_SHOW_ALARM = 5002
    }
}

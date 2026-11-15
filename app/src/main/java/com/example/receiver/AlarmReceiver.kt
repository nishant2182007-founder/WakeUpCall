package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.RiseApplication
import com.example.alarm.AlarmScheduler
import com.example.data.prefs.RiseSettingsRepository
import com.example.service.ChallengeForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != null && intent.action != ACTION_TRIGGER_ALARM) return

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "rise500:AlarmTriggerWakeLock"
        )?.apply {
            setReferenceCounted(false)
            acquire(15_000L)
        }

        val scheduledMillis = intent?.getLongExtra(
            EXTRA_SCHEDULED_MILLIS,
            System.currentTimeMillis()
        ) ?: System.currentTimeMillis()

        ChallengeForegroundService.startChallenge(
            context = context,
            scheduledAlarmMillis = scheduledMillis
        )

        val pendingResult = goAsync()
        val app = context.applicationContext as? RiseApplication
        val settingsRepo = app?.settingsRepository ?: RiseSettingsRepository(context.applicationContext)
        val scheduler = app?.alarmScheduler ?: AlarmScheduler(context.applicationContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = settingsRepo.getSnapshot()
                if (settings.alarmEnabled) {
                    // Advance past scheduled time so tomorrow's alarm is scheduled cleanly.
                    val referenceNow = maxOf(System.currentTimeMillis(), scheduledMillis + 60_000L)
                    scheduler.scheduleDailyAlarm(
                        hour = settings.alarmHour,
                        minute = settings.alarmMinute,
                        nowMillis = referenceNow
                    )
                }
            } finally {
                if (wakeLock?.isHeld == true) {
                    wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.example.action.TRIGGER_DAILY_ALARM"
        const val EXTRA_SCHEDULED_MILLIS = "extra_scheduled_millis"
    }
}

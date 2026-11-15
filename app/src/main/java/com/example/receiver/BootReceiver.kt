package com.example.receiver

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.RiseApplication
import com.example.alarm.AlarmScheduler
import com.example.data.HistoryRepository
import com.example.data.db.RiseDatabase
import com.example.data.prefs.ActiveChallengeStore
import com.example.data.prefs.RiseSettingsRepository
import com.example.domain.CountdownCalculator
import com.example.service.ChallengeForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val app = appContext as? RiseApplication
        val settingsRepo = app?.settingsRepository ?: RiseSettingsRepository(appContext)
        val historyRepo = app?.historyRepository ?: HistoryRepository(
            RiseDatabase.getInstance(appContext).challengeHistoryDao()
        )
        val activeStore = app?.activeChallengeStore ?: ActiveChallengeStore(appContext)
        val scheduler = app?.alarmScheduler ?: AlarmScheduler(appContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = settingsRepo.getSnapshot()
                if (settings.alarmEnabled) {
                    scheduler.scheduleDailyAlarm(
                        hour = settings.alarmHour,
                        minute = settings.alarmMinute
                    )
                }

                val activeRecord = activeStore.load()
                if (activeRecord.isActive) {
                    val now = System.currentTimeMillis()
                    if (activeRecord.isVerified) {
                        ChallengeForegroundService.resumeChallenge(appContext)
                    } else {
                        val remaining = CountdownCalculator.computeRemainingAfterReboot(
                            targetEndWallMillis = activeRecord.targetEndWallMillis,
                            currentWallMillis = now
                        )
                        if (remaining > 0) {
                            ChallengeForegroundService.resumeChallenge(appContext)
                        } else {
                            historyRepo.recordMissed(
                                scheduledAlarmTimeMillis = activeRecord.scheduledAlarmTimeMillis,
                                triggeredAtMillis = activeRecord.triggeredAtMillis,
                                durationSeconds = activeRecord.durationSeconds,
                                strictModeUsed = activeRecord.strictModeEnabled
                            )
                            activeStore.clear()
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
    }
}

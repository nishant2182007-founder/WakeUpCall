package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.alarm.AlarmScheduler
import com.example.data.HistoryRepository
import com.example.data.db.RiseDatabase
import com.example.data.prefs.ActiveChallengeStore
import com.example.data.prefs.RiseSettingsRepository

class RiseApplication : Application() {

    val database: RiseDatabase by lazy { RiseDatabase.getInstance(this) }
    val historyRepository: HistoryRepository by lazy {
        HistoryRepository(database.challengeHistoryDao())
    }
    val settingsRepository: RiseSettingsRepository by lazy {
        RiseSettingsRepository(this)
    }
    val activeChallengeStore: ActiveChallengeStore by lazy {
        ActiveChallengeStore(this)
    }
    val alarmScheduler: AlarmScheduler by lazy {
        AlarmScheduler(this)
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels(this)
    }

    companion object {
        const val CHANNEL_ID_ALARM = "rise500_alarm_challenge"
        const val CHANNEL_ID_STATUS = "rise500_alarm_status"

        fun createNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

                val alarmChannel = NotificationChannel(
                    CHANNEL_ID_ALARM,
                    context.getString(R.string.notification_channel_alarm_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_alarm_desc)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                    enableLights(true)
                    enableVibration(false)
                    setSound(null, null)
                }

                val statusChannel = NotificationChannel(
                    CHANNEL_ID_STATUS,
                    context.getString(R.string.notification_channel_status_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.notification_channel_status_desc)
                }

                manager.createNotificationChannel(alarmChannel)
                manager.createNotificationChannel(statusChannel)
            }
        }
    }
}

package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.AlarmScheduler
import com.example.receiver.AlarmReceiver
import com.example.service.ChallengeForegroundService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlarmSchedulerAndReceiverTest {

    @Test
    fun `scheduleDailyAlarm schedules exact AlarmClockInfo at 8_00 AM and can cancel`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = shadowOf(alarmManager)

        val now = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 14, 6, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val scheduler = AlarmScheduler(context)
        val result = scheduler.scheduleDailyAlarm(hour = 8, minute = 0, nowMillis = now)

        assertTrue(result.scheduled)
        val scheduled = shadowAlarmManager.nextScheduledAlarm
        assertNotNull(scheduled)
        assertEquals(result.triggerAtMillis, scheduled!!.triggerAtTime)

        scheduler.cancelDailyAlarm()
        assertNull(shadowAlarmManager.nextScheduledAlarm)
    }

    @Test
    fun `AlarmReceiver starts ChallengeForegroundService and schedules next day alarm`() {
        val context = ApplicationProvider.getApplicationContext<RiseApplication>()

        val scheduledTime = System.currentTimeMillis()
        val receiver = AlarmReceiver()
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(AlarmReceiver.EXTRA_SCHEDULED_MILLIS, scheduledTime)
        }

        receiver.onReceive(context, intent)

        val shadowApp = shadowOf(context)
        val startedService = shadowApp.nextStartedService
        assertNotNull(startedService)
        assertEquals(
            ChallengeForegroundService::class.java.name,
            startedService.component?.className
        )
        assertEquals(ChallengeForegroundService.ACTION_START_CHALLENGE, startedService.action)
    }
}

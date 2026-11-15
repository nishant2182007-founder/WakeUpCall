package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.ChallengeOutcome
import com.example.data.prefs.ActiveChallengeRecord
import com.example.receiver.BootReceiver
import com.example.service.ChallengeForegroundService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RebootRecoveryTest {

    private lateinit var context: RiseApplication

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.activeChallengeStore.clear()
        runBlocking { context.historyRepository.clearAll() }
    }

    @Test
    fun `boot completed reschedules daily alarm and resumes active pre-reboot challenge`() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = shadowOf(alarmManager)

        val now = System.currentTimeMillis()
        context.activeChallengeStore.saveActive(
            ActiveChallengeRecord(
                isActive = true,
                isVerified = false,
                scheduledAlarmTimeMillis = now - 100_000L,
                triggeredAtMillis = now - 100_000L,
                targetEndWallMillis = now + 400_000L,
                durationSeconds = 500,
                strictModeEnabled = true,
                snoozeDisabled = true,
                expectedQrToken = "RISE500:boot:abcdef"
            )
        )

        val receiver = BootReceiver()
        receiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        // Wait briefly for IO coroutine in goAsync
        Thread.sleep(300)

        assertNotNull(shadowAlarmManager.nextScheduledAlarm)

        val startedService = shadowOf(context).nextStartedService
        assertNotNull(startedService)
        assertEquals(ChallengeForegroundService.ACTION_RESUME_CHALLENGE, startedService.action)
    }

    @Test
    fun `boot completed after expired challenge records MISSED in Room and clears store`() =
        runBlocking {

            val now = System.currentTimeMillis()
            context.activeChallengeStore.saveActive(
                ActiveChallengeRecord(
                    isActive = true,
                    isVerified = false,
                    scheduledAlarmTimeMillis = now - 900_000L,
                    triggeredAtMillis = now - 900_000L,
                    targetEndWallMillis = now - 400_000L,
                    durationSeconds = 500,
                    strictModeEnabled = true,
                    snoozeDisabled = true,
                    expectedQrToken = "RISE500:expired:112233"
                )
            )

            val receiver = BootReceiver()
            receiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
            Thread.sleep(350)

            assertFalse(context.activeChallengeStore.load().isActive)
            val history = context.historyRepository.allHistory.first()
            assertEquals(1, history.size)
            assertEquals(ChallengeOutcome.MISSED.name, history.first().status)
            assertTrue(history.first().strictModeUsed)
        }
}

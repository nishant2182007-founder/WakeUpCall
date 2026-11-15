package com.example

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.ChallengeOutcome
import com.example.data.prefs.ActiveChallengeRecord
import com.example.service.ChallengeForegroundService
import com.example.service.ChallengePhase
import com.example.service.ChallengeStateHolder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChallengeServiceBackgroundingTest {

    private lateinit var context: RiseApplication
    private lateinit var controller: ServiceController<ChallengeForegroundService>

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ChallengeStateHolder.reset()
        context.activeChallengeStore.clear()
        runBlocking { context.historyRepository.clearAll() }
    }

    @After
    fun tearDown() {
        if (::controller.isInitialized) {
            controller.destroy()
        }
        ChallengeStateHolder.reset()
        context.activeChallengeStore.clear()
    }

    private fun awaitPhase(target: ChallengePhase, timeoutMs: Long = 3000L) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (ChallengeStateHolder.state.value.phase != target && System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(25)
        }
        ShadowLooper.idleMainLooper()
    }

    @Test
    fun `foreground service keeps persistent ongoing notification and verifies QR to log completion`() {
        val token = runBlocking { context.settingsRepository.ensureQrTokenInitialized() }

        val startIntent = Intent(context, ChallengeForegroundService::class.java).apply {
            action = ChallengeForegroundService.ACTION_START_CHALLENGE
            putExtra(ChallengeForegroundService.EXTRA_OVERRIDE_DURATION_SECONDS, 500)
        }

        controller = Robolectric.buildService(ChallengeForegroundService::class.java, startIntent)
            .create()
            .startCommand(0, 1)

        awaitPhase(ChallengePhase.ACTIVE_COUNTDOWN)

        val stateAfterStart = ChallengeStateHolder.state.value
        assertEquals(ChallengePhase.ACTIVE_COUNTDOWN, stateAfterStart.phase)
        assertTrue(stateAfterStart.remainingSeconds in 497..500)

        // Verify ongoing persistent foreground notification exists for background/screen-off survival
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNotificationManager = shadowOf(notificationManager)
        val notification = shadowNotificationManager.getNotification(
            ChallengeForegroundService.NOTIFICATION_ID
        )
        assertNotNull(notification)
        assertTrue((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0)

        // Unrelated QR code must be rejected and keep countdown active
        val badQrIntent = Intent(context, ChallengeForegroundService::class.java).apply {
            action = ChallengeForegroundService.ACTION_VERIFY_QR
            putExtra(ChallengeForegroundService.EXTRA_SCANNED_QR, "https://unrelated.example.com")
        }
        controller.get().onStartCommand(badQrIntent, 0, 2)
        ShadowLooper.idleMainLooper()

        assertEquals(ChallengePhase.ACTIVE_COUNTDOWN, ChallengeStateHolder.state.value.phase)
        assertNotNull(ChallengeStateHolder.state.value.lastQrError)

        // Strict mode blocks unauthorized stop before QR verification
        val unauthorizedStop = Intent(context, ChallengeForegroundService::class.java).apply {
            action = ChallengeForegroundService.ACTION_STOP_VERIFIED
        }
        controller.get().onStartCommand(unauthorizedStop, 0, 3)
        ShadowLooper.idleMainLooper()
        assertEquals(ChallengePhase.ACTIVE_COUNTDOWN, ChallengeStateHolder.state.value.phase)

        // Valid QR transitions to VERIFIED_AWAITING_STOP
        val validQrIntent = Intent(context, ChallengeForegroundService::class.java).apply {
            action = ChallengeForegroundService.ACTION_VERIFY_QR
            putExtra(ChallengeForegroundService.EXTRA_SCANNED_QR, token)
        }
        controller.get().onStartCommand(validQrIntent, 0, 4)
        awaitPhase(ChallengePhase.VERIFIED_AWAITING_STOP)

        assertEquals(ChallengePhase.VERIFIED_AWAITING_STOP, ChallengeStateHolder.state.value.phase)

        // Stop challenge after verification records COMPLETED in Room
        val stopVerifiedIntent = Intent(context, ChallengeForegroundService::class.java).apply {
            action = ChallengeForegroundService.ACTION_STOP_VERIFIED
        }
        controller.get().onStartCommand(stopVerifiedIntent, 0, 5)
        awaitPhase(ChallengePhase.IDLE)

        assertEquals(ChallengePhase.IDLE, ChallengeStateHolder.state.value.phase)
        assertFalse(context.activeChallengeStore.load().isActive)

        val history = runBlocking { context.historyRepository.allHistory.first() }
        assertEquals(1, history.size)
        assertEquals(ChallengeOutcome.COMPLETED.name, history.first().status)
    }

    @Test
    fun `resuming active challenge with elapsed time preserves remaining seconds accurately`() {
        runBlocking { context.settingsRepository.ensureQrTokenInitialized() }
        val now = System.currentTimeMillis()
        context.activeChallengeStore.saveActive(
            ActiveChallengeRecord(
                isActive = true,
                isVerified = false,
                scheduledAlarmTimeMillis = now - 200_000L,
                triggeredAtMillis = now - 200_000L,
                targetEndWallMillis = now + 300_000L,
                durationSeconds = 500,
                strictModeEnabled = true,
                snoozeDisabled = true,
                expectedQrToken = "RISE500:testtoken:123456"
            )
        )

        val resumeIntent = Intent(context, ChallengeForegroundService::class.java).apply {
            action = ChallengeForegroundService.ACTION_RESUME_CHALLENGE
        }
        controller = Robolectric.buildService(ChallengeForegroundService::class.java, resumeIntent)
            .create()
            .startCommand(0, 1)

        awaitPhase(ChallengePhase.ACTIVE_COUNTDOWN)

        val resumedState = ChallengeStateHolder.state.value
        assertEquals(ChallengePhase.ACTIVE_COUNTDOWN, resumedState.phase)
        assertTrue(resumedState.remainingSeconds in 295..301)
    }
}

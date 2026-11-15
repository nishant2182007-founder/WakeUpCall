package com.example.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.R
import com.example.RiseApplication
import com.example.alarm.AlarmAudioPlayer
import com.example.alarm.AlarmScheduler
import com.example.data.HistoryRepository
import com.example.data.db.RiseDatabase
import com.example.data.prefs.ActiveChallengeRecord
import com.example.data.prefs.ActiveChallengeStore
import com.example.data.prefs.RiseSettings
import com.example.data.prefs.RiseSettingsRepository
import com.example.domain.CountdownCalculator
import com.example.domain.MotivationalMessages
import com.example.domain.QrCodeManager
import com.example.ui.challenge.ChallengeActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ChallengeForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var countdownJob: Job? = null

    private lateinit var audioPlayer: AlarmAudioPlayer
    private lateinit var settingsRepo: RiseSettingsRepository
    private lateinit var historyRepo: HistoryRepository
    private lateinit var activeStore: ActiveChallengeStore
    private lateinit var alarmScheduler: AlarmScheduler

    private var endElapsedRealtimeMillis: Long = 0L
    private var totalDurationSeconds: Int = RiseSettings.DEFAULT_COUNTDOWN_SECONDS
    private var scheduledAlarmTimeMillis: Long = 0L
    private var triggeredAtMillis: Long = 0L
    private var strictModeEnabled: Boolean = true
    private var snoozeDisabled: Boolean = true
    private var expectedQrToken: String = ""
    private var hasRecordedOutcome: Boolean = false

    override fun onCreate() {
        super.onCreate()
        RiseApplication.createNotificationChannels(this)
        audioPlayer = AlarmAudioPlayer(this)
        val app = application as? RiseApplication
        settingsRepo = app?.settingsRepository ?: RiseSettingsRepository(this)
        historyRepo = app?.historyRepository ?: HistoryRepository(
            RiseDatabase.getInstance(this).challengeHistoryDao()
        )
        activeStore = app?.activeChallengeStore ?: ActiveChallengeStore(this)
        alarmScheduler = app?.alarmScheduler ?: AlarmScheduler(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_CHALLENGE -> {
                val scheduledMillis = intent.getLongExtra(
                    EXTRA_SCHEDULED_ALARM_MILLIS,
                    System.currentTimeMillis()
                )
                val overrideDuration = intent.getIntExtra(EXTRA_OVERRIDE_DURATION_SECONDS, -1)
                startOrResumeChallenge(
                    scheduledMillis = scheduledMillis,
                    overrideDurationSeconds = if (overrideDuration > 0) overrideDuration else null,
                    resumeFromStore = false
                )
            }

            ACTION_RESUME_CHALLENGE -> {
                startOrResumeChallenge(
                    scheduledMillis = System.currentTimeMillis(),
                    overrideDurationSeconds = null,
                    resumeFromStore = true
                )
            }

            ACTION_VERIFY_QR -> {
                val scanned = intent.getStringExtra(EXTRA_SCANNED_QR)
                handleQrVerification(scanned)
            }

            ACTION_STOP_VERIFIED -> {
                handleStopVerified()
            }

            ACTION_DISMISS_EXPIRED -> {
                handleDismissExpired()
            }

            ACTION_SNOOZE -> {
                handleSnooze()
            }

            else -> {
                val existing = activeStore.load()
                if (existing.isActive) {
                    startOrResumeChallenge(
                        scheduledMillis = existing.scheduledAlarmTimeMillis,
                        overrideDurationSeconds = null,
                        resumeFromStore = true
                    )
                } else {
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    private fun startOrResumeChallenge(
        scheduledMillis: Long,
        overrideDurationSeconds: Int?,
        resumeFromStore: Boolean
    ) {
        val immediateNotification = buildNotification(
            title = "Wake Up Call Active",
            content = "Initializing morning challenge...",
            includeFullScreenIntent = true
        )
        promoteToForeground(immediateNotification)

        serviceScope.launch {
            val settings = settingsRepo.getSnapshot()
            val stored = activeStore.load()

            if (resumeFromStore && stored.isActive) {
                totalDurationSeconds = stored.durationSeconds
                scheduledAlarmTimeMillis = stored.scheduledAlarmTimeMillis
                triggeredAtMillis = stored.triggeredAtMillis
                strictModeEnabled = stored.strictModeEnabled
                snoozeDisabled = stored.snoozeDisabled
                expectedQrToken = stored.expectedQrToken.ifBlank { settings.qrSecretToken }

                if (stored.isVerified) {
                    hasRecordedOutcome = false
                    audioPlayer.stop()
                    ChallengeStateHolder.setState(
                        ChallengeRuntimeState(
                            phase = ChallengePhase.VERIFIED_AWAITING_STOP,
                            remainingSeconds = CountdownCalculator.computeRemainingAfterReboot(
                                stored.targetEndWallMillis,
                                System.currentTimeMillis()
                            ),
                            totalDurationSeconds = totalDurationSeconds,
                            motivationalMessage = "QR anchor verified. Stop your challenge to start your day.",
                            strictModeEnabled = strictModeEnabled,
                            snoozeDisabled = snoozeDisabled,
                            scheduledAlarmTimeMillis = scheduledAlarmTimeMillis,
                            triggeredAtMillis = triggeredAtMillis,
                            verifiedAtMillis = stored.verifiedAtMillis,
                            expectedQrToken = expectedQrToken
                        )
                    )
                    updateNotification(
                        title = "Wake Up Call • QR Verified",
                        content = "Tap to stop challenge and log your morning victory."
                    )
                    launchChallengeActivity()
                    return@launch
                }

                val remaining = CountdownCalculator.computeRemainingAfterReboot(
                    targetEndWallMillis = stored.targetEndWallMillis,
                    currentWallMillis = System.currentTimeMillis()
                )
                if (remaining <= 0) {
                    handleCountdownExpired()
                    return@launch
                }
                endElapsedRealtimeMillis = SystemClock.elapsedRealtime() + remaining * 1000L
            } else {
                val duration = overrideDurationSeconds ?: settings.countdownDurationSeconds
                val nowWall = System.currentTimeMillis()
                totalDurationSeconds = duration
                scheduledAlarmTimeMillis = scheduledMillis
                triggeredAtMillis = nowWall
                strictModeEnabled = settings.strictModeEnabled
                snoozeDisabled = settings.snoozeDisabled
                expectedQrToken = settings.qrSecretToken
                hasRecordedOutcome = false

                endElapsedRealtimeMillis = SystemClock.elapsedRealtime() + duration * 1000L
                val targetEndWall = nowWall + duration * 1000L

                activeStore.saveActive(
                    ActiveChallengeRecord(
                        isActive = true,
                        isVerified = false,
                        scheduledAlarmTimeMillis = scheduledAlarmTimeMillis,
                        triggeredAtMillis = triggeredAtMillis,
                        targetEndWallMillis = targetEndWall,
                        durationSeconds = totalDurationSeconds,
                        strictModeEnabled = strictModeEnabled,
                        snoozeDisabled = snoozeDisabled,
                        expectedQrToken = expectedQrToken
                    )
                )
            }

            audioPlayer.start(
                soundEnabled = settings.soundEnabled,
                volume = settings.alarmVolume,
                vibrationEnabled = settings.vibrationEnabled
            )

            launchChallengeActivity()
            startCountdownLoop()
        }
    }

    private fun startCountdownLoop() {
        countdownJob?.cancel()
        countdownJob = serviceScope.launch {
            while (isActive) {
                val remaining = CountdownCalculator.computeRemainingSeconds(
                    endElapsedRealtimeMillis = endElapsedRealtimeMillis,
                    currentElapsedRealtimeMillis = SystemClock.elapsedRealtime()
                )
                val motivation = MotivationalMessages.messageForRemainingSeconds(
                    remainingSeconds = remaining,
                    totalDurationSeconds = totalDurationSeconds
                )

                ChallengeStateHolder.update { current ->
                    current.copy(
                        phase = ChallengePhase.ACTIVE_COUNTDOWN,
                        remainingSeconds = remaining,
                        totalDurationSeconds = totalDurationSeconds,
                        motivationalMessage = motivation,
                        strictModeEnabled = strictModeEnabled,
                        snoozeDisabled = snoozeDisabled,
                        scheduledAlarmTimeMillis = scheduledAlarmTimeMillis,
                        triggeredAtMillis = triggeredAtMillis,
                        expectedQrToken = expectedQrToken
                    )
                }

                updateNotification(
                    title = "Wake Up Call • ${CountdownCalculator.formatDurationSeconds(remaining)} (${remaining}s)",
                    content = motivation
                )

                if (remaining <= 0) {
                    handleCountdownExpired()
                    break
                }
                delay(1000L)
            }
        }
    }

    private fun handleQrVerification(scannedPayload: String?) {
        val currentState = ChallengeStateHolder.state.value
        if (currentState.phase != ChallengePhase.ACTIVE_COUNTDOWN) return

        val tokenToMatch = expectedQrToken.ifBlank { currentState.expectedQrToken }
        if (QrCodeManager.verifyScannedPayload(scannedPayload, tokenToMatch)) {
            countdownJob?.cancel()
            audioPlayer.stop()
            val verifiedAt = System.currentTimeMillis()
            activeStore.markVerified(verifiedAt)

            ChallengeStateHolder.update { state ->
                state.copy(
                    phase = ChallengePhase.VERIFIED_AWAITING_STOP,
                    verifiedAtMillis = verifiedAt,
                    lastQrError = null,
                    motivationalMessage = "QR anchor verified. Tap Stop Challenge to log your morning."
                )
            }

            updateNotification(
                title = "Wake Up Call • QR Verified",
                content = "Tap to stop challenge and complete your wake-up log."
            )
        } else {
            ChallengeStateHolder.update { state ->
                state.copy(
                    lastQrError = "Invalid QR code. Scan your printed Wake Up Call anchor sheet."
                )
            }
        }
    }

    private fun handleStopVerified() {
        val currentState = ChallengeStateHolder.state.value
        if (currentState.phase != ChallengePhase.VERIFIED_AWAITING_STOP && strictModeEnabled) {
            return
        }

        countdownJob?.cancel()
        audioPlayer.stop()

        serviceScope.launch {
            if (!hasRecordedOutcome && currentState.phase == ChallengePhase.VERIFIED_AWAITING_STOP) {
                hasRecordedOutcome = true
                val scanMillis = currentState.verifiedAtMillis ?: System.currentTimeMillis()
                historyRepo.recordCompleted(
                    scheduledAlarmTimeMillis = scheduledAlarmTimeMillis,
                    triggeredAtMillis = triggeredAtMillis,
                    qrScanTimeMillis = scanMillis,
                    durationSeconds = totalDurationSeconds,
                    strictModeUsed = strictModeEnabled
                )
            }
            activeStore.clear()
            ChallengeStateHolder.reset()
            stopForegroundAndSelf()
        }
    }

    private fun handleCountdownExpired() {
        countdownJob?.cancel()
        audioPlayer.stop()

        ChallengeStateHolder.update { state ->
            state.copy(
                phase = ChallengePhase.EXPIRED_MISSED,
                remainingSeconds = 0,
                motivationalMessage = "Challenge time expired. Marked as missed."
            )
        }

        updateNotification(
            title = "Wake Up Call • Challenge Missed",
            content = "Countdown reached 0 before QR verification."
        )

        serviceScope.launch {
            if (!hasRecordedOutcome) {
                hasRecordedOutcome = true
                historyRepo.recordMissed(
                    scheduledAlarmTimeMillis = scheduledAlarmTimeMillis,
                    triggeredAtMillis = triggeredAtMillis,
                    durationSeconds = totalDurationSeconds,
                    strictModeUsed = strictModeEnabled
                )
            }
            activeStore.clear()
        }
    }

    private fun handleDismissExpired() {
        countdownJob?.cancel()
        audioPlayer.stop()
        activeStore.clear()
        ChallengeStateHolder.reset()
        stopForegroundAndSelf()
    }

    private fun handleSnooze() {
        if (snoozeDisabled) return
        countdownJob?.cancel()
        audioPlayer.stop()
        alarmScheduler.scheduleSnooze(snoozeMinutes = 5)
        activeStore.clear()
        ChallengeStateHolder.reset()
        stopForegroundAndSelf()
    }

    private fun stopForegroundAndSelf() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun launchChallengeActivity() {
        val activityIntent = Intent(this, ChallengeActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        try {
            startActivity(activityIntent)
        } catch (_: Exception) {
        }
    }

    private fun promoteToForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(title: String, content: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(
            NOTIFICATION_ID,
            buildNotification(title = title, content = content, includeFullScreenIntent = false)
        )
    }

    private fun buildNotification(
        title: String,
        content: String,
        includeFullScreenIntent: Boolean
    ): Notification {
        val launchIntent = Intent(this, ChallengeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingLaunch = PendingIntent.getActivity(
            this,
            5010,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, RiseApplication.CHANNEL_ID_ALARM)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingLaunch)

        if (includeFullScreenIntent) {
            builder.setFullScreenIntent(pendingLaunch, true)
        }
        return builder.build()
    }

    override fun onDestroy() {
        countdownJob?.cancel()
        audioPlayer.stop()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 5000

        const val ACTION_START_CHALLENGE = "com.example.action.START_CHALLENGE"
        const val ACTION_RESUME_CHALLENGE = "com.example.action.RESUME_CHALLENGE"
        const val ACTION_VERIFY_QR = "com.example.action.VERIFY_QR"
        const val ACTION_STOP_VERIFIED = "com.example.action.STOP_VERIFIED"
        const val ACTION_DISMISS_EXPIRED = "com.example.action.DISMISS_EXPIRED"
        const val ACTION_SNOOZE = "com.example.action.SNOOZE"

        const val EXTRA_SCHEDULED_ALARM_MILLIS = "extra_scheduled_alarm_millis"
        const val EXTRA_OVERRIDE_DURATION_SECONDS = "extra_override_duration_seconds"
        const val EXTRA_SCANNED_QR = "extra_scanned_qr"

        fun startChallenge(
            context: Context,
            scheduledAlarmMillis: Long = System.currentTimeMillis(),
            overrideDurationSeconds: Int? = null
        ) {
            val intent = Intent(context, ChallengeForegroundService::class.java).apply {
                action = ACTION_START_CHALLENGE
                putExtra(EXTRA_SCHEDULED_ALARM_MILLIS, scheduledAlarmMillis)
                if (overrideDurationSeconds != null) {
                    putExtra(EXTRA_OVERRIDE_DURATION_SECONDS, overrideDurationSeconds)
                }
            }
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        fun resumeChallenge(context: Context) {
            val intent = Intent(context, ChallengeForegroundService::class.java).apply {
                action = ACTION_RESUME_CHALLENGE
            }
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        fun submitQrScan(context: Context, scannedPayload: String) {
            val intent = Intent(context, ChallengeForegroundService::class.java).apply {
                action = ACTION_VERIFY_QR
                putExtra(EXTRA_SCANNED_QR, scannedPayload)
            }
            context.startService(intent)
        }

        fun stopVerifiedChallenge(context: Context) {
            val intent = Intent(context, ChallengeForegroundService::class.java).apply {
                action = ACTION_STOP_VERIFIED
            }
            context.startService(intent)
        }

        fun dismissExpiredChallenge(context: Context) {
            val intent = Intent(context, ChallengeForegroundService::class.java).apply {
                action = ACTION_DISMISS_EXPIRED
            }
            context.startService(intent)
        }

        fun snoozeChallenge(context: Context) {
            val intent = Intent(context, ChallengeForegroundService::class.java).apply {
                action = ACTION_SNOOZE
            }
            context.startService(intent)
        }
    }
}

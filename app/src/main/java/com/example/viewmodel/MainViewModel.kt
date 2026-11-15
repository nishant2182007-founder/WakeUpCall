package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.RiseApplication
import com.example.alarm.AlarmAudioPlayer
import com.example.alarm.AlarmScheduler
import com.example.alarm.SystemReadinessChecker
import com.example.alarm.SystemReadinessStatus
import com.example.data.HistoryRepository
import com.example.data.HistorySummary
import com.example.data.db.ChallengeHistoryEntity
import com.example.data.prefs.RiseSettings
import com.example.data.prefs.RiseSettingsRepository
import com.example.domain.CountdownCalculator
import com.example.service.ChallengeForegroundService
import com.example.service.ChallengeRuntimeState
import com.example.service.ChallengeStateHolder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val settings: RiseSettings = RiseSettings(),
    val history: List<ChallengeHistoryEntity> = emptyList(),
    val historySummary: HistorySummary = HistorySummary(),
    val challengeState: ChallengeRuntimeState = ChallengeRuntimeState(),
    val readiness: SystemReadinessStatus = SystemReadinessStatus(
        cameraGranted = false,
        notificationsGranted = false,
        exactAlarmAllowed = false,
        fullScreenIntentAllowed = false,
        ignoringBatteryOptimizations = false
    ),
    val nextAlarmTriggerMillis: Long? = null,
    val isTestingAudio: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RiseApplication
    private val settingsRepo: RiseSettingsRepository = app.settingsRepository
    private val historyRepo: HistoryRepository = app.historyRepository
    private val alarmScheduler: AlarmScheduler = app.alarmScheduler
    private val testAudioPlayer = AlarmAudioPlayer(application)

    private val readinessFlow = MutableStateFlow(SystemReadinessChecker.check(application))
    private val isTestingAudioFlow = MutableStateFlow(false)

    val uiState: StateFlow<MainUiState> = combine(
        settingsRepo.settingsFlow,
        historyRepo.allHistory,
        historyRepo.summary,
        ChallengeStateHolder.state,
        readinessFlow,
        isTestingAudioFlow
    ) { values ->
        val settings = values[0] as RiseSettings
        @Suppress("UNCHECKED_CAST")
        val history = values[1] as List<ChallengeHistoryEntity>
        val summary = values[2] as HistorySummary
        val challengeState = values[3] as ChallengeRuntimeState
        val readiness = values[4] as SystemReadinessStatus
        val testingAudio = values[5] as Boolean

        val nextTrigger = if (settings.alarmEnabled) {
            CountdownCalculator.computeNextAlarmTriggerMillis(
                hour = settings.alarmHour,
                minute = settings.alarmMinute,
                nowMillis = System.currentTimeMillis()
            )
        } else {
            null
        }

        MainUiState(
            settings = settings,
            history = history,
            historySummary = summary,
            challengeState = challengeState,
            readiness = readiness,
            nextAlarmTriggerMillis = nextTrigger,
            isTestingAudio = testingAudio
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(readiness = SystemReadinessChecker.check(application))
    )

    init {
        viewModelScope.launch {
            settingsRepo.ensureQrTokenInitialized()
            val snapshot = settingsRepo.getSnapshot()
            if (snapshot.alarmEnabled) {
                alarmScheduler.scheduleDailyAlarm(snapshot.alarmHour, snapshot.alarmMinute)
            }
        }
    }

    fun refreshReadiness() {
        readinessFlow.value = SystemReadinessChecker.check(app)
    }

    fun toggleAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setAlarmEnabled(enabled)
            val snapshot = settingsRepo.getSnapshot()
            if (enabled) {
                alarmScheduler.scheduleDailyAlarm(snapshot.alarmHour, snapshot.alarmMinute)
            } else {
                alarmScheduler.cancelDailyAlarm()
            }
        }
    }

    fun setAlarmTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepo.setAlarmTime(hour, minute)
            settingsRepo.setAlarmEnabled(true)
            alarmScheduler.scheduleDailyAlarm(hour, minute)
        }
    }

    fun setCountdownDurationSeconds(seconds: Int) {
        viewModelScope.launch {
            settingsRepo.setCountdownDurationSeconds(seconds)
        }
    }

    fun setStrictModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setStrictModeEnabled(enabled)
        }
    }

    fun setSnoozeDisabled(disabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setSnoozeDisabled(disabled)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setSoundEnabled(enabled)
            if (!enabled) stopTestAudio()
        }
    }

    fun setAlarmVolume(volume: Float) {
        viewModelScope.launch {
            settingsRepo.setAlarmVolume(volume)
            if (isTestingAudioFlow.value) {
                testAudioPlayer.updateVolume(volume)
            }
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setVibrationEnabled(enabled)
        }
    }

    fun regenerateQrToken() {
        viewModelScope.launch {
            settingsRepo.regenerateQrToken()
        }
    }

    fun startChallengeNow(overrideDurationSeconds: Int? = null) {
        stopTestAudio()
        ChallengeForegroundService.startChallenge(
            context = app,
            scheduledAlarmMillis = System.currentTimeMillis(),
            overrideDurationSeconds = overrideDurationSeconds
        )
    }

    fun toggleTestAudio() {
        if (isTestingAudioFlow.value) {
            stopTestAudio()
        } else {
            val s = uiState.value.settings
            testAudioPlayer.start(
                soundEnabled = s.soundEnabled,
                volume = s.alarmVolume,
                vibrationEnabled = s.vibrationEnabled
            )
            isTestingAudioFlow.value = true
        }
    }

    fun stopTestAudio() {
        testAudioPlayer.stop()
        isTestingAudioFlow.value = false
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepo.clearAll()
        }
    }

    override fun onCleared() {
        testAudioPlayer.stop()
        super.onCleared()
    }
}

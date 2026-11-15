package com.example.service

import com.example.domain.MotivationalMessages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ChallengePhase {
    IDLE,
    ACTIVE_COUNTDOWN,
    VERIFIED_AWAITING_STOP,
    EXPIRED_MISSED
}

data class ChallengeRuntimeState(
    val phase: ChallengePhase = ChallengePhase.IDLE,
    val remainingSeconds: Int = 500,
    val totalDurationSeconds: Int = 500,
    val motivationalMessage: String = MotivationalMessages.messageForElapsedSeconds(0),
    val strictModeEnabled: Boolean = true,
    val snoozeDisabled: Boolean = true,
    val scheduledAlarmTimeMillis: Long = 0L,
    val triggeredAtMillis: Long = 0L,
    val verifiedAtMillis: Long? = null,
    val lastQrError: String? = null,
    val expectedQrToken: String = ""
) {
    val progressFraction: Float
        get() = if (totalDurationSeconds <= 0) 0f
        else (remainingSeconds.toFloat() / totalDurationSeconds.toFloat()).coerceIn(0f, 1f)
}

object ChallengeStateHolder {
    private val _state = MutableStateFlow(ChallengeRuntimeState())
    val state: StateFlow<ChallengeRuntimeState> = _state.asStateFlow()

    fun update(transform: (ChallengeRuntimeState) -> ChallengeRuntimeState) {
        _state.value = transform(_state.value)
    }

    fun setState(newState: ChallengeRuntimeState) {
        _state.value = newState
    }

    fun reset() {
        _state.value = ChallengeRuntimeState()
    }
}

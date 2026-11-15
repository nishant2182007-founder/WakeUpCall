package com.example.ui.challenge

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.ChallengeForegroundService
import com.example.service.ChallengePhase
import com.example.service.ChallengeStateHolder
import com.example.ui.theme.Rise500Theme

class ChallengeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenBehavior()
        enableEdgeToEdge()

        setContent {
            Rise500Theme {
                val state by ChallengeStateHolder.state.collectAsStateWithLifecycle()

                LaunchedEffect(state.phase) {
                    if (state.phase == ChallengePhase.IDLE) {
                        val isTestMode = intent?.getBooleanExtra(EXTRA_UI_TEST_MODE, false) == true
                        if (!isTestMode) {
                            finish()
                        }
                    }
                }

                ChallengeScreen(
                    state = state,
                    onQrScanned = { payload ->
                        ChallengeForegroundService.submitQrScan(this@ChallengeActivity, payload)
                    },
                    onStopVerifiedChallenge = {
                        ChallengeForegroundService.stopVerifiedChallenge(this@ChallengeActivity)
                        finish()
                    },
                    onDismissExpired = {
                        ChallengeForegroundService.dismissExpiredChallenge(this@ChallengeActivity)
                        finish()
                    },
                    onSnooze = {
                        ChallengeForegroundService.snoozeChallenge(this@ChallengeActivity)
                        finish()
                    },
                    onEmergencyDial = {
                        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:911")
                        }
                        try {
                            startActivity(dialIntent)
                        } catch (_: Exception) {
                        }
                    },
                    onAllowBackExit = {
                        finish()
                    }
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    companion object {
        const val EXTRA_UI_TEST_MODE = "extra_ui_test_mode"
    }
}

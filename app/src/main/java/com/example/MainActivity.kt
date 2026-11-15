package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.navigation.RiseNavHost
import com.example.ui.theme.Rise500Theme
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshReadiness()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            Rise500Theme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                RiseNavHost(
                    uiState = uiState,
                    onToggleAlarmEnabled = viewModel::toggleAlarmEnabled,
                    onSetAlarmTime = viewModel::setAlarmTime,
                    onSetCountdownDuration = viewModel::setCountdownDurationSeconds,
                    onSetStrictMode = viewModel::setStrictModeEnabled,
                    onSetSnoozeDisabled = viewModel::setSnoozeDisabled,
                    onSetSoundEnabled = viewModel::setSoundEnabled,
                    onSetAlarmVolume = viewModel::setAlarmVolume,
                    onSetVibrationEnabled = viewModel::setVibrationEnabled,
                    onToggleTestAudio = viewModel::toggleTestAudio,
                    onRegenerateQr = viewModel::regenerateQrToken,
                    onStartTestChallenge = { viewModel.startChallengeNow() },
                    onClearHistory = viewModel::clearHistory,
                    onRefreshReadiness = viewModel::refreshReadiness
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshReadiness()
    }

    override fun onStop() {
        super.onStop()
        viewModel.stopTestAudio()
    }
}

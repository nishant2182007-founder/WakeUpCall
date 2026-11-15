package com.example.ui.challenge

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CountdownCalculator
import com.example.service.ChallengePhase
import com.example.service.ChallengeRuntimeState
import com.example.ui.components.QrCameraScanner
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldIgnition
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

@Composable
fun ChallengeScreen(
    state: ChallengeRuntimeState,
    onQrScanned: (String) -> Unit,
    onStopVerifiedChallenge: () -> Unit,
    onDismissExpired: () -> Unit,
    onSnooze: () -> Unit,
    onEmergencyDial: () -> Unit,
    onAllowBackExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showScanner by remember { mutableStateOf(false) }
    var strictBackAttempted by remember { mutableStateOf(false) }

    LaunchedEffect(state.phase) {
        if (state.phase != ChallengePhase.ACTIVE_COUNTDOWN) {
            showScanner = false
        }
    }

    LaunchedEffect(strictBackAttempted) {
        if (strictBackAttempted) {
            delay(3000L)
            strictBackAttempted = false
        }
    }

    BackHandler(enabled = true) {
        when {
            showScanner -> showScanner = false
            state.strictModeEnabled && state.phase == ChallengePhase.ACTIVE_COUNTDOWN -> {
                strictBackAttempted = true
            }
            state.phase == ChallengePhase.VERIFIED_AWAITING_STOP -> onStopVerifiedChallenge()
            state.phase == ChallengePhase.EXPIRED_MISSED -> onDismissExpired()
            else -> onAllowBackExit()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        if (showScanner && state.phase == ChallengePhase.ACTIVE_COUNTDOWN) {
            Box(modifier = Modifier.fillMaxSize()) {
                QrCameraScanner(
                    onQrDetected = { payload ->
                        onQrScanned(payload)
                    },
                    onClose = { showScanner = false },
                    subtitle = "Scan your printed Wake Up Call QR anchor to unlock"
                )
                if (!state.lastQrError.isNullOrBlank()) {
                    Surface(
                        color = CrimsonContainer,
                        border = BorderStroke(1.dp, CrimsonAlert),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(top = 76.dp, start = 20.dp, end = 20.dp)
                            .testTag("qr_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Wrong QR code",
                                tint = CrimsonAlert
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = state.lastQrError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Status Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (state.strictModeEnabled) EmeraldContainer else SurfaceElevated,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (state.strictModeEnabled) EmeraldIgnition.copy(alpha = 0.5f) else OutlineSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (state.strictModeEnabled) EmeraldIgnition else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.strictModeEnabled) "STRICT MODE" else "STANDARD MODE",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.strictModeEnabled) EmeraldIgnition else TextSecondary
                            )
                        }
                    }

                    TextButton(
                        onClick = onEmergencyDial,
                        modifier = Modifier.testTag("emergency_dial_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Emergency dialer",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Emergency",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                // Main Content Phase
                when (state.phase) {
                    ChallengePhase.ACTIVE_COUNTDOWN, ChallengePhase.IDLE -> {
                        ActiveCountdownContent(
                            state = state,
                            strictBackAttempted = strictBackAttempted,
                            onOpenScanner = { showScanner = true },
                            onSnooze = onSnooze,
                            onDismissStandard = onAllowBackExit
                        )
                    }

                    ChallengePhase.VERIFIED_AWAITING_STOP -> {
                        VerifiedConfirmationContent(
                            state = state,
                            onStopVerifiedChallenge = onStopVerifiedChallenge
                        )
                    }

                    ChallengePhase.EXPIRED_MISSED -> {
                        ExpiredMissedContent(
                            state = state,
                            onDismissExpired = onDismissExpired
                        )
                    }
                }

                // Subtle footer
                Text(
                    text = "WAKE UP CALL • LOCAL MORNING DISCIPLINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveCountdownContent(
    state: ChallengeRuntimeState,
    strictBackAttempted: Boolean,
    onOpenScanner: () -> Unit,
    onSnooze: () -> Unit,
    onDismissStandard: () -> Unit
) {
    val ringColor = when {
        state.remainingSeconds <= 60 -> CrimsonAlert
        state.remainingSeconds <= 180 -> AmberPulse
        else -> EmeraldIgnition
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(276.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 12.dp.toPx()
                val inset = strokeWidth / 2f + 8.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)

                // Ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringColor.copy(alpha = 0.14f), Color.Transparent)
                    ),
                    radius = size.minDimension / 2f
                )

                // Track
                drawArc(
                    color = SurfaceElevated,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Active progress
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * state.progressFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.remainingSeconds.toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 72.sp,
                    lineHeight = 76.sp,
                    color = Color.White,
                    modifier = Modifier.testTag("countdown_seconds_text")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${CountdownCalculator.formatDurationSeconds(state.remainingSeconds)} REMAINING",
                    style = MaterialTheme.typography.labelMedium,
                    color = ringColor
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Motivational message changing every 60 seconds
        Surface(
            color = SurfaceDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, OutlineSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = state.motivationalMessage,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "motivational_quote"
            ) { message ->
                Text(
                    text = "\"$message\"",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                        .testTag("motivational_message_text")
                )
            }
        }

        AnimatedVisibility(visible = strictBackAttempted) {
            Surface(
                color = AmberContainer,
                border = BorderStroke(1.dp, AmberPulse),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .testTag("strict_mode_blocked_banner")
            ) {
                Text(
                    text = "Strict Mode is active. Back button cannot dismiss — scan your QR anchor to unlock.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmberPulse,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        AnimatedVisibility(visible = !state.lastQrError.isNullOrBlank()) {
            Surface(
                color = CrimsonContainer,
                border = BorderStroke(1.dp, CrimsonAlert),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .testTag("challenge_qr_error")
            ) {
                Text(
                    text = state.lastQrError ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrimsonAlert,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onOpenScanner,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldIgnition,
                contentColor = EmeraldOnPrimary
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .testTag("scan_qr_unlock_button")
        ) {
            Icon(
                imageVector = Icons.Default.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "SCAN QR TO UNLOCK",
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (!state.snoozeDisabled) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSnooze,
                border = BorderStroke(1.dp, OutlineSubtle),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("snooze_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Snooze,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "SNOOZE 5 MINUTES",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
            }
        }

        if (!state.strictModeEnabled) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onDismissStandard,
                modifier = Modifier.testTag("standard_close_button")
            ) {
                Text(
                    text = "Minimize (Standard Mode)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun VerifiedConfirmationContent(
    state: ChallengeRuntimeState,
    onStopVerifiedChallenge: () -> Unit
) {
    val scanTimeFormatted = remember(state.verifiedAtMillis) {
        val ts = state.verifiedAtMillis ?: System.currentTimeMillis()
        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ts))
    }
    val elapsed = ((state.verifiedAtMillis ?: System.currentTimeMillis()) - state.triggeredAtMillis)
        .div(1000L)
        .toInt()
        .coerceIn(0, state.totalDurationSeconds)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verified_confirmation_view")
    ) {
        Surface(
            shape = CircleShape,
            color = EmeraldContainer,
            border = BorderStroke(2.dp, EmeraldIgnition),
            modifier = Modifier.size(110.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "QR Verified",
                    tint = EmeraldIgnition,
                    modifier = Modifier.size(64.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "QR ANCHOR VERIFIED",
            style = MaterialTheme.typography.displayMedium,
            color = EmeraldIgnition,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Alarm silenced. Confirm below to stop the challenge and log your morning discipline.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, OutlineSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SCAN TIME",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = scanTimeFormatted,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "RESPONSE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${elapsed}s",
                        style = MaterialTheme.typography.titleLarge,
                        color = EmeraldIgnition
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onStopVerifiedChallenge,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldIgnition,
                contentColor = EmeraldOnPrimary
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .testTag("stop_challenge_button")
        ) {
            Text(
                text = "STOP CHALLENGE & LOG VICTORY",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun ExpiredMissedContent(
    state: ChallengeRuntimeState,
    onDismissExpired: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expired_missed_view")
    ) {
        Surface(
            shape = CircleShape,
            color = CrimsonContainer,
            border = BorderStroke(2.dp, CrimsonAlert),
            modifier = Modifier.size(110.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.TimerOff,
                    contentDescription = "Challenge Missed",
                    tint = CrimsonAlert,
                    modifier = Modifier.size(56.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "CHALLENGE MISSED",
            style = MaterialTheme.typography.displayMedium,
            color = CrimsonAlert,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "All ${state.totalDurationSeconds} seconds elapsed without verifying your printed QR anchor. Today has been logged as missed.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onDismissExpired,
            colors = ButtonDefaults.buttonColors(
                containerColor = SurfaceElevated,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("dismiss_missed_button")
        ) {
            Text(
                text = "ACKNOWLEDGE & CLOSE",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

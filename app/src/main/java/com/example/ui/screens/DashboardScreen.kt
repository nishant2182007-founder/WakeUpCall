package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.alarm.SystemReadinessChecker
import com.example.domain.CountdownCalculator
import com.example.service.ChallengePhase
import com.example.ui.challenge.ChallengeActivity
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPulse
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
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onToggleAlarm: (Boolean) -> Unit,
    onSetAlarmTime: (Int, Int) -> Unit,
    onStartTestChallenge: () -> Unit,
    onOpenQrTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    onRefreshReadiness: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showTimePicker by remember { mutableStateOf(false) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshReadiness() }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshReadiness() }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "WAKE UP CALL",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            text = "MORNING DISCIPLINE PROTOCOL",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldIgnition
                        )
                    }

                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, EmeraldIgnition.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Current streak",
                                tint = EmeraldIgnition,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${uiState.historySummary.currentStreak}D STREAK",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldIgnition
                            )
                        }
                    }
                }
            }

            // Active challenge return banner if running
            if (uiState.challengeState.phase != ChallengePhase.IDLE) {
                item {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.5.dp, EmeraldIgnition),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                context.startActivity(
                                    Intent(context, ChallengeActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                            .testTag("active_challenge_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CHALLENGE ACTIVE NOW",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldIgnition
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${uiState.challengeState.remainingSeconds}s remaining — Tap to open full-screen challenge",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Resume challenge screen",
                                tint = EmeraldIgnition,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            // Hero Alarm Card
            item {
                val settings = uiState.settings
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(
                        1.dp,
                        if (settings.alarmEnabled) EmeraldIgnition.copy(alpha = 0.35f) else OutlineSubtle
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (settings.alarmEnabled) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            EmeraldIgnition.copy(alpha = 0.12f),
                                            Color.Transparent
                                        )
                                    ),
                                    radius = size.maxDimension * 0.6f
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(22.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Alarm,
                                        contentDescription = null,
                                        tint = if (settings.alarmEnabled) EmeraldIgnition else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (settings.alarmEnabled) "DAILY ALARM ARMED" else "ALARM PAUSED",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (settings.alarmEnabled) EmeraldIgnition else TextMuted
                                    )
                                }

                                Switch(
                                    checked = settings.alarmEnabled,
                                    onCheckedChange = onToggleAlarm,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = EmeraldOnPrimary,
                                        checkedTrackColor = EmeraldIgnition,
                                        uncheckedTrackColor = SurfaceElevated
                                    ),
                                    modifier = Modifier.testTag("alarm_enable_switch")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = CountdownCalculator.formatAlarmTime(
                                    settings.alarmHour,
                                    settings.alarmMinute
                                ),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 50.sp,
                                lineHeight = 54.sp,
                                color = if (settings.alarmEnabled) Color.White else TextMuted,
                                modifier = Modifier
                                    .clickable { showTimePicker = true }
                                    .padding(vertical = 4.dp)
                                    .testTag("alarm_time_display")
                            )

                            val nextTriggerText = uiState.nextAlarmTriggerMillis?.let { trigger ->
                                val diffMs = (trigger - System.currentTimeMillis()).coerceAtLeast(0L)
                                val totalMins = (diffMs / 60_000L).toInt()
                                val hrs = totalMins / 60
                                val mins = totalMins % 60
                                "Fires in ${hrs}h ${mins}m • Tap time to edit"
                            } ?: "Enable alarm to schedule daily wake-up"

                            Text(
                                text = nextTriggerText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusChip(
                                    label = "${settings.countdownDurationSeconds}s TIMER",
                                    accent = EmeraldIgnition
                                )
                                StatusChip(
                                    label = if (settings.strictModeEnabled) "STRICT ON" else "STANDARD",
                                    accent = if (settings.strictModeEnabled) AmberPulse else TextSecondary
                                )
                                StatusChip(
                                    label = if (settings.snoozeDisabled) "NO SNOOZE" else "SNOOZE 5M",
                                    accent = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onStartTestChallenge,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldIgnition,
                            contentColor = EmeraldOnPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("launch_challenge_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "TEST CHALLENGE",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenQrTab,
                        border = BorderStroke(1.dp, OutlineSubtle),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("open_qr_anchor_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "MY QR CODE",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }

            // System Readiness & Galaxy S26 Reliability Checklist
            item {
                val r = uiState.readiness
                val ready = r.allCriticalGranted && r.ignoringBatteryOptimizations
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(
                        1.dp,
                        if (ready) OutlineSubtle else AmberPulse.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (ready) Icons.Default.Shield else Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = if (ready) EmeraldIgnition else AmberPulse,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (ready) "GALAXY S26 READY" else "ACTION NEEDED FOR LOCK-SCREEN ALARM",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ready) EmeraldIgnition else AmberPulse
                                )
                            }
                            TextButton(onClick = onOpenSettingsTab) {
                                Text("Details", color = TextSecondary)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        ReadinessRow(
                            title = "Camera (QR Verification)",
                            granted = r.cameraGranted,
                            actionLabel = "Grant",
                            onAction = { cameraPermLauncher.launch(Manifest.permission.CAMERA) }
                        )
                        ReadinessRow(
                            title = "Notifications & Countdown",
                            granted = r.notificationsGranted,
                            actionLabel = "Allow",
                            onAction = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                        ReadinessRow(
                            title = "Exact Alarm (Android 14+)",
                            granted = r.exactAlarmAllowed,
                            actionLabel = "Enable",
                            onAction = {
                                context.startActivity(SystemReadinessChecker.exactAlarmSettingsIntent(context))
                            }
                        )
                        ReadinessRow(
                            title = "Full-Screen Lock Alert",
                            granted = r.fullScreenIntentAllowed,
                            actionLabel = "Enable",
                            onAction = {
                                context.startActivity(SystemReadinessChecker.fullScreenIntentSettingsIntent(context))
                            }
                        )
                        ReadinessRow(
                            title = "Unrestricted Battery (Doze)",
                            granted = r.ignoringBatteryOptimizations,
                            actionLabel = "Configure",
                            onAction = {
                                context.startActivity(SystemReadinessChecker.batteryOptimizationSettingsIntent())
                            }
                        )
                    }
                }
            }

            // Stats preview
            item {
                val summary = uiState.historySummary
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, OutlineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatBlock(label = "COMPLETED", value = summary.totalCompleted.toString(), color = EmeraldIgnition)
                        StatBlock(label = "MISSED", value = summary.totalMissed.toString(), color = Color.White)
                        StatBlock(
                            label = "AVG SCAN",
                            value = summary.averageScanSeconds?.let { "${it}s" } ?: "--",
                            color = AmberPulse
                        )
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = uiState.settings.alarmHour,
            initialMinute = uiState.settings.alarmMinute,
            is24Hour = false
        )
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, OutlineSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "SET WAKE-UP ALARM",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    TimePicker(state = pickerState)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showTimePicker = false }) {
                            Text("Cancel", color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onSetAlarmTime(pickerState.hour, pickerState.minute)
                                showTimePicker = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldIgnition,
                                contentColor = EmeraldOnPrimary
                            ),
                            modifier = Modifier.testTag("confirm_alarm_time_button")
                        ) {
                            Text("Save Alarm")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, accent: Color) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, OutlineSubtle)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ReadinessRow(
    title: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = if (granted) EmeraldIgnition else AmberPulse,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (granted) TextSecondary else Color.White
            )
        }
        if (!granted) {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberPulse
                )
            }
        } else {
            Text(
                text = "OK",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldIgnition
            )
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = color
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}

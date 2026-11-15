package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.alarm.SystemReadinessChecker
import com.example.data.prefs.RiseSettings
import com.example.domain.CountdownCalculator
import com.example.domain.QrCodeManager
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldIgnition
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.MainUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onToggleAlarmEnabled: (Boolean) -> Unit,
    onSetAlarmTime: (Int, Int) -> Unit,
    onSetCountdownDuration: (Int) -> Unit,
    onSetStrictMode: (Boolean) -> Unit,
    onSetSnoozeDisabled: (Boolean) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetAlarmVolume: (Float) -> Unit,
    onSetVibrationEnabled: (Boolean) -> Unit,
    onToggleTestAudio: () -> Unit,
    onRegenerateQr: () -> Unit,
    onRefreshReadiness: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = uiState.settings
    var showTimePicker by remember { mutableStateOf(false) }
    var showRegenDialog by remember { mutableStateOf(false) }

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
                .align(Alignment.TopCenter)
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "SETTINGS",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Text(
                        text = "GALAXY S26 ALARM & DISCIPLINE CONTROLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Alarm Schedule
            item {
                SettingsSectionCard(title = "ALARM SCHEDULE") {
                    SettingsSwitchRow(
                        icon = Icons.Default.Alarm,
                        title = "Daily Morning Alarm",
                        subtitle = "Fires every day at ${CountdownCalculator.formatAlarmTime(settings.alarmHour, settings.alarmMinute)}",
                        checked = settings.alarmEnabled,
                        onCheckedChange = onToggleAlarmEnabled,
                        testTag = "settings_alarm_switch"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        border = BorderStroke(1.dp, OutlineSubtle),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_change_time_button")
                    ) {
                        Text(
                            text = "CHANGE TIME (${CountdownCalculator.formatAlarmTime(settings.alarmHour, settings.alarmMinute)})",
                            color = EmeraldIgnition
                        )
                    }
                }
            }

            // Countdown & Strict Mode
            item {
                SettingsSectionCard(title = "CHALLENGE & STRICT MODE") {
                    Text(
                        text = "Countdown Duration: ${settings.countdownDurationSeconds} seconds (${CountdownCalculator.formatDurationSeconds(settings.countdownDurationSeconds)})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(300, 500, 600, 900).forEach { preset ->
                            FilterChip(
                                selected = settings.countdownDurationSeconds == preset,
                                onClick = { onSetCountdownDuration(preset) },
                                label = { Text("${preset}s") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = EmeraldIgnition
                                ),
                                modifier = Modifier.testTag("duration_preset_$preset")
                            )
                        }
                    }
                    Slider(
                        value = settings.countdownDurationSeconds.toFloat(),
                        onValueChange = { onSetCountdownDuration((it / 10f).roundToInt() * 10) },
                        valueRange = RiseSettings.MIN_COUNTDOWN_SECONDS.toFloat()..RiseSettings.MAX_COUNTDOWN_SECONDS.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldIgnition,
                            activeTrackColor = EmeraldIgnition
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchRow(
                        icon = Icons.Default.Lock,
                        title = "Strict Challenge Mode",
                        subtitle = "Disables Back button and ordinary close controls until QR anchor is scanned.",
                        checked = settings.strictModeEnabled,
                        onCheckedChange = onSetStrictMode,
                        testTag = "settings_strict_mode_switch"
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AmberPulse.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("strict_mode_disclosure_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = AmberPulse,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Android OS Transparency: No non-system Android app can guarantee an unbreakable device lockout. Emergency calling, TalkBack/accessibility services, system shutdown, and Force Stop in Android Settings always remain available by design.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // Sound, Volume, Vibration, Snooze
            item {
                SettingsSectionCard(title = "SOUND, VIBRATION & SNOOZE") {
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        title = "Alarm Sound",
                        subtitle = "Plays on Android Alarm stream even if media or ringer is muted.",
                        checked = settings.soundEnabled,
                        onCheckedChange = onSetSoundEnabled,
                        testTag = "settings_sound_switch"
                    )

                    if (settings.soundEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Alarm Volume: ${(settings.alarmVolume * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            TextButton(
                                onClick = onToggleTestAudio,
                                modifier = Modifier.testTag("test_sound_button")
                            ) {
                                Text(
                                    text = if (uiState.isTestingAudio) "Stop Test" else "Test Sound",
                                    color = EmeraldIgnition
                                )
                            }
                        }
                        Slider(
                            value = settings.alarmVolume,
                            onValueChange = onSetAlarmVolume,
                            valueRange = 0.1f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = EmeraldIgnition,
                                activeTrackColor = EmeraldIgnition
                            )
                        )
                    }

                    SettingsSwitchRow(
                        icon = Icons.Default.Vibration,
                        title = "Strong Alarm Vibration",
                        subtitle = "Continuous tactile pulse pattern during countdown.",
                        checked = settings.vibrationEnabled,
                        onCheckedChange = onSetVibrationEnabled,
                        testTag = "settings_vibration_switch"
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSwitchRow(
                        icon = Icons.Default.Snooze,
                        title = "Disable Snooze",
                        subtitle = "Removes snooze option from the morning challenge screen.",
                        checked = settings.snoozeDisabled,
                        onCheckedChange = onSetSnoozeDisabled,
                        testTag = "settings_no_snooze_switch"
                    )
                }
            }

            // QR Management
            item {
                val fingerprint = remember(settings.qrSecretToken) {
                    if (settings.qrSecretToken.isNotBlank()) QrCodeManager.tokenFingerprint(settings.qrSecretToken)
                    else "--------"
                }
                SettingsSectionCard(title = "QR ANCHOR") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = null,
                                tint = EmeraldIgnition
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Active Anchor ID: $fingerprint",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Stored offline. No account required.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                        }
                        TextButton(onClick = { showRegenDialog = true }) {
                            Text("Regenerate", color = AmberPulse)
                        }
                    }
                }
            }

            // Permissions & Galaxy S26 Reliability
            item {
                val r = uiState.readiness
                SettingsSectionCard(title = "PERMISSIONS & GALAXY S26 RELIABILITY") {
                    PermissionExplainRow(
                        icon = Icons.Default.Notifications,
                        title = "Notifications (POST_NOTIFICATIONS)",
                        explanation = "Required on Android 13+ for the ongoing countdown notification and foreground service.",
                        granted = r.notificationsGranted,
                        onConfigure = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                    PermissionExplainRow(
                        icon = Icons.Default.QrCode2,
                        title = "Camera (CAMERA)",
                        explanation = "Used strictly on-device to scan and verify your printed QR anchor.",
                        granted = r.cameraGranted,
                        onConfigure = { cameraPermLauncher.launch(Manifest.permission.CAMERA) }
                    )
                    PermissionExplainRow(
                        icon = Icons.Default.Alarm,
                        title = "Exact Alarms (Android 14+)",
                        explanation = "Ensures your 8:00 AM challenge fires on the exact second even in Doze mode.",
                        granted = r.exactAlarmAllowed,
                        onConfigure = {
                            context.startActivity(SystemReadinessChecker.exactAlarmSettingsIntent(context))
                        }
                    )
                    PermissionExplainRow(
                        icon = Icons.Default.Lock,
                        title = "Full-Screen Lock-Screen Alert",
                        explanation = "Allows the 500s challenge to wake the screen and display above the Galaxy S26 lock screen.",
                        granted = r.fullScreenIntentAllowed,
                        onConfigure = {
                            context.startActivity(SystemReadinessChecker.fullScreenIntentSettingsIntent(context))
                        }
                    )
                }
            }

            // Dedicated Samsung Battery Optimization Guide
            item {
                val batteryUnrestricted = uiState.readiness.ignoringBatteryOptimizations
                Surface(
                    color = SurfaceDark,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(
                        1.dp,
                        if (batteryUnrestricted) EmeraldIgnition.copy(alpha = 0.4f) else AmberPulse.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("samsung_battery_optimization_section")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BatteryChargingFull,
                                    contentDescription = null,
                                    tint = if (batteryUnrestricted) EmeraldIgnition else AmberPulse,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "SAMSUNG BATTERY OPTIMIZATION",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (batteryUnrestricted) EmeraldIgnition else AmberPulse
                                )
                            }
                            Surface(
                                color = if (batteryUnrestricted) EmeraldContainer else AmberContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (batteryUnrestricted) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = if (batteryUnrestricted) EmeraldIgnition else AmberPulse,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (batteryUnrestricted) "UNRESTRICTED" else "ACTION NEEDED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (batteryUnrestricted) EmeraldIgnition else AmberPulse,
                                        modifier = Modifier.testTag("samsung_battery_status_badge")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Samsung One UI can throttle background alarms and foreground timers unless Wake Up Call is excluded from battery optimization and Sleeping Apps.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        SamsungBatteryStep(
                            stepNumber = "1",
                            title = "Set App Battery to Unrestricted",
                            instruction = "Tap \"Open App Battery\" below -> tap Battery -> select Unrestricted."
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SamsungBatteryStep(
                            stepNumber = "2",
                            title = "Add to Never Auto Sleeping Apps",
                            instruction = "Open Settings -> Device care -> Battery -> Background usage limits -> Never auto sleeping apps -> tap + and add Wake Up Call."
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SamsungBatteryStep(
                            stepNumber = "3",
                            title = "Disable Unused App Sleep for Wake Up Call",
                            instruction = "In Battery -> Background usage limits, confirm Wake Up Call is not listed under Sleeping or Deep sleeping apps."
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                context.startActivity(SystemReadinessChecker.appDetailsIntent(context))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (batteryUnrestricted) SurfaceHighlight else EmeraldIgnition,
                                contentColor = if (batteryUnrestricted) Color.White else EmeraldOnPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("samsung_open_app_battery_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "OPEN APP BATTERY (SET UNRESTRICTED)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        SystemReadinessChecker.batteryOptimizationSettingsIntent()
                                    )
                                },
                                border = BorderStroke(1.dp, OutlineSubtle),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("samsung_battery_list_button")
                            ) {
                                Text(
                                    text = "Optimization List",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        SystemReadinessChecker.batterySummaryIntent(context)
                                    )
                                },
                                border = BorderStroke(1.dp, OutlineSubtle),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("samsung_device_care_button")
                            ) {
                                Text(
                                    text = "Device Care Battery",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = settings.alarmHour,
            initialMinute = settings.alarmMinute,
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
                        text = "ALARM TIME",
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
                            )
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }

    if (showRegenDialog) {
        AlertDialog(
            onDismissRequest = { showRegenDialog = false },
            containerColor = SurfaceElevated,
            title = { Text("Regenerate QR Anchor?", color = Color.White) },
            text = {
                Text(
                    "Old printed QR sheets will no longer unlock Wake Up Call alarms. Print the new QR code immediately.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRegenerateQr()
                        showRegenDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPulse, contentColor = Color.Black)
                ) {
                    Text("Regenerate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegenDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, OutlineSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldIgnition
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) EmeraldIgnition else TextMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EmeraldOnPrimary,
                checkedTrackColor = EmeraldIgnition,
                uncheckedTrackColor = SurfaceElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PermissionExplainRow(
    icon: ImageVector,
    title: String,
    explanation: String,
    granted: Boolean,
    onConfigure: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) EmeraldIgnition else AmberPulse,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
            if (granted) {
                Text(
                    text = "GRANTED",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldIgnition
                )
            } else {
                TextButton(onClick = onConfigure) {
                    Text("Configure", color = AmberPulse)
                }
            }
        }
        Text(
            text = explanation,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            modifier = Modifier.padding(start = 28.dp, top = 2.dp)
        )
    }
}

@Composable
private fun SamsungBatteryStep(
    stepNumber: String,
    title: String,
    instruction: String
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, OutlineSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = EmeraldContainer,
                border = BorderStroke(1.dp, EmeraldIgnition.copy(alpha = 0.5f)),
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stepNumber,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldIgnition
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = instruction,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

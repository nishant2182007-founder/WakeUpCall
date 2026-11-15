package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.QrAnchorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldIgnition
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextMuted
import com.example.viewmodel.MainUiState

enum class RiseDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("dashboard", "Today", Icons.Filled.Alarm, Icons.Outlined.Alarm),
    QR_ANCHOR("qr_anchor", "QR Anchor", Icons.Filled.QrCode2, Icons.Outlined.QrCode2),
    HISTORY("history", "History", Icons.Filled.History, Icons.Outlined.History),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun RiseNavHost(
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
    onStartTestChallenge: () -> Unit,
    onClearHistory: () -> Unit,
    onRefreshReadiness: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val navigateTo: (RiseDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = SurfaceDark,
                        tonalElevation = 0.dp
                    ) {
                        RiseDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == dest.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldIgnition,
                                    selectedTextColor = EmeraldIgnition,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = SurfaceDark
                    ) {
                        RiseDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == dest.route
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldIgnition,
                                    selectedTextColor = EmeraldIgnition,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = Color.Gray
                                ),
                                modifier = Modifier.testTag("nav_rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = RiseDestination.TODAY.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(RiseDestination.TODAY.route) {
                        DashboardScreen(
                            uiState = uiState,
                            onToggleAlarm = onToggleAlarmEnabled,
                            onSetAlarmTime = onSetAlarmTime,
                            onStartTestChallenge = onStartTestChallenge,
                            onOpenQrTab = { navigateTo(RiseDestination.QR_ANCHOR) },
                            onOpenSettingsTab = { navigateTo(RiseDestination.SETTINGS) },
                            onRefreshReadiness = onRefreshReadiness
                        )
                    }
                    composable(RiseDestination.QR_ANCHOR.route) {
                        QrAnchorScreen(
                            qrToken = uiState.settings.qrSecretToken,
                            onRegenerateQr = onRegenerateQr
                        )
                    }
                    composable(RiseDestination.HISTORY.route) {
                        HistoryScreen(
                            history = uiState.history,
                            summary = uiState.historySummary,
                            onClearHistory = onClearHistory
                        )
                    }
                    composable(RiseDestination.SETTINGS.route) {
                        SettingsScreen(
                            uiState = uiState,
                            onToggleAlarmEnabled = onToggleAlarmEnabled,
                            onSetAlarmTime = onSetAlarmTime,
                            onSetCountdownDuration = onSetCountdownDuration,
                            onSetStrictMode = onSetStrictMode,
                            onSetSnoozeDisabled = onSetSnoozeDisabled,
                            onSetSoundEnabled = onSetSoundEnabled,
                            onSetAlarmVolume = onSetAlarmVolume,
                            onSetVibrationEnabled = onSetVibrationEnabled,
                            onToggleTestAudio = onToggleTestAudio,
                            onRegenerateQr = onRegenerateQr,
                            onRefreshReadiness = onRefreshReadiness
                        )
                    }
                }
            }
        }
    }
}

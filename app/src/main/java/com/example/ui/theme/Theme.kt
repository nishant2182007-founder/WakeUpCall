package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AmoledDarkColorScheme = darkColorScheme(
    primary = EmeraldIgnition,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = AmberPulse,
    onSecondary = ObsidianBlack,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberPulse,
    tertiary = EmeraldDeep,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHighlight,
    outline = OutlineSubtle,
    outlineVariant = OutlineSubtle,
    error = CrimsonAlert,
    onError = ObsidianBlack,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert
)

@Composable
fun Rise500Theme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AmoledDarkColorScheme,
        typography = Typography,
        content = content
    )
}

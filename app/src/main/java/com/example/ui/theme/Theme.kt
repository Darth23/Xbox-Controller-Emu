package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GamepadDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = CarbonVoid,
    primaryContainer = EmeraldDim,
    onPrimaryContainer = EmeraldGlow,
    secondary = CyanStick,
    onSecondary = CarbonVoid,
    tertiary = XboxAmberY,
    onTertiary = CarbonVoid,
    background = CarbonVoid,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = CarbonBorder,
    outlineVariant = CarbonBorderActive,
    error = StatusError,
    onError = TextPrimary,
)

@Composable
fun BTGamepadTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = GamepadDarkColorScheme,
        typography = AppTypography,
        content = content,
    )
}

package com.focusmate.app.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FocusMateDarkColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = NavyBackground,
    primaryContainer = CyanMuted,
    onPrimaryContainer = TextPrimary,
    secondary = CyanSecondary,
    onSecondary = NavyBackground,
    background = NavyBackground,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavySurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = NavyBorder,
    error = ErrorRed,
    onError = NavyBackground
)

@Composable
fun FocusMateTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FocusMateDarkColorScheme,
        typography = FocusMateTypography,
        content = content
    )
}

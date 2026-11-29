package com.bansify.computer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun BansifyComputerTheme(
    darkTheme: Boolean = true,
    accentPreset: AccentPreset = AccentPreset.SAPPHIRE,
    content: @Composable () -> Unit
) {
    val accent = accentPreset.color
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF061322),
            primaryContainer = accent.copy(alpha = 0.22f),
            onPrimaryContainer = WinDarkTextPrimary,
            secondary = AccentCyan,
            onSecondary = Color(0xFF041C24),
            secondaryContainer = WinDarkSurfaceVariant,
            onSecondaryContainer = WinDarkTextPrimary,
            background = WinDarkCanvas,
            onBackground = WinDarkTextPrimary,
            surface = WinDarkSurface,
            onSurface = WinDarkTextPrimary,
            surfaceVariant = WinDarkSurfaceVariant,
            onSurfaceVariant = WinDarkTextSecondary,
            surfaceContainerHigh = WinDarkSurfaceElevated,
            outline = WinDarkBorder,
            outlineVariant = WinDarkBorder.copy(alpha = 0.55f),
            error = WinCloseRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.16f),
            onPrimaryContainer = WinLightTextPrimary,
            secondary = AccentIndigo,
            onSecondary = Color.White,
            secondaryContainer = WinLightSurfaceVariant,
            onSecondaryContainer = WinLightTextPrimary,
            background = WinLightCanvas,
            onBackground = WinLightTextPrimary,
            surface = WinLightSurface,
            onSurface = WinLightTextPrimary,
            surfaceVariant = WinLightSurfaceVariant,
            onSurfaceVariant = WinLightTextSecondary,
            surfaceContainerHigh = WinLightSurfaceElevated,
            outline = WinLightBorder,
            outlineVariant = WinLightBorder.copy(alpha = 0.65f),
            error = WinCloseRed,
            onError = Color.White
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BansifyTypography,
        content = content
    )
}

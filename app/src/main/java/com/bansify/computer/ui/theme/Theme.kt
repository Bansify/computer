package com.bansify.computer.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.28f),
            onPrimaryContainer = Color.White,
            secondary = AccentCyan,
            onSecondary = Color.White,
            secondaryContainer = WinDarkSurfaceVariant,
            onSecondaryContainer = Color.White,
            background = WinDarkCanvas,
            onBackground = WinDarkTextPrimary,
            surface = WinDarkSurface,
            onSurface = WinDarkTextPrimary,
            surfaceVariant = WinDarkSurfaceVariant,
            onSurfaceVariant = WinDarkTextSecondary,
            surfaceContainerLowest = WinDarkCanvas,
            surfaceContainerLow = Color(0xFF1B1B1B),
            surfaceContainer = WinDarkSurface,
            surfaceContainerHigh = WinDarkSurfaceElevated,
            surfaceContainerHighest = WinDarkSurfaceHover,
            outline = WinDarkBorder,
            outlineVariant = WinDarkBorder.copy(alpha = 0.72f),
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
        typography = BansifyTypography
    ) {
        CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface) {
            content()
        }
    }
}

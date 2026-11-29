package com.bansify.computer.ui.theme

import androidx.compose.ui.graphics.Color

// Fluent Windows 11 Dark Palette (Mica & Acrylic inspired)
val WinDarkCanvas = Color(0xFF0A0F1A)
val WinDarkSurface = Color(0xFF181D27)
val WinDarkSurfaceElevated = Color(0xFF202634)
val WinDarkSurfaceVariant = Color(0xFF283042)
val WinDarkBorder = Color(0xFF343E54)
val WinDarkTextPrimary = Color(0xFFF3F6FC)
val WinDarkTextSecondary = Color(0xFFA9B4C9)

// Fluent Windows 11 Light Palette
val WinLightCanvas = Color(0xFFEAF0F8)
val WinLightSurface = Color(0xFFF6F8FC)
val WinLightSurfaceElevated = Color(0xFFFFFFFF)
val WinLightSurfaceVariant = Color(0xFFE6ECF5)
val WinLightBorder = Color(0xFFCFD8E6)
val WinLightTextPrimary = Color(0xFF141923)
val WinLightTextSecondary = Color(0xFF556277)

// Selectable Accent Colors
val AccentBlue = Color(0xFF3898FF)
val AccentCyan = Color(0xFF00C2E0)
val AccentIndigo = Color(0xFF6B7CFF)
val AccentEmerald = Color(0xFF16C784)
val AccentAmber = Color(0xFFF5A524)
val AccentRose = Color(0xFFF45B7A)

// Window Control & Semantic Colors
val WinCloseRed = Color(0xFFE81123)
val WinSuccessGreen = Color(0xFF22C55E)
val WinWarningAmber = Color(0xFFF59E0B)

enum class AccentPreset(val id: String, val label: String, val color: Color) {
    SAPPHIRE("sapphire", "Windows Blue", AccentBlue),
    CYAN("cyan", "Electric Cyan", AccentCyan),
    INDIGO("indigo", "Fluent Indigo", AccentIndigo),
    EMERALD("emerald", "Emerald", AccentEmerald),
    AMBER("amber", "Warm Amber", AccentAmber),
    ROSE("rose", "Crimson Rose", AccentRose);

    companion object {
        fun fromId(id: String): AccentPreset = entries.firstOrNull { it.id == id } ?: SAPPHIRE
    }
}

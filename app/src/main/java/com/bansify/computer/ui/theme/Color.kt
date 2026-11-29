package com.bansify.computer.ui.theme

import androidx.compose.ui.graphics.Color

// Unified Neutral Charcoal Dark Palette anchored at #212121 (zero blue tint, high-contrast white text)
val WinDarkCanvas = Color(0xFF171717)          // Deepest chrome, Chrome tab strip, outer canvas
val WinDarkSurface = Color(0xFF212121)         // Primary app & window body background
val WinDarkSurfaceElevated = Color(0xFF292929) // Elevated cards, active titlebar, sidebars, taskbar
val WinDarkSurfaceVariant = Color(0xFF323232)  // Input pills, search bar, chips, secondary containers
val WinDarkSurfaceHover = Color(0xFF3A3A3A)    // Hover states, active pills, highest container
val WinDarkBorder = Color(0xFF3E3E3E)          // Subtle crisp divider & inactive window border
val WinDarkBorderActive = Color(0xFF525252)    // Active window border rim
val WinDarkTextPrimary = Color(0xFFFFFFFF)     // Pure white primary text for living-room TV legibility
val WinDarkTextSecondary = Color(0xFFB8B8B8)   // Clean neutral silver secondary labels

// Clean Neutral Light Palette
val WinLightCanvas = Color(0xFFECECEC)
val WinLightSurface = Color(0xFFF6F6F6)
val WinLightSurfaceElevated = Color(0xFFFFFFFF)
val WinLightSurfaceVariant = Color(0xFFE6E6E6)
val WinLightBorder = Color(0xFFD0D0D0)
val WinLightTextPrimary = Color(0xFF141414)
val WinLightTextSecondary = Color(0xFF5C5C5C)

// Selectable Accent Colors (balanced for crisp pure-white text contrast)
val AccentBlue = Color(0xFF1E7AE8)
val AccentCyan = Color(0xFF0099B8)
val AccentIndigo = Color(0xFF5663E6)
val AccentEmerald = Color(0xFF12A36A)
val AccentAmber = Color(0xFFD97706)
val AccentRose = Color(0xFFE11D48)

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

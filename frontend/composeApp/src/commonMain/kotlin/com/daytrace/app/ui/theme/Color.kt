package com.daytrace.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Values mirror docs/DESIGN_SYSTEM.md "Tokens". Update both together.

internal object LightPalette {
    val background = Color(0xFFFAF8F5)
    val surface = Color(0xFFFFFFFF)
    val textPrimary = Color(0xFF2B2B2B)
    val textSecondary = Color(0xFF6F6F6F)
    val accent = Color(0xFF5E806A)
    val accentContainer = Color(0xFFE3ECE5)
    val divider = Color(0xFFE8E6E2)
    val outline = Color(0xFFC4C1BA)
    val overdue = Color(0xFFB4534B)
    val priorityHigh = Color(0xFFB8732F)
    val deviceCalendar = Color(0xFF6B7F99)
}

internal object DarkPalette {
    val background = Color(0xFF161816)
    val surface = Color(0xFF1F2220)
    val textPrimary = Color(0xFFE9E7E3)
    val textSecondary = Color(0xFFA3A29E)
    val accent = Color(0xFF9DBFA7)
    val accentContainer = Color(0xFF2D3A31)
    val divider = Color(0xFF2E312F)
    val outline = Color(0xFF4F534F)
    val overdue = Color(0xFFE08A82)
    val priorityHigh = Color(0xFFE0A266)
    val deviceCalendar = Color(0xFF9AAFC8)
}

/** State colors that Material 3's ColorScheme has no slot for. */
@Immutable
data class DaytraceStateColors(
    val overdue: Color,
    val priorityHigh: Color,
    val deviceCalendar: Color,
    val divider: Color,
)

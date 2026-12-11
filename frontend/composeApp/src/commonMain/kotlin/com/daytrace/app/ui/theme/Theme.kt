package com.daytrace.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LightColorScheme = lightColorScheme(
    primary = LightPalette.accent,
    onPrimary = LightPalette.surface,
    primaryContainer = LightPalette.accentContainer,
    onPrimaryContainer = LightPalette.textPrimary,
    secondaryContainer = LightPalette.accentContainer,
    onSecondaryContainer = LightPalette.textPrimary,
    background = LightPalette.background,
    onBackground = LightPalette.textPrimary,
    surface = LightPalette.background,
    onSurface = LightPalette.textPrimary,
    surfaceContainer = LightPalette.surface,
    surfaceContainerLow = LightPalette.surface,
    onSurfaceVariant = LightPalette.textSecondary,
    outline = LightPalette.outline,
    outlineVariant = LightPalette.divider,
    error = LightPalette.overdue,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPalette.accent,
    onPrimary = DarkPalette.background,
    primaryContainer = DarkPalette.accentContainer,
    onPrimaryContainer = DarkPalette.textPrimary,
    secondaryContainer = DarkPalette.accentContainer,
    onSecondaryContainer = DarkPalette.textPrimary,
    background = DarkPalette.background,
    onBackground = DarkPalette.textPrimary,
    surface = DarkPalette.background,
    onSurface = DarkPalette.textPrimary,
    surfaceContainer = DarkPalette.surface,
    surfaceContainerLow = DarkPalette.surface,
    onSurfaceVariant = DarkPalette.textSecondary,
    outline = DarkPalette.outline,
    outlineVariant = DarkPalette.divider,
    error = DarkPalette.overdue,
)

private val LightStateColors = DaytraceStateColors(
    overdue = LightPalette.overdue,
    priorityHigh = LightPalette.priorityHigh,
    deviceCalendar = LightPalette.deviceCalendar,
    divider = LightPalette.divider,
)

private val DarkStateColors = DaytraceStateColors(
    overdue = DarkPalette.overdue,
    priorityHigh = DarkPalette.priorityHigh,
    deviceCalendar = DarkPalette.deviceCalendar,
    divider = DarkPalette.divider,
)

private val LocalStateColors = staticCompositionLocalOf { LightStateColors }

@Composable
fun DaytraceTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    SystemBarAppearance(darkTheme)
    CompositionLocalProvider(LocalStateColors provides if (darkTheme) DarkStateColors else LightStateColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = DaytraceTypography,
            content = content,
        )
    }
}

object DaytraceTheme {
    val stateColors: DaytraceStateColors
        @Composable
        @ReadOnlyComposable
        get() = LocalStateColors.current
}

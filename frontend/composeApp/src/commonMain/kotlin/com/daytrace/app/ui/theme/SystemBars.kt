package com.daytrace.app.ui.theme

import androidx.compose.runtime.Composable

/**
 * Makes status/navigation bar icons follow the app's own theme choice (PLAN.md D26) rather than the
 * system setting, so they stay readable in dark mode.
 */
@Composable
expect fun SystemBarAppearance(darkTheme: Boolean)

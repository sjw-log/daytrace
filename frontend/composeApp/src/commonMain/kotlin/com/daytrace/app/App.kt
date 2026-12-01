package com.daytrace.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daytrace.app.data.settings.ThemeMode
import com.daytrace.app.navigation.DaytraceNavHost
import com.daytrace.app.ui.theme.DaytraceTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    val appViewModel = koinViewModel<AppViewModel>()
    val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()

    DaytraceTheme(darkTheme = themeMode == ThemeMode.DARK) {
        DaytraceNavHost()
    }
}

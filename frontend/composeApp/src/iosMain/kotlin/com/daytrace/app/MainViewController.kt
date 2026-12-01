package com.daytrace.app

import androidx.compose.ui.window.ComposeUIViewController
import com.daytrace.app.di.initKoin

/** Entry point called from the Swift app in `iosApp/` (created on macOS). */
fun MainViewController() = ComposeUIViewController(configure = { initKoin() }) { App() }

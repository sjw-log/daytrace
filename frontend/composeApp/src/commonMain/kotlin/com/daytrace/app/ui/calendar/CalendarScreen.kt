package com.daytrace.app.ui.calendar

import androidx.compose.runtime.Composable
import com.daytrace.app.ui.components.EmptyState
import com.daytrace.app.ui.components.ScreenScaffold

@Composable
fun CalendarScreen() {
    ScreenScaffold(title = "캘린더") {
        EmptyState("등록된 일정이 없어요")
    }
}

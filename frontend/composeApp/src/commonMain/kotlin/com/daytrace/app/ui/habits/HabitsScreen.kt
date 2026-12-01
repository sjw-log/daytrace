package com.daytrace.app.ui.habits

import androidx.compose.runtime.Composable
import com.daytrace.app.ui.components.EmptyState
import com.daytrace.app.ui.components.ScreenScaffold

@Composable
fun HabitsScreen() {
    ScreenScaffold(title = "습관") {
        EmptyState("만든 습관이 아직 없어요")
    }
}

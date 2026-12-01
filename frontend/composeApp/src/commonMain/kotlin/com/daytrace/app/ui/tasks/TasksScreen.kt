package com.daytrace.app.ui.tasks

import androidx.compose.runtime.Composable
import com.daytrace.app.ui.components.EmptyState
import com.daytrace.app.ui.components.ScreenScaffold

@Composable
fun TasksScreen() {
    ScreenScaffold(title = "할 일") {
        EmptyState("할 일이 아직 없어요")
    }
}

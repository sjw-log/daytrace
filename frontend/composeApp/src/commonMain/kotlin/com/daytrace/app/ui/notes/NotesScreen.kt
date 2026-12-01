package com.daytrace.app.ui.notes

import androidx.compose.runtime.Composable
import com.daytrace.app.ui.components.EmptyState
import com.daytrace.app.ui.components.ScreenScaffold

@Composable
fun NotesScreen() {
    ScreenScaffold(title = "메모") {
        EmptyState("작성한 메모가 아직 없어요")
    }
}

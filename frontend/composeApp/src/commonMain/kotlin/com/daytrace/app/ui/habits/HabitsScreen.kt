package com.daytrace.app.ui.habits

import androidx.compose.runtime.Composable
import com.daytrace.app.ui.components.PlaceholderTab
import com.daytrace.app.ui.quickadd.QuickAddDefaults
import com.daytrace.app.ui.quickadd.QuickAddType

/** Habits arrive in Phase 3 (which also adds a "습관" type to quick add). */
@Composable
fun HabitsScreen(onOpenNote: (noteId: String?) -> Unit) {
    PlaceholderTab(
        title = "습관",
        emptyMessage = "습관 기능은 준비 중이에요",
        quickAddDefaults = { QuickAddDefaults(QuickAddType.TASK, date = null) },
        onOpenNote = onOpenNote,
    )
}

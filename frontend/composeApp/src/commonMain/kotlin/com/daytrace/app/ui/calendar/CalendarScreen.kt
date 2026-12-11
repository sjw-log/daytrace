package com.daytrace.app.ui.calendar

import androidx.compose.runtime.Composable
import com.daytrace.app.ui.components.PlaceholderTab
import com.daytrace.app.ui.quickadd.QuickAddDefaults
import com.daytrace.app.ui.quickadd.QuickAddType

/** The calendar views arrive in Phase 3; for now the tab offers quick add with "일정" selected. */
@Composable
fun CalendarScreen(onOpenNote: (noteId: String?) -> Unit) {
    PlaceholderTab(
        title = "캘린더",
        emptyMessage = "캘린더 화면은 준비 중이에요\n+ 버튼으로 일정을 추가할 수 있어요",
        // Date null: switching to 일정 fills in today (QuickAddForm.withType).
        quickAddDefaults = { QuickAddDefaults(QuickAddType.EVENT, date = null) },
        onOpenNote = onOpenNote,
    )
}

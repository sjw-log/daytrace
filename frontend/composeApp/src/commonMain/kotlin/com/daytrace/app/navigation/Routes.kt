package com.daytrace.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable data object TodayRoute
@Serializable data object CalendarRoute
@Serializable data object TasksRoute
@Serializable data object HabitsRoute
@Serializable data object NotesRoute
@Serializable data object SettingsRoute

/** Full-screen note editor; `noteId == null` creates a new note. */
@Serializable data class NoteEditorRoute(val noteId: String? = null)

/** Bottom navigation tabs, in display order (PLAN.md §1.1). */
enum class TopLevelDestination(
    val route: Any,
    val label: String,
    val icon: ImageVector,
) {
    TODAY(TodayRoute, "오늘", Icons.Outlined.WbSunny),
    CALENDAR(CalendarRoute, "캘린더", Icons.Outlined.CalendarMonth),
    TASKS(TasksRoute, "할 일", Icons.Outlined.CheckCircle),
    HABITS(HabitsRoute, "습관", Icons.Outlined.LocalFireDepartment),
    NOTES(NotesRoute, "메모", Icons.Outlined.StickyNote2),
}

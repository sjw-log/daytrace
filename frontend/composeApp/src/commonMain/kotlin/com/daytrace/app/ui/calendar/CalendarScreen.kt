package com.daytrace.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.Note
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.today.TodayOverview
import com.daytrace.app.ui.components.NoteRow
import com.daytrace.app.ui.components.ScreenScaffold
import com.daytrace.app.ui.components.SectionHeader
import com.daytrace.app.ui.components.TaskRow
import com.daytrace.app.ui.components.dayTimeline
import com.daytrace.app.ui.components.sectionPlaceholder
import com.daytrace.app.ui.events.EventEditorSheet
import com.daytrace.app.ui.formatKoreanDate
import com.daytrace.app.ui.quickadd.QuickAddButton
import com.daytrace.app.ui.quickadd.QuickAddDefaults
import com.daytrace.app.ui.quickadd.QuickAddType
import com.daytrace.app.ui.tasks.TaskEditorSheet
import com.daytrace.app.ui.theme.DaytraceTheme
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel

/** Which editor sheet is open for an existing item (new items come from the shared quick add). */
private sealed interface EditorTarget {
    data class ForTask(val task: Task) : EditorTarget
    data class ForEvent(val event: Event) : EditorTarget
}

/** Calendar tab: month grid with the selected date's list, or week / day hour grids (PLAN.md D20, D36, D37). */
@Composable
fun CalendarScreen(
    onOpenNote: (noteId: String?) -> Unit,
    deletedNoteId: String?,
    onDeletedNoteShown: () -> Unit,
    viewModel: CalendarViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }

    LaunchedEffect(deletedNoteId) {
        val id = deletedNoteId ?: return@LaunchedEffect
        onDeletedNoteShown()
        val result = snackbarHostState.showSnackbar("메모를 삭제했어요", "실행 취소", duration = SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) viewModel.restoreNote(id)
    }

    LaunchedEffect(viewModel) {
        viewModel.deletedItems.collect { item ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar("삭제했어요", "실행 취소", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(item)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            QuickAddButton(
                // New items land on the selected date (D33: the calendar defaults to an event).
                defaults = { QuickAddDefaults(QuickAddType.EVENT, viewModel.selectedDate()) },
                onSaved = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
                onOpenNote = onOpenNote,
            )
        },
    ) { innerPadding ->
        val month = uiState.month
        ScreenScaffold(
            title = month?.let { "${it.monthNumber}월" } ?: "캘린더",
            subtitle = month?.let { "${it.year}년" },
            modifier = Modifier.padding(innerPadding),
            trailingAction = {
                val unit = when (uiState.mode) {
                    CalendarMode.MONTH -> "달"
                    CalendarMode.WEEK -> "주"
                    CalendarMode.DAY -> "날"
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = viewModel::showPrevious) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "이전 $unit")
                    }
                    TextButton(onClick = viewModel::showToday) { Text("오늘") }
                    IconButton(onClick = viewModel::showNext) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "다음 $unit")
                    }
                }
            },
        ) {
            val today = uiState.today
            val selected = uiState.selectedDate
            if (uiState.isLoading || today == null || selected == null) return@ScreenScaffold
            val openTask: (Task) -> Unit = { editorTarget = EditorTarget.ForTask(it) }
            val openEvent: (Event) -> Unit = { editorTarget = EditorTarget.ForEvent(it) }
            ModeSwitch(selected = uiState.mode, onSelect = viewModel::setMode)
            when (uiState.mode) {
                CalendarMode.MONTH -> {
                    MonthGrid(days = uiState.days, today = today, selected = selected, onSelect = viewModel::select)
                    HorizontalDivider(color = DaytraceTheme.stateColors.divider, modifier = Modifier.padding(top = 8.dp))
                    DayList(
                        day = uiState.day,
                        date = selected,
                        today = today,
                        onOpenTask = openTask,
                        onOpenEvent = openEvent,
                        onOpenNote = { onOpenNote(it.id) },
                        onToggleCompleted = viewModel::toggleCompleted,
                    )
                }
                CalendarMode.WEEK -> WeekView(
                    week = uiState.week,
                    today = today,
                    selected = selected,
                    nowMinute = remember(today) { viewModel.nowMinuteOfDay() },
                    onOpenDay = viewModel::openDay,
                    onOpenTask = openTask,
                    onOpenEvent = openEvent,
                )
                CalendarMode.DAY -> DayView(
                    date = selected,
                    day = uiState.day,
                    today = today,
                    nowMinute = remember(today) { viewModel.nowMinuteOfDay() },
                    onOpenTask = openTask,
                    onOpenEvent = openEvent,
                    onMove = viewModel::moveEntry,
                )
            }
        }
    }

    val today = uiState.today ?: return
    when (val target = editorTarget) {
        is EditorTarget.ForTask -> TaskEditorSheet(
            task = target.task,
            defaultDate = viewModel.selectedDate(),
            today = today,
            onSave = { input -> viewModel.saveTask(target.task.id, input) },
            onDelete = { viewModel.deleteTask(target.task) },
            onDismiss = { editorTarget = null },
        )
        is EditorTarget.ForEvent -> EventEditorSheet(
            event = target.event,
            defaultDate = viewModel.selectedDate(),
            defaultStartTime = remember(target) { viewModel.defaultEventStartTime() },
            today = today,
            onSave = { input -> viewModel.saveEvent(target.event.id, input) },
            onDelete = { viewModel.deleteEvent(target.event) },
            onDismiss = { editorTarget = null },
        )
        null -> Unit
    }
}

private val WeekdayLabels = listOf("일", "월", "화", "수", "목", "금", "토")

/** Six Sunday-first weeks; each cell shows the day and how many tasks and events it has. */
@Composable
private fun MonthGrid(days: List<CalendarDay>, today: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            WeekdayLabels.forEachIndexed { index, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    // Sunday in the overdue tone, like a paper planner's red Sunday.
                    color = if (index == 0) DaytraceTheme.stateColors.overdue else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        days.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    DayCell(
                        day = day,
                        isToday = day.date == today,
                        isSelected = day.date == selected,
                        onClick = { onSelect(day.date) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Selected = filled accent circle; today (when not selected) = accent ring; other months are faded. */
@Composable
private fun DayCell(day: CalendarDay, isToday: Boolean, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val faded = colors.onSurfaceVariant.copy(alpha = 0.45f)
    Column(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (isSelected) colors.primary else Color.Transparent)
                .then(if (isToday && !isSelected) Modifier.border(1.5.dp, colors.primary, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || isSelected) FontWeight.SemiBold else null,
                color = when {
                    isSelected -> colors.onPrimary
                    isToday -> colors.primary
                    day.inMonth -> colors.onSurface
                    else -> faded
                },
            )
        }
        Text(
            text = if (day.itemCount > 0) day.itemCount.toString() else "",
            style = MaterialTheme.typography.labelSmall,
            color = if (day.inMonth) colors.primary else faded,
        )
    }
}

/** The selected date's items, laid out like the Today tab (timeline, then untimed tasks, then notes). */
@Composable
private fun DayList(
    day: TodayOverview,
    date: LocalDate,
    today: LocalDate,
    onOpenTask: (Task) -> Unit,
    onOpenEvent: (Event) -> Unit,
    onOpenNote: (Note) -> Unit,
    onToggleCompleted: (Task) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
        item(key = "date") {
            Text(
                text = formatKoreanDate(date),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
        }
        if (day.isEmpty) {
            sectionPlaceholder("empty", "이 날은 비어 있어요. + 버튼으로 추가해 보세요")
            return@LazyColumn
        }
        val timeline = day.timeline
        if (timeline.isNotEmpty()) {
            item(key = "timeline-header") { SectionHeader("시간표", count = timeline.size) }
            dayTimeline(
                timeline = timeline,
                today = today,
                date = date,
                onOpenTask = onOpenTask,
                onOpenEvent = onOpenEvent,
                onToggleCompleted = onToggleCompleted,
            )
        }
        val untimed = day.untimedTasks
        if (untimed.isNotEmpty()) {
            item(key = "tasks-header") { SectionHeader("할 일", count = untimed.size) }
            items(untimed, key = { "task-${it.id}" }) { task ->
                TaskRow(
                    task = task,
                    today = today,
                    isDragging = false,
                    onToggleCompleted = { onToggleCompleted(task) },
                    onClick = { onOpenTask(task) },
                    listDate = date,
                )
            }
        }
        if (day.notes.isNotEmpty()) {
            item(key = "notes-header") { SectionHeader("메모", count = day.notes.size) }
            items(day.notes, key = { "note-${it.id}" }) { note ->
                NoteRow(note = note, today = today, onClick = { onOpenNote(note) })
            }
        }
    }
}

/** 월 / 주 / 일 switch under the header (D37). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeSwitch(selected: CalendarMode, onSelect: (CalendarMode) -> Unit) {
    val modes = CalendarMode.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = selected == mode,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                icon = {},
            ) {
                Text(
                    when (mode) {
                        CalendarMode.MONTH -> "월"
                        CalendarMode.WEEK -> "주"
                        CalendarMode.DAY -> "일"
                    },
                )
            }
        }
    }
}

package com.daytrace.app.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.Note
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.task.isReorderable
import com.daytrace.app.domain.today.TimelineEntry
import com.daytrace.app.domain.today.TodayOverview
import com.daytrace.app.ui.components.DaytraceDatePickerDialog
import com.daytrace.app.ui.components.EmptyState
import com.daytrace.app.ui.components.EventRow
import com.daytrace.app.ui.components.NoteRow
import com.daytrace.app.ui.components.OverdueActions
import com.daytrace.app.ui.components.ScreenScaffold
import com.daytrace.app.ui.components.SectionHeader
import com.daytrace.app.ui.components.TaskRow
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
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Which editor sheet is open for an existing item (new items come from the shared quick add). */
private sealed interface EditorTarget {
    data class ForTask(val task: Task?) : EditorTarget
    data class ForEvent(val event: Event?) : EditorTarget
}

@Composable
fun TodayScreen(
    onOpenSettings: () -> Unit,
    onOpenNote: (noteId: String?) -> Unit,
    deletedNoteId: String?,
    onDeletedNoteShown: () -> Unit,
    viewModel: TodayViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }
    var rescheduleTarget by remember { mutableStateOf<Task?>(null) }

    LaunchedEffect(deletedNoteId) {
        val id = deletedNoteId ?: return@LaunchedEffect
        onDeletedNoteShown()
        val result = snackbarHostState.showSnackbar("메모를 삭제했어요", "실행 취소", duration = SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) viewModel.restoreNote(id)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "삭제했어요",
                actionLabel = "실행 취소",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(event)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            QuickAddButton(
                defaults = { QuickAddDefaults(QuickAddType.TASK, viewModel.today()) },
                onSaved = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
                onOpenNote = onOpenNote,
            )
        },
    ) { innerPadding ->
        val today = uiState.today
        val overview = uiState.overview
        ScreenScaffold(
            title = "오늘",
            subtitle = today?.let { date ->
                // Progress lives in the date line; the bar only appears once something is done (D35).
                val progress = if (overview.totalCount > 0) " · 할 일 ${overview.completedCount}/${overview.totalCount} 완료" else ""
                formatKoreanDate(date) + progress
            },
            modifier = Modifier.padding(innerPadding),
            trailingAction = {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "설정")
                }
            },
            belowTitle = if (overview.completedCount > 0) {
                { ProgressBar(overview.completedCount.toFloat() / overview.totalCount) }
            } else {
                null
            },
        ) {
            when {
                uiState.isLoading || today == null -> Unit
                uiState.overview.isEmpty -> EmptyState("오늘 일정과 할 일이 아직 없어요\n+ 버튼으로 추가해 보세요")
                else -> TodayContent(
                    overview = uiState.overview,
                    today = today,
                    onOpenTask = { editorTarget = EditorTarget.ForTask(it) },
                    onOpenEvent = { editorTarget = EditorTarget.ForEvent(it) },
                    onOpenNote = { onOpenNote(it.id) },
                    onToggleCompleted = viewModel::toggleCompleted,
                    onMoveToToday = { viewModel.moveToToday(it.id) },
                    onChangeDate = { rescheduleTarget = it },
                    onMoved = viewModel::moveTask,
                )
            }
        }
    }

    val today = uiState.today ?: return
    when (val target = editorTarget) {
        is EditorTarget.ForTask -> TaskEditorSheet(
            task = target.task,
            defaultDate = today,
            today = today,
            onSave = { input -> viewModel.saveTask(target.task?.id, input) },
            onDelete = target.task?.let { task -> { viewModel.deleteTask(task.id) } },
            onDismiss = { editorTarget = null },
        )
        is EditorTarget.ForEvent -> EventEditorSheet(
            event = target.event,
            defaultDate = today,
            defaultStartTime = remember(target) { viewModel.defaultEventStartTime() },
            today = today,
            onSave = { input -> viewModel.saveEvent(target.event?.id, input) },
            onDelete = target.event?.let { event -> { viewModel.deleteEvent(event.id) } },
            onDismiss = { editorTarget = null },
        )
        null -> Unit
    }

    rescheduleTarget?.let { task ->
        DaytraceDatePickerDialog(
            initialDate = today,
            onConfirm = { date ->
                viewModel.reschedule(task.id, date)
                rescheduleTarget = null
            },
            onDismiss = { rescheduleTarget = null },
        )
    }
}


@Composable
private fun TodayContent(
    overview: TodayOverview,
    today: LocalDate,
    onOpenTask: (Task) -> Unit,
    onOpenEvent: (Event) -> Unit,
    onOpenNote: (Note) -> Unit,
    onToggleCompleted: (Task) -> Unit,
    onMoveToToday: (Task) -> Unit,
    onChangeDate: (Task) -> Unit,
    onMoved: (taskId: String, previousId: String?, nextId: String?) -> Unit,
) {
    var overdueExpanded by remember { mutableStateOf(true) }
    // Local copy of the untimed tasks so rows can move under the finger; reset when the database emits.
    var untimedTasks by remember(overview.untimedTasks) { mutableStateOf(overview.untimedTasks) }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        // Only untimed task rows are reorderable, and their keys are the task ids.
        untimedTasks = untimedTasks.toMutableList().apply {
            val fromIndex = indexOfFirst { it.id == from.key }
            val toIndex = indexOfFirst { it.id == to.key }
            if (fromIndex >= 0 && toIndex >= 0) add(toIndex, removeAt(fromIndex))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 88.dp),
    ) {
        // Events and timed tasks share one time column so the day reads as a schedule (D35).
        val timeline = overview.timeline
        item(key = "timeline-header") { SectionHeader("시간표", count = timeline.size.takeIf { it > 0 }) }
        if (timeline.isEmpty()) {
            sectionPlaceholder("timeline-empty", "시간이 정해진 일정이나 할 일이 없어요")
        } else {
            items(timeline, key = { entry ->
                when (entry) {
                    is TimelineEntry.EventEntry -> "event-${entry.event.id}"
                    is TimelineEntry.TaskEntry -> "timed-${entry.task.id}"
                }
            }) { entry ->
                when (entry) {
                    is TimelineEntry.EventEntry -> EventRow(event = entry.event, onClick = { onOpenEvent(entry.event) })
                    is TimelineEntry.TaskEntry -> TaskRow(
                        task = entry.task,
                        today = today,
                        isDragging = false,
                        onToggleCompleted = { onToggleCompleted(entry.task) },
                        onClick = { onOpenTask(entry.task) },
                        listDate = today,
                        showTimeColumn = true,
                    )
                }
            }
        }

        if (overview.overdueTasks.isNotEmpty()) {
            item(key = "overdue-header") {
                SectionHeader(
                    title = "밀린 할 일",
                    count = overview.overdueTasks.size,
                    color = DaytraceTheme.stateColors.overdue,
                    expanded = overdueExpanded,
                    onToggle = { overdueExpanded = !overdueExpanded },
                )
            }
            if (overdueExpanded) {
                items(overview.overdueTasks, key = { "overdue-${it.id}" }) { task ->
                    TaskRow(
                        task = task,
                        today = today,
                        isDragging = false,
                        onToggleCompleted = { onToggleCompleted(task) },
                        onClick = { onOpenTask(task) },
                        footer = { OverdueActions(onMoveToToday = { onMoveToToday(task) }, onChangeDate = { onChangeDate(task) }) },
                    )
                }
            }
        }

        item(key = "tasks-header") { SectionHeader("할 일", count = untimedTasks.size.takeIf { it > 0 }) }
        if (untimedTasks.isEmpty()) {
            sectionPlaceholder("tasks-empty", "시간을 정하지 않은 오늘 할 일이 없어요")
        } else {
            items(untimedTasks, key = { it.id }) { task ->
                val draggable = task.isReorderable
                ReorderableItem(reorderState, key = task.id, enabled = draggable) { isDragging ->
                    TaskRow(
                        task = task,
                        today = today,
                        isDragging = isDragging,
                        onToggleCompleted = { onToggleCompleted(task) },
                        onClick = { onOpenTask(task) },
                        listDate = today,
                        dragHandleModifier = if (draggable) {
                            Modifier.longPressDraggableHandle(
                                onDragStopped = {
                                    val order = untimedTasks.filter { it.isReorderable }
                                    val index = order.indexOfFirst { it.id == task.id }
                                    onMoved(task.id, order.getOrNull(index - 1)?.id, order.getOrNull(index + 1)?.id)
                                },
                            )
                        } else {
                            Modifier
                        },
                    )
                }
            }
        }

        if (overview.notes.isNotEmpty()) {
            item(key = "notes-header") { SectionHeader("메모", count = overview.notes.size) }
            items(overview.notes.take(MAX_TODAY_NOTES), key = { "note-${it.id}" }) { note ->
                NoteRow(note = note, today = today, onClick = { onOpenNote(note) })
            }
            if (overview.notes.size > MAX_TODAY_NOTES) {
                sectionPlaceholder("notes-more", "메모 탭에서 ${overview.notes.size - MAX_TODAY_NOTES}개 더 볼 수 있어요")
            }
        }
    }
}

/** PLAN.md §1.2: the Today screen previews at most three of today's notes. */
private const val MAX_TODAY_NOTES = 3

/** Thin, rounded bar under the title; shown only once at least one task is done (D35). */
@Composable
private fun ProgressBar(fraction: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(DaytraceTheme.stateColors.divider),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

/** Empty-section hint: smaller and quieter than the section title above it (D35). */
private fun LazyListScope.sectionPlaceholder(key: String, message: String) {
    item(key = key) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

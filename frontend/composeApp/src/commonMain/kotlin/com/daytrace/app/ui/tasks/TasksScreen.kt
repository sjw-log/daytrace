package com.daytrace.app.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.task.TaskFilter
import com.daytrace.app.domain.task.TaskSort
import com.daytrace.app.domain.task.isReorderable
import com.daytrace.app.ui.components.DaytraceDatePickerDialog
import com.daytrace.app.ui.components.EmptyState
import com.daytrace.app.ui.components.ScreenScaffold
import com.daytrace.app.ui.components.TaskRow
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Which task the editor sheet is open for; `task == null` means a new task. */
private data class EditorTarget(val task: Task?)

@Composable
fun TasksScreen(viewModel: TasksViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }
    var rescheduleTarget by remember { mutableStateOf<Task?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is TasksEvent.TaskDeleted -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = "삭제했어요",
                        actionLabel = "실행 취소",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(event.taskId)
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            // Temporary: replaced by the global quick-add button in Phase 2-5.
            FloatingActionButton(onClick = { editorTarget = EditorTarget(task = null) }) {
                Icon(Icons.Outlined.Add, contentDescription = "할 일 추가")
            }
        },
    ) { innerPadding ->
        ScreenScaffold(
            title = "할 일",
            modifier = Modifier.padding(innerPadding),
            trailingAction = {
                if (uiState.canChangeSort) SortMenu(uiState.sort, viewModel::selectSort)
            },
        ) {
            FilterRow(uiState.filter, viewModel::selectFilter)
            val today = uiState.today
            when {
                uiState.isLoading || today == null -> Unit
                uiState.tasks.isEmpty() -> EmptyState(uiState.filter.emptyMessage())
                else -> TaskList(
                    tasks = uiState.tasks,
                    today = today,
                    canReorder = uiState.canReorder,
                    showOverdueActions = uiState.filter == TaskFilter.OVERDUE,
                    onToggleCompleted = viewModel::toggleCompleted,
                    onOpen = { editorTarget = EditorTarget(it) },
                    onMoveToToday = { viewModel.moveToToday(it.id) },
                    onChangeDate = { rescheduleTarget = it },
                    onMoved = viewModel::moveTask,
                )
            }
        }
    }

    val today = uiState.today
    val target = editorTarget
    if (target != null && today != null) {
        TaskEditorSheet(
            task = target.task,
            defaultDate = if (target.task == null) viewModel.defaultDateForNewTask() else null,
            today = today,
            onSave = { input -> viewModel.saveTask(target.task?.id, input) },
            onDelete = target.task?.let { task -> { viewModel.delete(task.id) } },
            onDismiss = { editorTarget = null },
        )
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
private fun TaskList(
    tasks: List<Task>,
    today: LocalDate,
    canReorder: Boolean,
    showOverdueActions: Boolean,
    onToggleCompleted: (Task) -> Unit,
    onOpen: (Task) -> Unit,
    onMoveToToday: (Task) -> Unit,
    onChangeDate: (Task) -> Unit,
    onMoved: (taskId: String, previousId: String?, nextId: String?) -> Unit,
) {
    // Local copy so the list can move under the finger; reset whenever the database emits.
    var items by remember(tasks) { mutableStateOf(tasks) }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        items = items.toMutableList().apply { add(to.index, removeAt(from.index)) }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 88.dp),
    ) {
        items(items, key = { it.id }) { task ->
            val draggable = canReorder && task.isReorderable
            ReorderableItem(reorderState, key = task.id, enabled = draggable) { isDragging ->
                TaskRow(
                    task = task,
                    today = today,
                    isDragging = isDragging,
                    onToggleCompleted = { onToggleCompleted(task) },
                    onClick = { onOpen(task) },
                    dragHandleModifier = if (draggable) {
                        Modifier.longPressDraggableHandle(
                            onDragStopped = {
                                val order = items.filter { it.isReorderable }
                                val index = order.indexOfFirst { it.id == task.id }
                                onMoved(task.id, order.getOrNull(index - 1)?.id, order.getOrNull(index + 1)?.id)
                            },
                        )
                    } else {
                        Modifier
                    },
                    footer = if (showOverdueActions) {
                        { OverdueActions(onMoveToToday = { onMoveToToday(task) }, onChangeDate = { onChangeDate(task) }) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

/** `오늘로` / `날짜 변경`; completing is the checkbox or a swipe (PLAN.md §1.2). */
@Composable
private fun OverdueActions(onMoveToToday: () -> Unit, onChangeDate: () -> Unit) {
    Row(modifier = Modifier.padding(start = 40.dp, bottom = 4.dp)) {
        TextButton(onClick = onMoveToToday) { Text("오늘로") }
        TextButton(onClick = onChangeDate) { Text("날짜 변경") }
    }
}

@Composable
private fun FilterRow(selected: TaskFilter, onSelect: (TaskFilter) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        filterDisplayOrder.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = { Text(filter.label()) },
            )
        }
    }
}

@Composable
private fun SortMenu(selected: TaskSort, onSelect: (TaskSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Outlined.SwapVert, contentDescription = "정렬")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TaskSort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = { Text(sort.label()) },
                    onClick = {
                        onSelect(sort)
                        expanded = false
                    },
                    trailingIcon = if (sort == selected) {
                        { Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

private val filterDisplayOrder =
    listOf(TaskFilter.TODAY, TaskFilter.INBOX, TaskFilter.UPCOMING, TaskFilter.OVERDUE, TaskFilter.DONE)

private fun TaskFilter.label(): String = when (this) {
    TaskFilter.INBOX -> "Inbox"
    TaskFilter.TODAY -> "오늘"
    TaskFilter.UPCOMING -> "예정"
    TaskFilter.OVERDUE -> "밀림"
    TaskFilter.DONE -> "완료"
}

private fun TaskFilter.emptyMessage(): String = when (this) {
    TaskFilter.INBOX -> "Inbox가 비어 있어요\n날짜 없이 적어 둔 할 일이 여기에 모여요"
    TaskFilter.TODAY -> "오늘 할 일이 아직 없어요"
    TaskFilter.UPCOMING -> "예정된 할 일이 없어요"
    TaskFilter.OVERDUE -> "밀린 할 일이 없어요"
    TaskFilter.DONE -> "완료한 할 일이 아직 없어요"
}

private fun TaskSort.label(): String = when (this) {
    TaskSort.MANUAL -> "직접 정렬"
    TaskSort.DATE -> "날짜순"
    TaskSort.PRIORITY -> "우선순위순"
}

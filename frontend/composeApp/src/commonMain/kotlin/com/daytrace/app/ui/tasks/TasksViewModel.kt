package com.daytrace.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.task.SortOrder
import com.daytrace.app.domain.task.TaskFilter
import com.daytrace.app.domain.task.TaskSort
import com.daytrace.app.domain.task.TaskValidationError
import com.daytrace.app.domain.task.buildTaskList
import com.daytrace.app.domain.task.defaultSort
import com.daytrace.app.domain.task.validateTaskInput
import com.daytrace.app.domain.time.CurrentDateProvider
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class TasksUiState(
    val isLoading: Boolean = true,
    val filter: TaskFilter = TaskFilter.TODAY,
    val sort: TaskSort = TaskFilter.TODAY.defaultSort(),
    val today: LocalDate? = null,
    val tasks: List<Task> = emptyList(),
) {
    /** Dragging only makes sense where the user's own order is what's shown. */
    val canReorder: Boolean
        get() = sort == TaskSort.MANUAL && (filter == TaskFilter.TODAY || filter == TaskFilter.INBOX)

    val canChangeSort: Boolean get() = filter != TaskFilter.DONE
}

sealed interface TasksEvent {
    data class TaskDeleted(val taskId: String) : TasksEvent
}

class TasksViewModel(
    private val taskRepository: TaskRepository,
    private val currentDateProvider: CurrentDateProvider,
) : ViewModel() {

    private val filter = MutableStateFlow(TaskFilter.TODAY)
    private val sortByFilter = MutableStateFlow<Map<TaskFilter, TaskSort>>(emptyMap())

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.observeTasks(),
        currentDateProvider.currentDate,
        filter,
        sortByFilter,
    ) { tasks, today, filter, sorts ->
        val sort = sorts[filter] ?: filter.defaultSort()
        TasksUiState(
            isLoading = false,
            filter = filter,
            sort = sort,
            today = today,
            tasks = buildTaskList(tasks, filter, sort, today),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    private val eventChannel = Channel<TasksEvent>(Channel.BUFFERED)
    val events: Flow<TasksEvent> = eventChannel.receiveAsFlow()

    fun selectFilter(newFilter: TaskFilter) {
        filter.value = newFilter
    }

    fun selectSort(sort: TaskSort) {
        sortByFilter.value = sortByFilter.value + (filter.value to sort)
    }

    /** New tasks created from the "오늘" list default to today; elsewhere they start undated. */
    fun defaultDateForNewTask(): LocalDate? =
        if (filter.value == TaskFilter.TODAY) currentDateProvider.today() else null

    /** Returns validation errors; saves only when there are none. */
    fun saveTask(editingTaskId: String?, input: TaskInput): Set<TaskValidationError> {
        val errors = validateTaskInput(input)
        if (errors.isEmpty()) {
            viewModelScope.launch {
                if (editingTaskId == null) {
                    taskRepository.addTask(input)
                } else {
                    taskRepository.updateTask(editingTaskId, input)
                }
            }
        }
        return errors
    }

    fun toggleCompleted(task: Task) {
        viewModelScope.launch { taskRepository.setCompleted(task.id, !task.isCompleted) }
    }

    fun moveToToday(taskId: String) {
        viewModelScope.launch { taskRepository.reschedule(taskId, currentDateProvider.today()) }
    }

    fun reschedule(taskId: String, date: LocalDate) {
        viewModelScope.launch { taskRepository.reschedule(taskId, date) }
    }

    fun delete(taskId: String) {
        viewModelScope.launch {
            taskRepository.delete(taskId)
            eventChannel.send(TasksEvent.TaskDeleted(taskId))
        }
    }

    fun undoDelete(taskId: String) {
        viewModelScope.launch { taskRepository.restore(taskId) }
    }

    /** Called after a drag ends with the task's new neighbors among draggable tasks. */
    fun moveTask(taskId: String, previousTaskId: String?, nextTaskId: String?) {
        val tasks = uiState.value.tasks
        val previous = tasks.firstOrNull { it.id == previousTaskId }?.sortOrder
        val next = tasks.firstOrNull { it.id == nextTaskId }?.sortOrder
        viewModelScope.launch {
            taskRepository.setSortOrder(taskId, SortOrder.between(previous, next))
        }
    }
}

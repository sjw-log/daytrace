package com.daytrace.app.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daytrace.app.data.event.EventRepository
import com.daytrace.app.data.note.NoteRepository
import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.event.EventValidationError
import com.daytrace.app.domain.event.defaultEventStartTime
import com.daytrace.app.domain.event.validateEventInput
import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.task.SortOrder
import com.daytrace.app.domain.task.TaskValidationError
import com.daytrace.app.domain.task.validateTaskInput
import com.daytrace.app.domain.time.CurrentDateProvider
import com.daytrace.app.domain.today.TodayOverview
import com.daytrace.app.domain.today.buildTodayOverview
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class TodayUiState(
    val isLoading: Boolean = true,
    val today: LocalDate? = null,
    val overview: TodayOverview = TodayOverview(),
)

sealed interface TodayEvent {
    data class TaskDeleted(val taskId: String) : TodayEvent
    data class EventDeleted(val eventId: String) : TodayEvent
}

class TodayViewModel(
    private val taskRepository: TaskRepository,
    private val eventRepository: EventRepository,
    private val noteRepository: NoteRepository,
    private val currentDateProvider: CurrentDateProvider,
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<TodayUiState> = currentDateProvider.currentDate
        .flatMapLatest { today ->
            combine(
                taskRepository.observeTasks(),
                eventRepository.observeEventsOn(today),
                noteRepository.observeNotes(),
            ) { tasks, events, notes ->
                TodayUiState(isLoading = false, today = today, overview = buildTodayOverview(tasks, events, today, notes))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    private val eventChannel = Channel<TodayEvent>(Channel.BUFFERED)
    val events: Flow<TodayEvent> = eventChannel.receiveAsFlow()

    fun today(): LocalDate = currentDateProvider.today()

    fun defaultEventStartTime(): LocalTime = defaultEventStartTime(currentDateProvider.now())

    /** Returns validation errors; saves only when there are none. */
    fun saveTask(editingTaskId: String?, input: TaskInput): Set<TaskValidationError> {
        val errors = validateTaskInput(input)
        if (errors.isEmpty()) {
            viewModelScope.launch {
                if (editingTaskId == null) taskRepository.addTask(input) else taskRepository.updateTask(editingTaskId, input)
            }
        }
        return errors
    }

    /** Returns validation errors; saves only when there are none. */
    fun saveEvent(editingEventId: String?, input: EventInput): Set<EventValidationError> {
        val errors = validateEventInput(input)
        if (errors.isEmpty()) {
            viewModelScope.launch {
                if (editingEventId == null) eventRepository.addEvent(input) else eventRepository.updateEvent(editingEventId, input)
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

    fun moveTask(taskId: String, previousTaskId: String?, nextTaskId: String?) {
        val sortOrder = SortOrder.forMove(uiState.value.overview.todayTasks, previousTaskId, nextTaskId)
        viewModelScope.launch { taskRepository.setSortOrder(taskId, sortOrder) }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            taskRepository.delete(taskId)
            eventChannel.send(TodayEvent.TaskDeleted(taskId))
        }
    }

    fun deleteEvent(eventId: String) {
        viewModelScope.launch {
            eventRepository.delete(eventId)
            eventChannel.send(TodayEvent.EventDeleted(eventId))
        }
    }

    /** Undo for a note deleted from the note editor opened here. */
    fun restoreNote(noteId: String) {
        viewModelScope.launch { noteRepository.restore(noteId) }
    }

    fun undoDelete(event: TodayEvent) {
        viewModelScope.launch {
            when (event) {
                is TodayEvent.TaskDeleted -> taskRepository.restore(event.taskId)
                is TodayEvent.EventDeleted -> eventRepository.restore(event.eventId)
            }
        }
    }
}

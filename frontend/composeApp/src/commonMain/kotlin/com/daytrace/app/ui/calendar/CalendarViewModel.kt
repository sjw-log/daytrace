package com.daytrace.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daytrace.app.data.event.EventRepository
import com.daytrace.app.data.note.NoteRepository
import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.calendar.countItemsByDate
import com.daytrace.app.domain.calendar.firstOfMonth
import com.daytrace.app.domain.calendar.monthGrid
import com.daytrace.app.domain.event.EventValidationError
import com.daytrace.app.domain.event.defaultEventStartTime
import com.daytrace.app.domain.event.validateEventInput
import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.task.TaskValidationError
import com.daytrace.app.domain.task.validateTaskInput
import com.daytrace.app.domain.time.CurrentDateProvider
import com.daytrace.app.domain.today.TodayOverview
import com.daytrace.app.domain.today.buildTodayOverview
import com.daytrace.app.ui.DeletedItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/** One cell of the month grid. */
data class CalendarDay(val date: LocalDate, val inMonth: Boolean, val itemCount: Int)

data class CalendarUiState(
    val isLoading: Boolean = true,
    val today: LocalDate? = null,
    val selectedDate: LocalDate? = null,
    /** 42 cells, Sunday first (D20). */
    val days: List<CalendarDay> = emptyList(),
    /** What is on the selected date, laid out like the Today tab (no overdue section). */
    val day: TodayOverview = TodayOverview(),
) {
    /** First day of the month on screen. */
    val month: LocalDate? get() = selectedDate?.let(::firstOfMonth)
}

/** Month grid with per-date counts, and the selected date's events, tasks and notes below it (Phase 3-2a). */
class CalendarViewModel(
    private val taskRepository: TaskRepository,
    private val eventRepository: EventRepository,
    private val noteRepository: NoteRepository,
    private val currentDateProvider: CurrentDateProvider,
) : ViewModel() {

    /** Null until the user picks a date: the selection then follows today, also across midnight. */
    private val pickedDate = MutableStateFlow<LocalDate?>(null)

    private val selection = combine(currentDateProvider.currentDate, pickedDate) { today, picked ->
        today to (picked ?: today)
    }

    /** Event occurrences for the whole visible grid; re-queried only when the month changes. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val gridEvents = selection
        .map { (_, selected) -> monthGrid(selected) }
        .distinctUntilChanged()
        .flatMapLatest { grid -> eventRepository.observeEventsBetween(grid.first(), grid.last()).map { grid to it } }

    val uiState: StateFlow<CalendarUiState> = combine(
        selection,
        gridEvents,
        taskRepository.observeTasks(),
        noteRepository.observeNotes(),
    ) { (today, selected), (grid, events), tasks, notes ->
        // Right after a month change the grid's events still belong to the old month: wait for the new ones.
        if (selected !in grid) return@combine null
        val counts = countItemsByDate(tasks, events, grid.first(), grid.last())
        CalendarUiState(
            isLoading = false,
            today = today,
            selectedDate = selected,
            days = grid.map { CalendarDay(it, inMonth = it.monthNumber == selected.monthNumber, itemCount = counts[it] ?: 0) },
            day = buildTodayOverview(tasks, events, selected, notes, includeOverdue = false),
        )
    }
        .filterNotNull()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    private val deletedChannel = Channel<DeletedItem>(Channel.BUFFERED)
    val deletedItems: Flow<DeletedItem> = deletedChannel.receiveAsFlow()

    fun today(): LocalDate = currentDateProvider.today()

    /** The date new items get: the selected one, or today before anything is selected. */
    fun selectedDate(): LocalDate = pickedDate.value ?: currentDateProvider.today()

    fun select(date: LocalDate) {
        pickedDate.value = date
    }

    fun showPreviousMonth() = showMonthOffset(-1)

    fun showNextMonth() = showMonthOffset(1)

    /** Back to today; the selection follows the date again. */
    fun showToday() {
        pickedDate.value = null
    }

    /** Moving months selects today if it is in that month, otherwise the 1st. */
    private fun showMonthOffset(months: Int) {
        val target = firstOfMonth(selectedDate()).plus(months, DateTimeUnit.MONTH)
        val today = currentDateProvider.today()
        pickedDate.value = if (firstOfMonth(today) == target) today else target
    }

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

    /** For a repeating task this toggles only the selected date's occurrence. */
    fun toggleCompleted(task: Task) {
        viewModelScope.launch { taskRepository.toggleCompletion(task) }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            taskRepository.delete(task.id)
            deletedChannel.send(DeletedItem.Task(task.id))
        }
    }

    fun deleteEvent(event: Event) {
        viewModelScope.launch {
            eventRepository.delete(event.id)
            deletedChannel.send(DeletedItem.Event(event.id))
        }
    }

    fun undoDelete(item: DeletedItem) {
        viewModelScope.launch {
            when (item) {
                is DeletedItem.Task -> taskRepository.restore(item.taskId)
                is DeletedItem.Event -> eventRepository.restore(item.eventId)
            }
        }
    }

    /** Undo for a note deleted from the note editor opened here. */
    fun restoreNote(noteId: String) {
        viewModelScope.launch { noteRepository.restore(noteId) }
    }
}

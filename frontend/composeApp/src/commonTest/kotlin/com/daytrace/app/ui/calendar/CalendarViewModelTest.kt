package com.daytrace.app.ui.calendar

import com.daytrace.app.data.event.EventRepository
import com.daytrace.app.data.note.NoteRepository
import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.RecurrenceType
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.time.CurrentDateProvider
import com.daytrace.app.testing.FakeClock
import com.daytrace.app.testing.FakeEventDao
import com.daytrace.app.testing.FakeNoteDao
import com.daytrace.app.testing.FakeTaskDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {
    private val clock = FakeClock(Instant.parse("2026-12-11T03:00:00Z"))
    private val today = LocalDate(2026, 12, 11)
    private val taskRepository = TaskRepository(FakeTaskDao(), clock)
    private val eventRepository = EventRepository(FakeEventDao(), clock)
    private val noteRepository = NoteRepository(FakeNoteDao(), clock)
    private val viewModel by lazy {
        CalendarViewModel(taskRepository, eventRepository, noteRepository, CurrentDateProvider(clock) { TimeZone.UTC })
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun state(selected: LocalDate) = viewModel.uiState.first { !it.isLoading && it.selectedDate == selected }

    @Test
    fun startsOnTodayWithASixWeekGrid() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        val state = state(today)

        assertEquals(42, state.days.size)
        assertEquals(LocalDate(2026, 11, 29), state.days.first().date)
        assertEquals(LocalDate(2026, 12, 1), state.month)
    }

    @Test
    fun gridCountsAndSelectedDayIncludeRepeatingOccurrences() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        val nextWeek = LocalDate(2026, 12, 18)
        taskRepository.addTask(TaskInput("주간 정리", dueDate = today, recurrence = Recurrence(RecurrenceType.WEEKLY)))
        eventRepository.addEvent(EventInput("병원", nextWeek, LocalTime(9, 0)))
        taskRepository.addTask(TaskInput("Inbox 일"))

        viewModel.select(nextWeek)
        val state = state(nextWeek)

        assertEquals(2, state.days.single { it.date == nextWeek }.itemCount)
        assertEquals(1, state.days.single { it.date == today }.itemCount)
        assertEquals(listOf("병원"), state.day.events.map { it.title })
        assertEquals(listOf("주간 정리"), state.day.todayTasks.map { it.title })
        assertTrue(state.day.overdueTasks.isEmpty())
    }

    @Test
    fun completingAnOccurrenceOnAnotherDayLeavesTodayOpen() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        val nextWeek = LocalDate(2026, 12, 18)
        taskRepository.addTask(TaskInput("주간 정리", dueDate = today, recurrence = Recurrence(RecurrenceType.WEEKLY)))

        viewModel.select(nextWeek)
        viewModel.toggleCompleted(state(nextWeek).day.todayTasks.single())

        assertTrue(viewModel.uiState.first { it.day.todayTasks.singleOrNull()?.isCompleted == true }.day.todayTasks.single().isCompleted)
        viewModel.select(today)
        assertEquals(false, state(today).day.todayTasks.single().isCompleted)
    }

    @Test
    fun monthArrowsSelectTheFirstOrTodayAndTodayButtonReturns() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        state(today)

        viewModel.showNextMonth()
        assertEquals(LocalDate(2027, 1, 1), state(LocalDate(2027, 1, 1)).month)

        viewModel.showPreviousMonth()
        state(today)

        viewModel.showPreviousMonth()
        val november = state(LocalDate(2026, 11, 1))
        assertTrue(november.days.single { it.date == LocalDate(2026, 11, 1) }.inMonth)
        assertTrue(!november.days.single { it.date == LocalDate(2026, 12, 1) }.inMonth)

        viewModel.showToday()
        state(today)
    }
}

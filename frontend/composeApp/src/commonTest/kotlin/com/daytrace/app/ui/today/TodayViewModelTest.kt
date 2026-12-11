package com.daytrace.app.ui.today

import com.daytrace.app.data.event.EventRepository
import com.daytrace.app.data.note.NoteRepository
import com.daytrace.app.data.note.NoteSaveResult
import com.daytrace.app.domain.model.NoteDraft
import com.daytrace.app.testing.FakeNoteDao
import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.event.EventValidationError
import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.time.CurrentDateProvider
import com.daytrace.app.ui.DeletedItem
import com.daytrace.app.testing.FakeClock
import com.daytrace.app.testing.FakeEventDao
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
class TodayViewModelTest {
    private val clock = FakeClock(Instant.parse("2026-12-02T14:20:00Z"))
    private val today = LocalDate(2026, 12, 2)
    private val taskRepository = TaskRepository(FakeTaskDao(), clock)
    private val eventRepository = EventRepository(FakeEventDao(), clock)
    private val noteRepository = NoteRepository(FakeNoteDao(), clock)
    private val viewModel by lazy {
        TodayViewModel(taskRepository, eventRepository, noteRepository, CurrentDateProvider(clock) { TimeZone.UTC })
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun overview() = viewModel.uiState.first { !it.isLoading }.overview

    @Test
    fun showsTodaysEventsAndTasksTogether() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        eventRepository.addEvent(EventInput("병원", today, LocalTime(9, 0)))
        taskRepository.addTask(TaskInput("운동", dueDate = today))
        taskRepository.addTask(TaskInput("어제 일", dueDate = LocalDate(2026, 12, 1)))

        val overview = overview()
        assertEquals(listOf("병원"), overview.events.map { it.title })
        assertEquals(listOf("운동"), overview.todayTasks.map { it.title })
        assertEquals(listOf("어제 일"), overview.overdueTasks.map { it.title })
    }

    @Test
    fun savingAnEventWithoutTitleIsRejected() = runTest {
        val errors = viewModel.saveEvent(null, EventInput(" ", today, LocalTime(9, 0)))
        assertEquals(setOf(EventValidationError.BLANK_TITLE), errors)
    }

    @Test
    fun deletedEventCanBeRestored() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        val id = eventRepository.addEvent(EventInput("병원", today, LocalTime(9, 0)))

        viewModel.deleteEvent(id)
        val event = viewModel.events.first()
        assertEquals(DeletedItem.Event(id), event)
        assertTrue(overview().events.isEmpty())

        viewModel.undoDelete(event)
        assertEquals(1, overview().events.size)
    }

    @Test
    fun notesLinkedToTodayAppearAndDeletedNoteCanBeRestored() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        val linked = noteRepository.save(null, NoteDraft(title = "오늘 회의록", linkedDate = today)) as NoteSaveResult.Saved
        noteRepository.save(null, NoteDraft(title = "날짜 없는 메모"))

        assertEquals(listOf("오늘 회의록"), overview().notes.map { it.title })

        noteRepository.delete(linked.noteId)
        assertTrue(overview().notes.isEmpty())
        viewModel.restoreNote(linked.noteId)
        assertEquals(1, overview().notes.size)
    }

    @Test
    fun newEventsDefaultToTheNextHour() {
        assertEquals(LocalTime(15, 0), viewModel.defaultEventStartTime())
    }
}

package com.daytrace.app.ui.quickadd

import com.daytrace.app.data.event.EventRepository
import com.daytrace.app.data.note.NoteRepository
import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.model.Priority
import com.daytrace.app.domain.time.CurrentDateProvider
import com.daytrace.app.testing.FakeClock
import com.daytrace.app.testing.FakeEventDao
import com.daytrace.app.testing.FakeNoteDao
import com.daytrace.app.testing.FakeTaskDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class QuickAddTest {
    // 14:20 UTC on 2026-12-11 -> next full hour 15:00
    private val clock = FakeClock(Instant.parse("2026-12-11T14:20:00Z"))
    private val today = LocalDate(2026, 12, 11)
    private val tasks = TaskRepository(FakeTaskDao(), clock)
    private val events = EventRepository(FakeEventDao(), clock)
    private val notes = NoteRepository(FakeNoteDao(), clock)
    private val viewModel by lazy {
        QuickAddViewModel(tasks, events, notes, CurrentDateProvider(clock) { TimeZone.UTC })
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun switchingTypeKeepsTheTitleAndFillsEventTime() {
        val form = QuickAddForm(QuickAddType.TASK, title = "치과")
            .withType(QuickAddType.EVENT, today, LocalTime(15, 0))

        assertEquals("치과", form.title)
        assertEquals(today, form.date)
        assertEquals(LocalTime(15, 0), form.time)
        assertEquals("치과", form.withType(QuickAddType.NOTE, today, LocalTime(15, 0)).title)
    }

    @Test
    fun clearingATaskDateAlsoClearsItsTime() {
        val form = QuickAddForm(QuickAddType.TASK, date = today, time = LocalTime(9, 0)).withDate(null)
        assertNull(form.date)
        assertNull(form.time)
        assertNull(QuickAddForm(QuickAddType.TASK, time = LocalTime(9, 0)).toTaskInput().startTime)
    }

    @Test
    fun tabDefaultsShapeTheNewForm() {
        val event = viewModel.newForm(QuickAddDefaults(QuickAddType.EVENT, date = null))
        assertEquals(today, event.date)
        assertEquals(LocalTime(15, 0), event.time)

        val inboxTask = viewModel.newForm(QuickAddDefaults(QuickAddType.TASK, date = null))
        assertNull(inboxTask.date)
    }

    @Test
    fun taskWithoutDateGoesToInbox() = runTest {
        val result = viewModel.save(QuickAddForm(QuickAddType.TASK, title = "책 읽기", priority = Priority.HIGH))

        assertEquals(QuickAddResult.Saved("Inbox에 추가했어요"), result)
        val saved = tasks.observeTasks().first().single()
        assertEquals("책 읽기", saved.title)
        assertNull(saved.dueDate)
        assertEquals(Priority.HIGH, saved.priority)
    }

    @Test
    fun todayTaskAndEventAndNoteAreSaved() = runTest {
        assertEquals(
            QuickAddResult.Saved("오늘 할 일에 추가했어요"),
            viewModel.save(QuickAddForm(QuickAddType.TASK, title = "운동", date = today)),
        )
        assertEquals(
            QuickAddResult.Saved("오늘 일정을 추가했어요"),
            viewModel.save(QuickAddForm(QuickAddType.EVENT, title = "병원", date = today, time = LocalTime(9, 0))),
        )
        assertEquals(
            QuickAddResult.Saved("메모를 추가했어요"),
            viewModel.save(QuickAddForm(QuickAddType.NOTE, title = "  아이디어  ")),
        )

        assertEquals(listOf("병원"), events.observeEventsOn(today).first().map { it.title })
        assertEquals(listOf("아이디어"), notes.observeNotes().first().map { it.title })
    }

    @Test
    fun blankTitleIsRejectedForEveryType() = runTest {
        QuickAddType.entries.forEach { type ->
            val form = viewModel.newForm(QuickAddDefaults(type, date = null)).copy(title = "  ")
            val result = assertIs<QuickAddResult.Invalid>(viewModel.save(form))
            assertEquals(setOf(QuickAddError.BLANK_TITLE), result.errors)
        }
        assertTrue(tasks.observeTasks().first().isEmpty())
        assertTrue(notes.observeNotes().first().isEmpty())
    }

    @Test
    fun noteDetailsSavesFirstAndReturnsTheId() = runTest {
        var openedId: String? = null
        viewModel.saveNoteForEditing(QuickAddForm(QuickAddType.NOTE, title = "회의록")) { openedId = it }

        assertEquals(notes.observeNotes().first().single().id, openedId)
    }
}

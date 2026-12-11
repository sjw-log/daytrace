package com.daytrace.app.ui.notes

import com.daytrace.app.ApplicationScope
import com.daytrace.app.data.note.NoteRepository
import com.daytrace.app.data.note.NoteSaveResult
import com.daytrace.app.domain.model.NoteDraft
import com.daytrace.app.domain.time.CurrentDateProvider
import com.daytrace.app.testing.FakeClock
import com.daytrace.app.testing.FakeNoteDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class NoteViewModelsTest {
    private val clock = FakeClock()
    private val dateProvider = CurrentDateProvider(clock) { TimeZone.UTC }
    private val repository = NoteRepository(FakeNoteDao(), clock)
    private var nextItemId = 0

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.editor(noteId: String? = null): NoteEditorViewModel {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        return NoteEditorViewModel(
            args = NoteEditorArgs(noteId),
            noteRepository = repository,
            currentDateProvider = dateProvider,
            applicationScope = ApplicationScope(CoroutineScope(backgroundScope.coroutineContext)),
            newItemId = { "item-${nextItemId++}" },
            autosaveDelay = 500.milliseconds,
        )
    }

    private suspend fun storedTitles() = repository.observeNotes().first().map { it.title }

    @Test
    fun typingSavesAfterAPause() = runTest {
        val editor = editor()
        advanceUntilIdle()

        editor.updateTitle("회의")
        advanceTimeBy(300.milliseconds)
        assertTrue(storedTitles().isEmpty(), "not saved while still typing")

        advanceTimeBy(300.milliseconds)
        assertEquals(listOf("회의"), storedTitles())
    }

    @Test
    fun laterEditsUpdateTheSameNote() = runTest {
        val editor = editor()
        editor.updateTitle("회의")
        advanceUntilIdle()
        editor.updateContent("안건 1")
        advanceUntilIdle()

        val notes = repository.observeNotes().first()
        assertEquals(1, notes.size)
        assertEquals("안건 1", notes.single().content)
    }

    @Test
    fun untouchedNewNoteIsNeverStored() = runTest {
        val editor = editor()
        advanceUntilIdle()
        assertNull(editor.saveNow())
        assertTrue(storedTitles().isEmpty())
    }

    @Test
    fun existingNoteLoadsIntoTheEditor() = runTest {
        val id = (repository.save(null, NoteDraft(title = "장보기", content = "우유")) as NoteSaveResult.Saved).noteId
        val editor = editor(id)
        advanceUntilIdle()

        assertEquals("장보기", editor.uiState.value.draft.title)
        assertNull(editor.saveNow(), "opening without changes writes nothing")
    }

    @Test
    fun checklistLinesAreAddedAfterTheCurrentOneAndFocused() = runTest {
        val editor = editor()
        editor.addChecklistItem()
        editor.updateChecklistText("item-0", "우유")
        editor.addChecklistItem()
        editor.addChecklistItem(afterItemId = "item-0")

        val state = editor.uiState.value
        assertEquals(listOf("item-0", "item-2", "item-1"), state.draft.checklist.map { it.id })
        assertEquals("item-2", state.focusItemId)
    }

    @Test
    fun deleteRemovesTheNoteAndReportsItsId() = runTest {
        val editor = editor()
        editor.updateTitle("임시")
        advanceUntilIdle()

        var deletedId: String? = "unset"
        editor.delete { deletedId = it }
        advanceUntilIdle()

        assertTrue(storedTitles().isEmpty())
        assertTrue(deletedId != null && deletedId != "unset")
    }

    @Test
    fun notesListFiltersBySearchQuery() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        repository.save(null, NoteDraft(title = "SQLD 오답"))
        repository.save(null, NoteDraft(title = "장보기"))
        val viewModel = NotesViewModel(repository, dateProvider)
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.updateQuery("sqld")
        // runCurrent, not advanceUntilIdle: the date flow waits until midnight in a loop.
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals(listOf("SQLD 오답"), state.notes.map { it.title })
        assertTrue(state.hasAnyNotes)
    }
}

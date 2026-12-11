package com.daytrace.app.data.note

import com.daytrace.app.domain.model.ChecklistItem
import com.daytrace.app.domain.model.NoteDraft
import com.daytrace.app.testing.FakeClock
import com.daytrace.app.testing.FakeNoteDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NoteRepositoryTest {
    private val dao = FakeNoteDao()
    private var nextId = 0
    private val repository = NoteRepository(dao, FakeClock()) { "note-${nextId++}" }

    @Test
    fun savesNoteWithChecklistInOrderAndDropsBlankLines() = runTest {
        val draft = NoteDraft(
            title = "장보기",
            linkedDate = LocalDate(2026, 12, 10),
            pinned = true,
            checklist = listOf(ChecklistItem("a", "우유"), ChecklistItem("b", " "), ChecklistItem("c", "계란", checked = true)),
        )

        val result = assertIs<NoteSaveResult.Saved>(repository.save(null, draft))

        val note = assertNotNull(repository.getNote(result.noteId))
        assertEquals("장보기", note.title)
        assertTrue(note.pinned)
        assertEquals(LocalDate(2026, 12, 10), note.linkedDate)
        assertEquals(listOf("우유" to false, "계란" to true), note.checklist.map { it.text to it.checked })
    }

    @Test
    fun emptyNewNoteIsNotStored() = runTest {
        assertEquals(NoteSaveResult.Discarded, repository.save(null, NoteDraft(title = " ")))
        assertTrue(repository.observeNotes().first().isEmpty())
    }

    @Test
    fun removedChecklistLinesAreSoftDeleted() = runTest {
        val items = listOf(ChecklistItem("a", "우유"), ChecklistItem("b", "계란"))
        val id = (repository.save(null, NoteDraft(title = "장보기", checklist = items)) as NoteSaveResult.Saved).noteId

        repository.save(id, NoteDraft(title = "장보기", checklist = items.take(1)))

        assertEquals(listOf("우유"), repository.getNote(id)!!.checklist.map { it.text })
        assertNotNull(dao.allItems.single { it.id == "b" }.deletedAt, "removed line is kept as a tombstone for sync")
    }

    @Test
    fun emptyingAnExistingNoteDeletesIt() = runTest {
        val id = (repository.save(null, NoteDraft(content = "임시")) as NoteSaveResult.Saved).noteId

        assertEquals(NoteSaveResult.Deleted, repository.save(id, NoteDraft()))
        assertNull(repository.getNote(id))
    }

    @Test
    fun deleteIsSoftAndCanBeUndone() = runTest {
        val id = (repository.save(null, NoteDraft(title = "회의")) as NoteSaveResult.Saved).noteId

        repository.delete(id)
        assertTrue(repository.observeNotes().first().isEmpty())

        repository.restore(id)
        assertEquals(listOf("회의"), repository.observeNotes().first().map { it.title })
    }
}

package com.daytrace.app.domain.note

import com.daytrace.app.domain.model.ChecklistItem
import com.daytrace.app.domain.model.NoteDraft
import com.daytrace.app.testing.BASE_INSTANT
import com.daytrace.app.testing.note
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

class NoteRulesTest {
    @Test
    fun draftWithOnlyBlankChecklistLinesIsEmpty() {
        assertTrue(NoteDraft().isEmpty())
        assertTrue(NoteDraft(title = "  ", checklist = listOf(ChecklistItem("a", " "))).isEmpty())
        assertFalse(NoteDraft(content = "장보기").isEmpty())
        assertFalse(NoteDraft(checklist = listOf(ChecklistItem("a", "우유"))).isEmpty())
    }

    @Test
    fun blankChecklistLinesAreDropped() {
        val draft = NoteDraft(checklist = listOf(ChecklistItem("a", "우유"), ChecklistItem("b", "")))
        assertEquals(listOf("a"), draft.withoutBlankChecklistItems().checklist.map { it.id })
    }

    @Test
    fun pinnedFirstThenMostRecentlyEdited() {
        val notes = listOf(
            note("old", updatedAt = BASE_INSTANT),
            note("pinned", pinned = true, updatedAt = BASE_INSTANT - 5.hours),
            note("new", updatedAt = BASE_INSTANT + 1.hours),
        )
        assertEquals(listOf("pinned", "new", "old"), sortNotes(notes).map { it.id })
    }

    @Test
    fun searchMatchesTitleBodyAndChecklistIgnoringCase() {
        val notes = listOf(
            note("title", title = "SQLD 오답"),
            note("body", content = "다음 주에 sqld 시험"),
            note("check", checklist = listOf(ChecklistItem("c", "SQLD 교재 반납"))),
            note("other", title = "장보기"),
        )
        assertEquals(listOf("title", "body", "check"), searchNotes(notes, " sqld ").map { it.id })
        assertEquals(4, searchNotes(notes, "  ").size)
    }

    @Test
    fun untitledNoteUsesFirstBodyLineAndPreviewSkipsIt() {
        val untitled = note("n", content = "\n장보기 목록\n우유\n계란\n빵")
        assertEquals("장보기 목록", untitled.displayTitle)
        assertEquals("우유\n계란", untitled.preview())

        val titled = note("t", title = "회의", content = "안건 1\n안건 2\n안건 3")
        assertEquals("회의", titled.displayTitle)
        assertEquals("안건 1\n안건 2", titled.preview())
    }

    @Test
    fun checklistOnlyNoteUsesFirstItemAsTitle() {
        val checklistOnly = note("c", checklist = listOf(ChecklistItem("a", "우유")))
        assertEquals("우유", checklistOnly.displayTitle)
    }
}

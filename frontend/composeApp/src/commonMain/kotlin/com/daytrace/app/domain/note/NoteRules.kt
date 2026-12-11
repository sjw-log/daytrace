package com.daytrace.app.domain.note

import com.daytrace.app.domain.model.Note
import com.daytrace.app.domain.model.NoteDraft

/** Blank checklist lines are editing leftovers, not content. */
fun NoteDraft.withoutBlankChecklistItems(): NoteDraft =
    copy(checklist = checklist.filter { it.text.isNotBlank() })

/** A note with no title, body or checklist text is never stored. */
fun NoteDraft.isEmpty(): Boolean =
    title.isBlank() && content.isBlank() && checklist.all { it.text.isBlank() }

/** Pinned first, then most recently edited. */
fun sortNotes(notes: List<Note>): List<Note> =
    notes.sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.updatedAt })

/** Case-insensitive match on title, body and checklist lines; a blank query matches everything. */
fun searchNotes(notes: List<Note>, query: String): List<Note> {
    val keyword = query.trim()
    if (keyword.isEmpty()) return notes
    return notes.filter { note ->
        note.title.contains(keyword, ignoreCase = true) ||
            note.content.contains(keyword, ignoreCase = true) ||
            note.checklist.any { it.text.contains(keyword, ignoreCase = true) }
    }
}

/** What to show as the heading when the user left the title empty. */
val Note.displayTitle: String
    get() = title.trim().ifEmpty {
        content.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }
            ?: checklist.firstOrNull()?.text?.trim()
            ?: ""
    }

/** First lines of the body for list previews, skipping the line already used as the title. */
fun Note.preview(maxLines: Int = 2): String {
    val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val body = if (title.isBlank()) lines.drop(1) else lines
    return body.take(maxLines).joinToString("\n")
}

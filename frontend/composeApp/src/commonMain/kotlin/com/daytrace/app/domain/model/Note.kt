package com.daytrace.app.domain.model

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

data class ChecklistItem(
    val id: String,
    val text: String,
    val checked: Boolean = false,
)

/** A free-form text note with an optional checklist (PLAN.md §1.9). */
data class Note(
    val id: String,
    val title: String,
    val content: String,
    val linkedDate: LocalDate?,
    val pinned: Boolean,
    val checklist: List<ChecklistItem>,
    val updatedAt: Instant,
)

/** What the note editor holds while the user types; saved automatically (PLAN.md D30). */
data class NoteDraft(
    val title: String = "",
    val content: String = "",
    val linkedDate: LocalDate? = null,
    val pinned: Boolean = false,
    val checklist: List<ChecklistItem> = emptyList(),
)

fun Note.toDraft() = NoteDraft(
    title = title,
    content = content,
    linkedDate = linkedDate,
    pinned = pinned,
    checklist = checklist,
)

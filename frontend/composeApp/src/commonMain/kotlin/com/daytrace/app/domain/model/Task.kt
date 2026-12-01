package com.daytrace.app.domain.model

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** A to-do item as the app uses it. Sync bookkeeping stays in the data layer. */
data class Task(
    val id: String,
    val title: String,
    val memo: String?,
    val dueDate: LocalDate?,
    val startTime: LocalTime?,
    val endTime: LocalTime?,
    val priority: Priority,
    val sortOrder: Double,
    val completedAt: Instant?,
    val createdAt: Instant,
) {
    val isCompleted: Boolean get() = completedAt != null
}

/** What the user can type into the task editor. */
data class TaskInput(
    val title: String,
    val memo: String? = null,
    val dueDate: LocalDate? = null,
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val priority: Priority = Priority.MEDIUM,
)

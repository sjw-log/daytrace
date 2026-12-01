package com.daytrace.app.testing

import com.daytrace.app.domain.model.Priority
import com.daytrace.app.domain.model.Task
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

val BASE_INSTANT: Instant = Instant.parse("2026-12-01T00:00:00Z")

fun task(
    id: String,
    dueDate: LocalDate? = null,
    startTime: LocalTime? = null,
    priority: Priority = Priority.MEDIUM,
    sortOrder: Double = 0.0,
    completedAt: Instant? = null,
) = Task(
    id = id,
    title = "task $id",
    memo = null,
    dueDate = dueDate,
    startTime = startTime,
    endTime = null,
    priority = priority,
    sortOrder = sortOrder,
    completedAt = completedAt,
    createdAt = BASE_INSTANT,
)

class FakeClock(var now: Instant = BASE_INSTANT) : Clock {
    override fun now(): Instant = now
}

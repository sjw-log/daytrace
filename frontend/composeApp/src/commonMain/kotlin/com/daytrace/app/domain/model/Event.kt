package com.daytrace.app.domain.model

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Something that happens at a set time (appointment, class). No completion state (PLAN.md §1.5).
 * For a repeating event, [eventDate] is the occurrence shown and [seriesStartDate] the series start.
 */
data class Event(
    val id: String,
    val title: String,
    val memo: String?,
    val eventDate: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime?,
    val createdAt: Instant,
    val recurrence: Recurrence = Recurrence.NONE,
    val seriesStartDate: LocalDate = eventDate,
) {
    val isRepeating: Boolean get() = recurrence.isRepeating
}

/** Editor input. Date and start time are nullable here only so validation can report them missing. */
data class EventInput(
    val title: String,
    val eventDate: LocalDate?,
    val startTime: LocalTime?,
    val endTime: LocalTime? = null,
    val memo: String? = null,
    val recurrence: Recurrence = Recurrence.NONE,
)

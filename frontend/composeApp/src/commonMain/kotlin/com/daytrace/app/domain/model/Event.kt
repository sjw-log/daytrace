package com.daytrace.app.domain.model

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Something that happens at a set time (appointment, class). No completion state (PLAN.md §1.5). */
data class Event(
    val id: String,
    val title: String,
    val memo: String?,
    val eventDate: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime?,
    val createdAt: Instant,
)

/** Editor input. Date and start time are nullable here only so validation can report them missing. */
data class EventInput(
    val title: String,
    val eventDate: LocalDate?,
    val startTime: LocalTime?,
    val endTime: LocalTime? = null,
    val memo: String? = null,
)
